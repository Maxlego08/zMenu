package fr.maxlego08.menu.api.item.meta;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * Encapsulates leather armor properties for creating custom-colored leather armor items.
 */
public class LeatherArmor {
    private ArmorType type;
    private Color color;

    /**
     * Creates the leather armor.
     *
     * @param type  the armor piece
     * @param color the dye color
     */
    public LeatherArmor(@NotNull ArmorType type,@NotNull Color color) {
        this.type = type;
        this.color = color;
    }

    /**
     * Returns the armor piece.
     *
     * @return the type
     */
    @Contract(pure = true)
    @NotNull
    public ArmorType getType() {
        return this.type;
    }

    /**
     * Sets the armor piece.
     *
     * @param type the type
     */
    public void setType(@NotNull ArmorType type) {
        this.type = type;
    }

    /**
     * Returns the dye color.
     *
     * @return the color
     */
    @Contract(pure = true)
    @NotNull
    public Color getColor() {
        return this.color;
    }

    /**
     * Sets the dye color.
     *
     * @param color the color
     */
    public void setColor(@NotNull Color color) {
        this.color = color;
    }

    /**
     * Creates the colored leather item.
     *
     * @param amount the stack size
     * @return the item
     */
    @NotNull
    public ItemStack toItemStack(int amount) {
        Material material = switch (this.type) {
            case HELMET -> Material.LEATHER_HELMET;
            case CHESTPLATE -> Material.LEATHER_CHESTPLATE;
            case LEGGINGS -> Material.LEATHER_LEGGINGS;
            case BOOTS -> Material.LEATHER_BOOTS;
            case HORSE_ARMOR -> Material.LEATHER_HORSE_ARMOR;
        };
        ItemStack stack = new ItemStack(material, amount);
        LeatherArmorMeta lam = (LeatherArmorMeta) stack.getItemMeta();
        if (lam != null) {
            lam.setColor(this.color);
        }
        stack.setItemMeta(lam);
        return stack;
    }

    /**
     * The leather item to create.
     */
    public enum ArmorType {
        /**
         * Represents a leather helmet item.
         */
        HELMET, 
        /**
         * Represents a leather chestplate item.
         */
        CHESTPLATE, 
        /**
         * Represents leather leggings.
         */
        LEGGINGS, 
        /**
         * Represents leather boots.
         */
        BOOTS, 
        /**
         * Represents leather horse armor.
         */
        HORSE_ARMOR
    }
}
