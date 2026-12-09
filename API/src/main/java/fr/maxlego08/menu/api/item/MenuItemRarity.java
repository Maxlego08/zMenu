package fr.maxlego08.menu.api.item;

import org.bukkit.inventory.ItemRarity;

/**
 * The rarity of a menu item, mapped to the Bukkit {@link ItemRarity}.
 */
public enum MenuItemRarity {

    /**
     * Common (white name).
     */
    COMMON,
    /**
     * Uncommon (yellow name).
     */
    UNCOMMON,
    /**
     * Rare (aqua name).
     */
    RARE,
    /**
     * Epic (light purple name).
     */
    EPIC;

    /**
     * Returns the matching Bukkit rarity.
     *
     * @return the Bukkit rarity
     */
    public ItemRarity getItemRarity() {
        return switch (this) {
            case COMMON -> ItemRarity.COMMON;
            case UNCOMMON -> ItemRarity.UNCOMMON;
            case RARE -> ItemRarity.RARE;
            case EPIC -> ItemRarity.EPIC;
        };
    }

}
