package fr.maxlego08.menu.api.rule;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * An item checked by a {@link Rule}, with the values rules commonly read.
 */
public interface ItemRuleContext {

    /**
     * Returns the item.
     *
     * @return the original ItemStack being evaluated
     */
    ItemStack getItemStack();

    /**
     * Returns the material.
     *
     * @return the material of the item
     */
    Material getMaterial();

    /**
     * Tells whether the item has a display name.
     *
     * @return true if the item has a custom display name
     */
    boolean hasDisplayName();

    /**
     * Returns the display name.
     *
     * @return the display name or null if no custom name
     */
    @Nullable
    String getDisplayName();

    /**
     * Tells whether the item has lore.
     *
     * @return true if the item has lore
     */
    boolean hasLore();

    /**
     * Returns the lore.
     *
     * @return the lore lines or empty list if no lore
     */
    @NotNull
    List<String> getLore();

    /**
     * Tells whether the item has custom model data.
     *
     * @return true if the item has custom model data
     */
    boolean hasCustomModelData();

    /**
     * Returns the custom model data.
     *
     * @return the custom model data, or 0 if not set
     */
    int getCustomModelData();
}
