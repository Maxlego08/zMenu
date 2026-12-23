package fr.maxlego08.menu.meta;

import com.google.common.collect.Multimap;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/**
 * Hides the attributes of an item on the servers that lose {@link ItemFlag#HIDE_ATTRIBUTES}.
 *
 * <p>Before Minecraft 1.21.5 the flag is stored with the item's own attribute modifiers, so an item that only has
 * those of its type (a sword, an armor piece) loses it as soon as its meta is set. Writing the modifiers of the type
 * on the item gives the flag a place, and leaves what the item does unchanged.</p>
 */
public final class HiddenAttributes {

    private HiddenAttributes() {
    }

    /**
     * Hides the attributes of the item, called once its attributes are final. Does nothing where the flag was kept, or
     * when the item has no attribute to hide.
     */
    public static void apply(@NotNull ItemStack itemStack) {
        ItemMeta meta = itemStack.getItemMeta();
        if (meta != null && hide(meta, itemStack.getType()::getDefaultAttributeModifiers)) itemStack.setItemMeta(meta);
    }

    /**
     * @param meta     the meta read back from the item
     * @param defaults the attribute modifiers of the item's type
     * @return true if the meta changed
     */
    static boolean hide(@NotNull ItemMeta meta, @NotNull Supplier<Multimap<Attribute, AttributeModifier>> defaults) {
        if (meta.hasItemFlag(ItemFlag.HIDE_ATTRIBUTES)) return false;

        if (!meta.hasAttributeModifiers()) {
            Multimap<Attribute, AttributeModifier> modifiers = defaults.get();
            if (modifiers.isEmpty()) return false;
            meta.setAttributeModifiers(modifiers);
        }
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        return true;
    }
}
