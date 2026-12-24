package fr.maxlego08.menu.view;

import fr.maxlego08.menu.api.text.Placeholders;

import fr.maxlego08.menu.ZInventoryManager;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.exception.InventoryOpenException;
import fr.maxlego08.menu.api.event.MenuOpenedEvent;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuListener;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.open.OpenData;
import fr.maxlego08.menu.api.menu.open.OpenResult;
import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import fr.maxlego08.menu.api.menu.saved.ClearedInventoryService;
import fr.maxlego08.menu.api.menu.saved.LeaveReason;
import fr.maxlego08.menu.api.menu.session.MenuHistory;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.view.CloseReason;
import fr.maxlego08.menu.api.menu.view.InventoryResult;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.click.PendingUse;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.registry.CoreRegistries;
import fr.maxlego08.menu.session.ZMenuSession;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Opens the view of a chest-like menu, once the open event has been handled: creates the view from its
 * {@link ViewFactory}, builds it, shows it on the player's thread and tells the {@link MenuListener}s.
 *
 * <p>The player inventory is emptied (for {@code clear-inventory}) while the view is built, before its buttons are
 * written in it, and once more when it is shown, which does nothing unless the inventory was given back meanwhile (the
 * previous menu closed while an asynchronous one was being built). When the view is then not shown (another plugin cancelled the opening, building it failed, the player
 * left), the view is closed with {@link CloseReason#OPEN_FAILED} and the player gets back what they had: the menu they
 * still see, or their inventory when they see none.</p>
 */
public final class MenuOpener {

    private final ZMenuPlugin plugin;

    public MenuOpener(@NotNull ZMenuPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * What the player's session showed before the opening, to put back when it fails.
     */
    private record SessionBefore(@Nullable Menu menu, @Nullable MenuView view, int page, int maxPage, @NotNull MenuHistory history, @NotNull OpenData data) {
    }

    /**
     * @param request    what to open; its menu must be a {@link ContainerMenu}
     * @param pendingUse the use the opening costs, or null when no item opens the menu
     * @return what came of it
     */
    public @NotNull OpenResult open(@NotNull MenuOpenRequest request, @Nullable PendingUse pendingUse) {
        Player player = request.player();
        if (!(request.menu() instanceof ContainerMenu menu)) {
            Logger.info(request.menu().key().asString() + " is not a chest-like menu, open it with its own service", Logger.LogType.ERROR);
            return OpenResult.FAILED;
        }

        ContainerMenuView view = CoreRegistries.viewFactory(this.plugin, menu).create().get();
        List<MenuListener> listeners = this.plugin.getInventoryManager().getInventoryListeners();
        ZMenuSession session = ((ZInventoryManager) this.plugin.getInventoryManager()).session(player);
        SessionBefore before = new SessionBefore(session.currentMenu().orElse(null), session.currentView().orElse(null), session.page(), session.maxPage(), session.history(),
                session.data());
        view.pendingUse(pendingUse);
        Runnable failed = () -> {
            try {
                this.openFailed(player, view, before);
            } finally {
                if (pendingUse != null) pendingUse.giveBack();
            }
        };
        try {
            listeners.forEach(listener -> listener.onPreOpen(view, request));

            Runnable show = () -> {
                if (view.isClosed() || !player.isOnline() || player.isDead()) {
                    failed.run();
                    return;
                }
                view.postOpen(this.plugin, request);
                player.openInventory(view.getInventory());
                if (!isShowing(player, view)) {
                    failed.run();
                    return;
                }
                if (pendingUse != null) pendingUse.shown();
                if (menu.clearInventory()) this.emptyAgainIfGivenBack(player, view, menu);
                view.onPostOpen(this.plugin, request);
                listeners.forEach(listener -> listener.onOpened(view));
                new MenuOpenedEvent(view).call();
                if (pendingUse != null) pendingUse.runLastUse();
            };
            view.whenRendered(show);
            view.whenFailed(failed);

            InventoryResult result = view.preOpenInventory(this.plugin, request);
            return switch (result) {
                case SUCCESS -> {
                    this.plugin.getScheduler().runAtEntity(player, task -> show.run());
                    yield OpenResult.OPENED;
                }
                case SUCCESS_ASYNC -> OpenResult.OPENING;
                case PERMISSION -> OpenResult.DENIED;
                case ERROR -> {
                    failed.run();
                    MessageUtils.message(player, Message.VINVENTORY_ERROR, Placeholders.raw("id", menu.key().asString()));
                    yield OpenResult.FAILED;
                }
                default -> {
                    failed.run();
                    yield OpenResult.FAILED;
                }
            };
        } catch (InventoryOpenException | RuntimeException exception) {
            failed.run();
            MessageUtils.message(player, Message.VINVENTORY_ERROR, Placeholders.raw("id", menu.key().asString()));
            Logger.error(exception);
            return OpenResult.FAILED;
        }
    }

    /**
     * Empties the inventory again when it was given back while the view was built (the previous menu closed during an
     * asynchronous build). Nothing happens when it is still emptied by the view's mode: emptying again would hide the
     * player inventory buttons the view just showed, in a mode that only hides the slots. When it does empty it, those
     * buttons are shown again over the hidden slots.
     */
    private void emptyAgainIfGivenBack(Player player, ContainerMenuView view, ContainerMenu menu) {
        ClearedInventoryService clearedInventories = this.plugin.getClearedInventoryService();
        ClearInventoryMode mode = menu.getClearInventoryMode();
        boolean emptied = clearedInventories.state(player).map(state -> state.mode().equals(mode.key())).orElse(false);
        if (emptied) return;
        clearedInventories.enter(player, mode);
        if (!mode.storesInventory()) view.showPlayerInventoryItemsAgain();
    }

    private static boolean isShowing(Player player, MenuView view) {
        return ShownMenus.of(player) == view;
    }

    /**
     * Undoes an opening that did not show its view. The view's buttons go with it, the session shows what it showed
     * before, and the player inventory matches the menu the player still sees: emptied again for a
     * {@code clear-inventory} menu, given back otherwise.
     */
    private void openFailed(Player player, ContainerMenuView view, SessionBefore before) {
        view.close(CloseReason.OPEN_FAILED);

        if (this.plugin.getInventoryManager().findSession(player.getUniqueId()).orElse(null) instanceof ZMenuSession session
                && session.currentView().orElse(null) == view) {
            if (before.menu() != null) session.opened(before.menu(), before.view(), before.page(), before.maxPage(), before.history(), before.data());
            else session.clear();
        }
        if (!player.isOnline()) return;

        ClearedInventoryService clearedInventories = this.plugin.getClearedInventoryService();
        MenuView current = ShownMenus.of(player);
        if (current != null && !current.isClosed() && current.getMenuInventory() instanceof ContainerMenu shownMenu && shownMenu.clearInventory()) {
            clearedInventories.enter(player, shownMenu.getClearInventoryMode());
        } else {
            clearedInventories.leave(player, LeaveReason.OPEN_FAILED);
        }
        if (current instanceof BaseMenuView shown && !shown.isClosed()) shown.showPlayerInventoryItemsAgain();
    }
}
