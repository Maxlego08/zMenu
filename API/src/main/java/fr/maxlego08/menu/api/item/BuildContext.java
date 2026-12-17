package fr.maxlego08.menu.api.item;

import fr.maxlego08.menu.api.text.Placeholders;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The state an item is built with: the viewing player, the placeholders and the base item. Resolvable values are resolved against it.
 */
public interface BuildContext {

    /**
     * Retrieves the player associated with this build context, if applicable.
     *
     * @return the player associated with this build context, or {@code null} if none is applicable.
     */
    @Nullable Player getPlayer();

    /**
     * Retrieves whether the build context should use cached values for placeholders.
     * If true, the build context will attempt to retrieve cached values for placeholders.
     * If false, the build context will always regenerate the placeholders.
     *
     * @return true if the build context should use cached values for placeholders, false otherwise.
     */
    boolean isUseCache();

    /**
     * Retrieves the placeholders used by the build context.
     *
     * @return The placeholders used by the build context.
     */
    @NotNull Placeholders getPlaceholders();

    /**
     * Used as base for the build
     *
     * @return the ItemStack associated with this build context, or {@code null} if none is applicable.
     */
    ItemStack getItemStack();
}
