package fr.maxlego08.menu.view;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.exception.InventoryOpenException;
import fr.maxlego08.menu.api.event.MenuOpenedEvent;
import fr.maxlego08.menu.api.menu.MenuListener;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.open.OpenResult;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.view.InventoryResult;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.registry.CoreRegistries;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Opens the view of a chest-like menu, once the open event has been handled: creates the view from its
 * {@link ViewFactory}, builds it, shows it on the player's thread and tells the {@link MenuListener}s.
 */
public final class MenuOpener {

    private final ZMenuPlugin plugin;

    public MenuOpener(@NotNull ZMenuPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * @param request what to open; its menu must be a {@link ContainerMenu}
     * @return what came of it
     */
    public @NotNull OpenResult open(@NotNull MenuOpenRequest request) {
        Player player = request.player();
        if (!(request.menu() instanceof ContainerMenu menu)) {
            Logger.info(request.menu().key().asString() + " is not a chest-like menu, open it with its own service", Logger.LogType.ERROR);
            return OpenResult.FAILED;
        }

        ContainerMenuView view = CoreRegistries.viewFactory(this.plugin, menu).create().get();
        List<MenuListener> listeners = this.plugin.getInventoryManager().getInventoryListeners();
        try {
            listeners.forEach(listener -> listener.onPreOpen(view, request));

            Runnable show = () -> {
                view.postOpen(this.plugin, request);
                player.openInventory(view.getInventory());
                view.onPostOpen(this.plugin, request);
                listeners.forEach(listener -> listener.onOpened(view));
                new MenuOpenedEvent(view).call();
            };
            view.whenRendered(show);

            InventoryResult result = view.preOpenInventory(this.plugin, request);
            return switch (result) {
                case SUCCESS -> {
                    this.plugin.getScheduler().runAtEntity(player, task -> show.run());
                    yield OpenResult.OPENED;
                }
                case SUCCESS_ASYNC -> OpenResult.OPENING;
                case PERMISSION -> OpenResult.DENIED;
                case ERROR -> {
                    MessageUtils.message(this.plugin, player, Message.VINVENTORY_ERROR, "%id%", menu.key().asString());
                    yield OpenResult.FAILED;
                }
                default -> OpenResult.FAILED;
            };
        } catch (InventoryOpenException exception) {
            MessageUtils.message(this.plugin, player, Message.VINVENTORY_ERROR, "%id%", menu.key().asString());
            Logger.error(exception);
            return OpenResult.FAILED;
        }
    }
}
