package fr.maxlego08.menu.meta;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The meta read back without its flag, as a 1.21.4 server gives it. The modifiers of the type are given by the test:
 * MockBukkit has none.
 */
public class HiddenAttributesTest {

    private static Multimap<Attribute, AttributeModifier> type;
    private static Multimap<Attribute, AttributeModifier> own;

    @BeforeAll
    public static void boot() {
        MockBukkit.mock();
        type = modifiers("type", 6);
        own = modifiers("own", 20);
    }

    @AfterAll
    public static void shutdown() {
        MockBukkit.unmock();
    }

    @Test
    public void theAttributesOfTheTypeAreKeptAndHidden() {
        ItemMeta meta = meta();

        assertTrue(HiddenAttributes.hide(meta, () -> type));

        assertTrue(meta.hasItemFlag(ItemFlag.HIDE_ATTRIBUTES));
        assertEquals(type, ImmutableMultimap.copyOf(meta.getAttributeModifiers()));
    }

    @Test
    public void attributesOfItsOwnAreNotMixedWithThoseOfTheType() {
        ItemMeta meta = meta();
        meta.setAttributeModifiers(own);

        assertTrue(HiddenAttributes.hide(meta, () -> type));

        assertTrue(meta.hasItemFlag(ItemFlag.HIDE_ATTRIBUTES));
        assertEquals(own, ImmutableMultimap.copyOf(meta.getAttributeModifiers()));
    }

    @Test
    public void aKeptFlagOrNoAttributesChangeNothing() {
        ItemMeta flagged = meta();
        flagged.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        assertFalse(HiddenAttributes.hide(flagged, () -> type));
        assertFalse(flagged.hasAttributeModifiers());

        ItemMeta plain = meta();
        assertFalse(HiddenAttributes.hide(plain, ImmutableMultimap::of));
        assertFalse(plain.hasItemFlag(ItemFlag.HIDE_ATTRIBUTES));
    }

    private static ItemMeta meta() {
        return new ItemStack(Material.DIAMOND_SWORD).getItemMeta();
    }

    private static Multimap<Attribute, AttributeModifier> modifiers(String name, double amount) {
        return ImmutableMultimap.of(Attribute.ATTACK_DAMAGE, new AttributeModifier(new NamespacedKey("test", name), amount,
                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
    }
}
