package fr.maxlego08.menu.api.menu.context;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.session.MenuHistory;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.text.Placeholders;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * The {@link MenuContext} built by {@link MenuContext.Builder}.
 */
record SimpleMenuContext(@NotNull Player player, @NotNull MenuPlugin plugin, @NotNull Placeholders placeholders,
                         @Nullable Menu menu, @Nullable MenuView viewOrNull, @NotNull MenuHistory history,
                         @Nullable Button button, @NotNull MenuTrigger trigger) implements MenuContext {

    @Override
    public @NotNull Optional<MenuView> view() {
        return Optional.ofNullable(this.viewOrNull);
    }

    @Override
    public @NotNull MenuContext withButton(@Nullable Button button) {
        return new SimpleMenuContext(this.player, this.plugin, this.placeholders, this.menu, this.viewOrNull, this.history, button, this.trigger);
    }

    @Override
    public @NotNull MenuContext withPlaceholders(@NotNull Placeholders placeholders) {
        return new SimpleMenuContext(this.player, this.plugin, placeholders, this.menu, this.viewOrNull, this.history, this.button, this.trigger);
    }

    @Override
    public @NotNull MenuContext withPlayer(@NotNull Player player) {
        return new SimpleMenuContext(player, this.plugin, this.placeholders, this.menu, this.viewOrNull, this.history, this.button, this.trigger);
    }

    @Override
    public @NotNull MenuContext withTrigger(@NotNull MenuTrigger trigger) {
        return new SimpleMenuContext(this.player, this.plugin, this.placeholders, this.menu, this.viewOrNull, this.history, this.button, trigger);
    }
}
