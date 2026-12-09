package fr.maxlego08.menu.api.menu.context;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.session.MenuHistory;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.text.Placeholders;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.Optional;

/**
 * Where actions and requirements run: the player, the menu and the open view when there is one, the button, the
 * placeholders and why they run. Built by zMenu for every run; a dialog, a Bedrock form or a command has a context
 * without a view, so an action never gets a fake inventory.
 *
 * <pre>{@code
 * protected void execute(MenuContext context) {
 *     context.player().sendMessage("Hello");
 *     context.view().ifPresent(view -> view.cancel(0));
 * }
 * }</pre>
 *
 * @since 1.2.0.0
 */
public interface MenuContext {

    /**
     * Returns the player the run is for.
     *
     * @return the player
     */
    @Contract(pure = true)
    @NotNull Player player();

    /**
     * Returns zMenu.
     *
     * @return the plugin
     */
    @Contract(pure = true)
    @NotNull MenuPlugin plugin();

    /**
     * Returns the placeholders of the run.
     *
     * @return the values of this run, shared by the actions of a list
     */
    @Contract(pure = true)
    @NotNull Placeholders placeholders();

    /**
     * Returns the menu of the run.
     *
     * @return the menu the run belongs to: a chest menu, a dialog or a Bedrock form; null for a command or an item
     */
    @Contract(pure = true)
    @Nullable Menu menu();

    /**
     * Returns the open view of the run.
     *
     * @return the open chest view, when the run comes from one
     */
    @Contract(pure = true)
    @NotNull Optional<MenuView> view();

    /**
     * Returns the menu history of the player.
     *
     * @return the menus the player came through
     */
    @Contract(pure = true)
    @NotNull MenuHistory history();

    /**
     * Returns the button of the run.
     *
     * @return the button the run comes from, null when none
     */
    @Contract(pure = true)
    @Nullable Button button();

    /**
     * Returns why the run happens.
     *
     * @return the trigger
     */
    @Contract(pure = true)
    @NotNull MenuTrigger trigger();

    /**
     * Copies this context with another button.
     *
     * @param button the button, null for none
     * @return this context for another button, the rest unchanged
     */
    @Contract(pure = true)
    @NotNull MenuContext withButton(@Nullable Button button);

    /**
     * Copies this context with other placeholders.
     *
     * @param placeholders the placeholders
     * @return this context with other placeholders, the rest unchanged
     */
    @Contract(pure = true)
    @NotNull MenuContext withPlaceholders(@NotNull Placeholders placeholders);

    /**
     * Copies this context with another player.
     *
     * @param player the player
     * @return this context for another player (an action run for someone else), the rest unchanged
     */
    @Contract(pure = true)
    @NotNull MenuContext withPlayer(@NotNull Player player);

    /**
     * Copies this context with another trigger.
     *
     * @param trigger the trigger
     * @return this context for another trigger, the rest unchanged
     */
    @Contract(pure = true)
    @NotNull MenuContext withTrigger(@NotNull MenuTrigger trigger);

    /**
     * A context in an open view: its menu, its history and its plugin.
     *
     * @param view         the view
     * @param player       the player
     * @param button       the button, null for none
     * @param placeholders the placeholders
     * @param trigger      why it runs
     * @return the context
     */
    static @NotNull MenuContext of(@NotNull MenuView view, @NotNull Player player, @Nullable Button button, @NotNull Placeholders placeholders, @NotNull MenuTrigger trigger) {
        return new Builder(player, view.getPlugin()).view(view).menu(view.getMenuInventory()).history(view.getHistory())
                .button(button).placeholders(placeholders).trigger(trigger).build();
    }

    /**
     * Starts a context without a view.
     *
     * @param player the player
     * @param plugin zMenu
     * @return a builder for a context without a view
     */
    static @NotNull Builder builder(@NotNull Player player, @NotNull MenuPlugin plugin) {
        return new Builder(player, plugin);
    }

    /**
     * Builds a {@link MenuContext}. Defaults: no menu, no view, an empty history, no button, new placeholders,
     * {@link MenuTrigger#OTHER}.
     */
    final class Builder {

        private final Player player;
        private final MenuPlugin plugin;
        private Placeholders placeholders;
        private Menu menu;
        private MenuView view;
        private MenuHistory history = MenuHistory.empty();
        private Button button;
        private MenuTrigger trigger = MenuTrigger.OTHER;

        private Builder(@NotNull Player player, @NotNull MenuPlugin plugin) {
            this.player = Objects.requireNonNull(player, "player");
            this.plugin = Objects.requireNonNull(plugin, "plugin");
        }

        /**
         * Sets the placeholders of the run.
         *
         * @param placeholders the placeholders; new empty ones when never set
         * @return this builder
         */
        public @NotNull Builder placeholders(@NotNull Placeholders placeholders) {
            this.placeholders = placeholders;
            return this;
        }

        /**
         * Sets the menu of the run.
         *
         * @param menu the menu, null for none
         * @return this builder
         */
        public @NotNull Builder menu(@Nullable Menu menu) {
            this.menu = menu;
            return this;
        }

        /**
         * Sets the open view of the run.
         *
         * @param view the view, null for none
         * @return this builder
         */
        public @NotNull Builder view(@Nullable MenuView view) {
            this.view = view;
            return this;
        }

        /**
         * Sets the menu history of the player.
         *
         * @param history the history
         * @return this builder
         */
        public @NotNull Builder history(@NotNull MenuHistory history) {
            this.history = Objects.requireNonNull(history, "history");
            return this;
        }

        /**
         * Sets the button of the run.
         *
         * @param button the button, null for none
         * @return this builder
         */
        public @NotNull Builder button(@Nullable Button button) {
            this.button = button;
            return this;
        }

        /**
         * Sets why the run happens.
         *
         * @param trigger the trigger
         * @return this builder
         */
        public @NotNull Builder trigger(@NotNull MenuTrigger trigger) {
            this.trigger = Objects.requireNonNull(trigger, "trigger");
            return this;
        }

        /**
         * Builds the context.
         *
         * @return the context
         */
        public @NotNull MenuContext build() {
            return new SimpleMenuContext(this.player, this.plugin, this.placeholders == null ? new Placeholders() : this.placeholders,
                    this.menu, this.view, this.history, this.button, this.trigger);
        }
    }
}
