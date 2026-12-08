package fr.maxlego08.menu.api.menu.session;

import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.open.OpenData;
import fr.maxlego08.menu.api.menu.view.MenuView;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.UUID;

/**
 * Everything zMenu keeps about one player's menus: the menu they see, its page and the menus they came through.
 * There is one session per online player; it is the single source of truth, views and buttons read it.
 *
 * <p>A session is emptied when the player really leaves the menus (closes the last one, dies, opens an inventory
 * that is not a zMenu one) and forgotten when they quit. Opening a menu through {@link
 * fr.maxlego08.menu.api.menu.MenuService#open} updates it.</p>
 *
 * @since 1.2.0.0
 */
public interface MenuSession {

    /**
     * @return the player this session belongs to
     */
    @Contract(pure = true)
    @NotNull UUID playerId();

    /**
     * @return the menus the player came through before the current one
     */
    @Contract(pure = true)
    @NotNull MenuHistory history();

    /**
     * @return the menu the player sees: a chest menu, a dialog or a Bedrock form
     */
    @Contract(pure = true)
    @NotNull Optional<Menu> currentMenu();

    /**
     * @return the open chest view, when the current menu is a chest menu
     */
    @Contract(pure = true)
    @NotNull Optional<MenuView> currentView();

    /**
     * @return the page of the current menu, 1 when no menu is open
     */
    @Contract(pure = true)
    int page();

    /**
     * @return the number of pages of the current menu, 1 when no menu is open
     */
    @Contract(pure = true)
    int maxPage();

    /**
     * @return the values the current menu was opened with, kept while it is drawn again; empty when no menu is open
     */
    @Contract(pure = true)
    @NotNull OpenData data();

    /**
     * @return the history the next menu gets when it is opened from the current one: the current menu, page and
     * data added to {@link #history()}, or the history alone when no menu is open
     */
    @Contract(pure = true)
    default @NotNull MenuHistory historyForNextMenu() {
        MenuHistory history = this.history();
        Optional<Menu> current = this.currentMenu();
        return current.isPresent() ? history.push(current.get(), this.page(), this.data()) : history;
    }
}
