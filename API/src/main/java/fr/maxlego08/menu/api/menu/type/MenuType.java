package fr.maxlego08.menu.api.menu.type;

import fr.maxlego08.menu.api.config.load.LoadContext;
import fr.maxlego08.menu.api.exception.InventoryException;
import net.kyori.adventure.key.Keyed;
import org.bukkit.event.inventory.InventoryType;
import org.jetbrains.annotations.NotNull;

/**
 * A kind of chest-like menu, registered in {@link fr.maxlego08.menu.api.registry.Registries#MENU_TYPE}. zMenu reads
 * the keys every menu has; a type reads its own ones into the builder (the anvil reads {@code rename-requirements}).
 *
 * <p>A menu file chooses its type with {@code menu-type: <key>}; without it, the type registered under
 * {@code zmenu:<inventory type>} ({@code zmenu:chest}, {@code zmenu:anvil}...) is used, or a plain one for an
 * inventory type nothing is registered for. Addons add types, or replace and wrap zMenu's, through the registry.</p>
 *
 * @since 1.2.0.0
 */
public interface MenuType extends Keyed {

    /**
     * Returns the Bukkit inventory type of the menus of this type.
     *
     * @return the Bukkit inventory the menu is shown in
     */
    @NotNull InventoryType inventoryType();

    /**
     * Reads the keys of this type into the builder, after zMenu read the common ones.
     *
     * @param context the menu file, at its root
     * @param builder the menu being built
     * @throws InventoryException when the keys are wrong; the menu is not loaded then
     */
    default void load(@NotNull LoadContext context, @NotNull ContainerMenu.Builder builder) throws InventoryException {
    }
}
