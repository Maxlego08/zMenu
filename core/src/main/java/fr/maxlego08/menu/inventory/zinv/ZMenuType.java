package fr.maxlego08.menu.inventory.zinv;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.menu.type.MenuType;
import net.kyori.adventure.key.Key;
import org.bukkit.event.inventory.InventoryType;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * A menu type that reads no key of its own: the chest, and every inventory type nothing else is registered for.
 *
 * @param key           its key
 * @param inventoryType the inventory it is shown in
 */
public record ZMenuType(@NotNull Key key, @NotNull InventoryType inventoryType) implements MenuType {

    /**
     * @param inventoryType an inventory type
     * @return the key a menu of this inventory type uses without {@code menu-type}: {@code zmenu:<type>}
     */
    public static @NotNull Key defaultKey(@NotNull InventoryType inventoryType) {
        return ZMenuKeys.key(inventoryType.name().toLowerCase(Locale.ROOT));
    }

    /**
     * @param inventoryType an inventory type
     * @return a type keyed {@code zmenu:<type>} reading no key of its own
     */
    public static @NotNull ZMenuType plain(@NotNull InventoryType inventoryType) {
        return new ZMenuType(defaultKey(inventoryType), inventoryType);
    }
}
