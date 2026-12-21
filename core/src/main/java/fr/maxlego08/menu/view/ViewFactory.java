package fr.maxlego08.menu.view;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Creates the view of a chest-like menu, registered in {@link fr.maxlego08.menu.registry.CoreRegistries#VIEW_FACTORY}
 * under the key of the {@link fr.maxlego08.menu.api.menu.type.MenuType} it shows ({@code zmenu:chest},
 * {@code zmenu:anvil}...). A menu type without a factory uses the one of its inventory type, then the chest one.
 *
 * @param key    the key of the menu type
 * @param create creates a new view, one per opening
 */
public record ViewFactory(@NotNull Key key, @NotNull Supplier<? extends ContainerMenuView> create) implements Keyed {

    public ViewFactory {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(create, "create");
    }
}
