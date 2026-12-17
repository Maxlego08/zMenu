package fr.maxlego08.menu.meta;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.item.attribute.AttributeEntry;
import fr.maxlego08.menu.api.item.attribute.AttributeMergeStrategy;
import fr.maxlego08.menu.api.item.attribute.AttributeWrapper;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Utility class for handling attribute modifiers on items.
 * Provides platform-specific implementations for Paper and Spigot.
 */
public final class AttributeUtil {

    private AttributeUtil() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    /**
     * Applies a list of attribute wrappers to an item stack with a specific merge strategy.
     * Uses the appropriate method based on the server platform (Paper or Spigot).
     *
     * @param itemStack  the item stack to apply attributes to
     * @param attributes the list of attribute wrappers to apply
     * @param plugin     the plugin instance
     * @param strategy   the strategy to use when merging with existing attributes
     */
    public static void applyAttributes(@NotNull ItemStack itemStack,@NotNull List<AttributeWrapper> attributes,@NotNull MenuPlugin plugin,@Nullable AttributeMergeStrategy strategy) {
        if (attributes.isEmpty()) {
            return;
        }
        
        plugin.getAttributApplier().applyAttributesModern(itemStack, attributes, plugin, strategy);
    }

    /**
     * Merges two attribute entry lists according to the specified strategy.
     *
     * @param existing   list of existing attribute entries
     * @param newEntries list of new attribute entries to apply
     * @param strategy   the merge strategy
     * @return the merged list of attribute entries
     */
    public static List<AttributeEntry> mergeAttributes(@NotNull List<AttributeEntry> existing,@NotNull List<AttributeEntry> newEntries,@Nullable AttributeMergeStrategy strategy) {
        return (strategy == null ? AttributeMergeStrategy.ADD : strategy).merge(existing, newEntries);
    }
}