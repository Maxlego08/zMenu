package fr.maxlego08.menu.session;

import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.open.OpenData;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.menu.session.MenuHistory;
import fr.maxlego08.menu.api.menu.session.MenuSession;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/**
 * The menu state of one player. Written by the open path and the close listener, read from any thread: every
 * change replaces a {@link Snapshot}, so a reader never sees a menu with the page of another one.
 */
public class ZMenuSession implements MenuSession {

    private static final Snapshot EMPTY = new Snapshot(null, null, 1, 1, MenuHistory.empty(), OpenData.empty());

    private final UUID playerId;
    private volatile Snapshot snapshot = EMPTY;

    public ZMenuSession(@NotNull UUID playerId) {
        this.playerId = playerId;
    }

    @Override
    public @NotNull UUID playerId() {
        return this.playerId;
    }

    @Override
    public @NotNull MenuHistory history() {
        return this.snapshot.history();
    }

    @Override
    public @NotNull Optional<Menu> currentMenu() {
        return Optional.ofNullable(this.snapshot.menu());
    }

    @Override
    public @NotNull Optional<MenuView> currentView() {
        return Optional.ofNullable(this.snapshot.view());
    }

    @Override
    public int page() {
        return this.snapshot.page();
    }

    @Override
    public int maxPage() {
        return this.snapshot.maxPage();
    }

    @Override
    public @NotNull OpenData data() {
        return this.snapshot.data();
    }

    /**
     * Records the menu the player now sees.
     *
     * @param menu    the menu
     * @param view    its chest view, null for a dialog or a Bedrock form
     * @param page    its page
     * @param maxPage its number of pages
     * @param history the menus before it
     * @param data    the values it was opened with
     */
    public synchronized void opened(@NotNull Menu menu, @Nullable MenuView view, int page, int maxPage, @NotNull MenuHistory history, @NotNull OpenData data) {
        this.snapshot = new Snapshot(menu, view, Math.max(1, page), Math.max(1, maxPage), history, data);
    }

    /**
     * Forgets the menus: the player left them.
     */
    public synchronized void clear() {
        this.snapshot = EMPTY;
    }

    /**
     * Forgets the menus when the player still sees this view, so a view closed because another menu opened does not
     * clear the session of the new one.
     *
     * @param view the view that closed
     * @return true when the session was cleared
     */
    public synchronized boolean clearIfShowing(@NotNull MenuView view) {
        if (this.snapshot.view() != view) return false;
        this.snapshot = EMPTY;
        return true;
    }

    /**
     * Replaces a menu loaded again, as the current menu and in the history.
     *
     * @param oldMenu the menu replaced
     * @param newMenu the menu that takes its place
     */
    public synchronized void replace(@NotNull Menu oldMenu, @NotNull Menu newMenu) {
        Snapshot current = this.snapshot;
        Menu menu = current.menu() == oldMenu ? newMenu : current.menu();
        this.snapshot = new Snapshot(menu, current.view(), current.page(), current.maxPage(), current.history().replace(oldMenu, newMenu), current.data());
    }

    private record Snapshot(@Nullable Menu menu, @Nullable MenuView view, int page, int maxPage, @NotNull MenuHistory history, @NotNull OpenData data) {
    }
}
