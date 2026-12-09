package fr.maxlego08.menu.api.menu;

import fr.maxlego08.menu.api.config.load.LoadContext;
import fr.maxlego08.menu.api.exception.InventoryException;
import net.kyori.adventure.key.Keyed;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * Reads extra keys of every menu file, registered in {@link fr.maxlego08.menu.api.registry.Registries#MENU_OPTION}.
 * One instance is shared by every menu: it keeps no state and writes what it reads into the target.
 *
 * <pre>{@code
 * public final class CooldownOption implements MenuOption {
 *     public Key key() { return new NamespacedKey(plugin, "cooldown"); }
 *
 *     public void load(LoadContext context, MenuOptionTarget target) {
 *         if (context.configuration().contains("cooldown")) {
 *             target.attribute(COOLDOWN, context.configuration().getInt("cooldown"));
 *         }
 *     }
 *
 *     public void serialize(Menu menu, ConfigurationSection section) {
 *         menu.attribute(COOLDOWN).ifPresent(value -> section.set("cooldown", value));
 *     }
 * }
 * }</pre>
 *
 * @since 1.2.0.0
 */
public interface MenuOption extends Keyed {

    /**
     * Reads this option's keys of a menu file.
     *
     * @param context the file being loaded, at the root of the menu
     * @param target  what the option may add to the menu; a chest menu's target is a
     *                {@link fr.maxlego08.menu.api.menu.type.ContainerMenu.Builder}
     * @throws InventoryException when the keys are wrong; the menu is not loaded then
     */
    void load(@NotNull LoadContext context, @NotNull MenuOptionTarget target) throws InventoryException;

    /**
     * Writes the keys this option reads. Every option is asked for every menu, used or not, so the default writes
     * nothing.
     *
     * @param menu    the menu being written
     * @param section the section of the menu
     */
    default void serialize(@NotNull Menu menu, @NotNull ConfigurationSection section) {
    }
}
