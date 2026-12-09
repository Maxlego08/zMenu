package fr.maxlego08.menu.api.menu;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * A typed value an addon keeps on a menu, set while the menu is loaded (by a {@link MenuOption} for example) and
 * read with {@link Menu#attribute(MenuAttribute)}. Menus are immutable, so this is how data without a dedicated
 * field travels with them.
 *
 * <pre>{@code
 * public static final MenuAttribute<Integer> COOLDOWN = MenuAttribute.of(new NamespacedKey(plugin, "cooldown"), Integer.class);
 * }</pre>
 *
 * @param key  the key of the attribute
 * @param type the class of its values
 * @param <T>  the type of its values
 * @since 1.2.0.0
 */
public record MenuAttribute<T>(@NotNull Key key, @NotNull Class<T> type) implements Keyed {

    /**
     * Checks the components.
     *
     * @param key  the key of the attribute
     * @param type the class of its values
     * @throws NullPointerException when one is null
     */
    public MenuAttribute {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(type, "type");
    }

    /**
     * Creates an attribute.
     *
     * @param key  the key of the attribute
     * @param type the class of its values
     * @param <T>  the type of its values
     * @return the attribute
     */
    public static <T> @NotNull MenuAttribute<T> of(@NotNull Key key, @NotNull Class<T> type) {
        return new MenuAttribute<>(key, type);
    }

    /**
     * Casts a value to the type of this attribute.
     *
     * @param value a value
     * @return the value as the type of this attribute
     * @throws ClassCastException when the value is not of this type
     */
    public @NotNull T cast(@NotNull Object value) {
        return this.type.cast(value);
    }
}
