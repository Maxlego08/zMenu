package fr.maxlego08.menu.api.item.attribute;

import fr.maxlego08.menu.api.MenuPlugin;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Value object for encapsulating all data needed for an attribute modifier on an item: the attribute, operation, amount, and slot.
 * Provides deserialization and conversion to Bukkit AttributeModifier.
 *
 * @param attribute     the modified attribute
 * @param operation     how the amount is applied
 * @param amount        the modifier amount
 * @param slot          the equipment slots where the modifier is active
 * @param namespacedKey the modifier key, or {@code null} to generate a random one when converted
 */
public record AttributeWrapper(@NotNull Attribute attribute,@NotNull AttributeModifier.Operation operation, double amount,@NotNull EquipmentSlotGroup slot, @Nullable NamespacedKey namespacedKey) {

    AttributeWrapper(Attribute attribute, AttributeModifier.Operation operation, double amount, EquipmentSlotGroup slot) {
        this(attribute, operation, amount, slot, null);
    }

    /**
     * Reads a wrapper from its {@code attribute}, {@code operation}, {@code amount} and {@code slot} entries; the key is left {@code null}.
     *
     * @param attributeMap the serialized entries
     * @return the wrapper
     */
    public static AttributeWrapper deserialize(@NotNull Map<String, Object> attributeMap) {
        var attribute = Registry.ATTRIBUTE.get(Objects.requireNonNull(NamespacedKey.fromString(((String) attributeMap.get("attribute")).toLowerCase(Locale.ROOT))));
        return new AttributeWrapper(
                attribute,
                AttributeModifier.Operation.valueOf(((String) attributeMap.get("operation")).toUpperCase(Locale.ROOT)),
                ((Number) attributeMap.get("amount")).doubleValue(),
                EquipmentSlotGroup.getByName((String) attributeMap.get("slot"))
        );
    }

    /**
     * Writes the wrapper in the form read by {@link #deserialize(Map)}; the key is not written.
     *
     * @return the serialized entries
     */
    public @NotNull Map<String, Object> serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("attribute", this.attribute.getKey().toString());
        map.put("operation", this.operation.name());
        map.put("amount", this.amount);
        map.put("slot", this.slot.toString());
        return map;
    }

    /**
     * Creates the Bukkit modifier.
     *
     * @param plugin the plugin owning the random key used when no key is set
     * @return the modifier
     */
    public AttributeModifier toAttributeModifier(MenuPlugin plugin) {
        return new AttributeModifier(Objects.requireNonNullElseGet(this.namespacedKey, () -> new NamespacedKey(plugin, UUID.randomUUID().toString())), this.amount, this.operation, this.slot);
    }
}
