package fr.maxlego08.menu.api.menu;

import fr.maxlego08.menu.api.requirement.ConditionalName;
import org.jetbrains.annotations.NotNull;

/**
 * What a {@link MenuOption} may add to a menu while it is loaded, for every kind of menu (chest menus, dialogs,
 * Bedrock forms). A chest menu's {@link fr.maxlego08.menu.api.menu.type.ContainerMenu.Builder} is a target, and offers
 * more to an option that checks for it.
 *
 * @since 1.2.0.0
 */
public interface MenuOptionTarget {

    /**
     * Adds a name shown instead of the menu's name when its requirements pass.
     *
     * @param conditionalName the name
     * @return this target
     */
    @NotNull MenuOptionTarget conditionalName(@NotNull ConditionalName conditionalName);

    /**
     * Keeps a value on the menu, read back with {@link Menu#attribute(MenuAttribute)}.
     *
     * @param attribute the attribute
     * @param value     its value
     * @param <T>       the type of the value
     * @return this target
     */
    <T> @NotNull MenuOptionTarget attribute(@NotNull MenuAttribute<T> attribute, @NotNull T value);
}
