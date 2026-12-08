package fr.maxlego08.menu.api.menu.open;

import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.session.MenuHistory;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Everything needed to open a menu: who, which menu, which page, the history the menu gets, why it is opened and the
 * values given to this opening ({@link OpenData}).
 *
 * <pre>{@code
 * MenuOpenRequest request = MenuOpenRequest.builder(player, menu)
 *         .page(2)
 *         .history(menuService.session(player).historyForNextMenu())
 *         .build();
 * menuService.open(request);
 * }</pre>
 *
 * @param player  the player
 * @param menu    the menu to open
 * @param page    the page, from 1
 * @param history the menus before this one
 * @param cause   why the menu is opened
 * @param data    the values of this opening, kept when the menu is drawn again
 * @since 1.2.0.0
 */
public record MenuOpenRequest(@NotNull Player player, @NotNull Menu menu, int page, @NotNull MenuHistory history, @NotNull OpenCause cause,
                              @NotNull OpenData data) {

    public MenuOpenRequest {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(menu, "menu");
        Objects.requireNonNull(history, "history");
        Objects.requireNonNull(cause, "cause");
        Objects.requireNonNull(data, "data");
        page = Math.max(1, page);
    }

    /**
     * A request without data.
     */
    public MenuOpenRequest(@NotNull Player player, @NotNull Menu menu, int page, @NotNull MenuHistory history, @NotNull OpenCause cause) {
        this(player, menu, page, history, cause, OpenData.empty());
    }

    /**
     * @param player the player
     * @param menu   the menu
     * @return a request on page 1, with an empty history and {@link OpenCause#OPEN}
     */
    public static @NotNull MenuOpenRequest of(@NotNull Player player, @NotNull Menu menu) {
        return new MenuOpenRequest(player, menu, 1, MenuHistory.empty(), OpenCause.OPEN, OpenData.empty());
    }

    /**
     * @param player the player
     * @param menu   the menu
     * @return a builder starting from {@link #of(Player, Menu)}
     */
    public static @NotNull Builder builder(@NotNull Player player, @NotNull Menu menu) {
        return new Builder(player, menu);
    }

    @Contract(pure = true)
    public @NotNull MenuOpenRequest withMenu(@NotNull Menu menu) {
        return new MenuOpenRequest(this.player, menu, this.page, this.history, this.cause, this.data);
    }

    @Contract(pure = true)
    public @NotNull MenuOpenRequest withPage(int page) {
        return new MenuOpenRequest(this.player, this.menu, page, this.history, this.cause, this.data);
    }

    @Contract(pure = true)
    public @NotNull MenuOpenRequest withHistory(@NotNull MenuHistory history) {
        return new MenuOpenRequest(this.player, this.menu, this.page, history, this.cause, this.data);
    }

    @Contract(pure = true)
    public @NotNull MenuOpenRequest withCause(@NotNull OpenCause cause) {
        return new MenuOpenRequest(this.player, this.menu, this.page, this.history, cause, this.data);
    }

    @Contract(pure = true)
    public @NotNull MenuOpenRequest withData(@NotNull OpenData data) {
        return new MenuOpenRequest(this.player, this.menu, this.page, this.history, this.cause, data);
    }

    @Contract(pure = true)
    public @NotNull Builder toBuilder() {
        return new Builder(this.player, this.menu).page(this.page).history(this.history).cause(this.cause).data(this.data);
    }

    /**
     * Builds a {@link MenuOpenRequest}.
     */
    public static final class Builder {

        private final Player player;
        private Menu menu;
        private int page = 1;
        private MenuHistory history = MenuHistory.empty();
        private OpenCause cause = OpenCause.OPEN;
        private OpenData data = OpenData.empty();

        private Builder(@NotNull Player player, @NotNull Menu menu) {
            this.player = player;
            this.menu = menu;
        }

        public @NotNull Builder menu(@NotNull Menu menu) {
            this.menu = menu;
            return this;
        }

        public @NotNull Builder page(int page) {
            this.page = page;
            return this;
        }

        public @NotNull Builder history(@NotNull MenuHistory history) {
            this.history = history;
            return this;
        }

        public @NotNull Builder cause(@NotNull OpenCause cause) {
            this.cause = cause;
            return this;
        }

        public @NotNull Builder data(@NotNull OpenData data) {
            this.data = data;
            return this;
        }

        /**
         * Adds a value to the data, read as {@code %open_<key>%}.
         *
         * @param key   the key
         * @param value the value
         * @return this builder
         */
        public @NotNull Builder data(@NotNull String key, @NotNull String value) {
            this.data = this.data.with(key, value);
            return this;
        }

        public @NotNull MenuOpenRequest build() {
            return new MenuOpenRequest(this.player, this.menu, this.page, this.history, this.cause, this.data);
        }
    }
}
