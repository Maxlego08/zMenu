package fr.maxlego08.menu.api.resolvable.bukkit;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.attribute.AttributeWrapper;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableDouble;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableString;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * An attribute modifier; resolves to null when the attribute key, operation, amount or slot group does not resolve to
 * a known value.
 */
public final class ResolvableAttributeWrapper implements Resolvable<AttributeWrapper> {

    private final ResolvableString attributeKey;
    private final ResolvableEnum<AttributeModifier.Operation> operation;
    private final Resolvable<Double> amount;
    private final ResolvableString slotKey;
    private final @Nullable ResolvableNamespacedKey namespacedKey;

    /**
     * Creates an attribute modifier.
     *
     * @param attributeKey  the attribute registry key, such as {@code minecraft:max_health}
     * @param operation     the modifier operation
     * @param amount        the modifier amount
     * @param slotKey       the {@link EquipmentSlotGroup} name, such as {@code any} or {@code hand}
     * @param namespacedKey the modifier key, or null to let zMenu pick one
     */
    public ResolvableAttributeWrapper(
            @NotNull ResolvableString attributeKey,
            @NotNull ResolvableEnum<AttributeModifier.Operation> operation,
            @NotNull Resolvable<Double> amount,
            @NotNull ResolvableString slotKey,
            @Nullable ResolvableNamespacedKey namespacedKey
    ) {
        this.attributeKey = attributeKey;
        this.operation = operation;
        this.amount = amount;
        this.slotKey = slotKey;
        this.namespacedKey = namespacedKey;
    }

    /**
     * Reads a modifier map: {@code type} (required), {@code operation} (default {@code ADD_NUMBER}), {@code amount}
     * (default 0), {@code slot} (default {@code any}) and an optional {@code name} key.
     *
     * @param map the configuration map
     * @return the modifier, or null when {@code type} is missing
     */
    @Nullable
    public static ResolvableAttributeWrapper fromMap(@NotNull Map<String, Object> map) {
        Object typeObj = map.get("type");
        if (!(typeObj instanceof String typeStr)) return null;

        ResolvableString attributeKey = ResolvableString.auto(typeStr);
        Object opObj = map.get("operation");
        ResolvableEnum<AttributeModifier.Operation> operation;
        if (opObj instanceof String opStr) {
            operation = ResolvableEnum.auto(AttributeModifier.Operation.class, opStr);
        } else {
            operation = ResolvableEnum.of(AttributeModifier.Operation.class, AttributeModifier.Operation.ADD_NUMBER);
        }

        Object amountObj = map.get("amount");
        ResolvableDouble amount;
        if (amountObj instanceof Number number) {
            amount = ResolvableDouble.of(number.doubleValue());
        } else if (amountObj instanceof String strValue) {
            amount = ResolvableDouble.auto(strValue);
        } else {
            amount = ResolvableDouble.of(0.0);
        }

        ResolvableString slotKey = ResolvableString.autoOrNull((String) map.get("slot"));
        if (slotKey == null) slotKey = ResolvableString.of("any");

        Object nameObj = map.get("name");
        ResolvableNamespacedKey resolvableNamespacedKey = ResolvableNamespacedKey.autoOrNull(nameObj instanceof String nameStr ? nameStr : null);

        return new ResolvableAttributeWrapper(attributeKey, operation, amount, slotKey, resolvableNamespacedKey);
    }

    @Override
    public @Nullable AttributeWrapper resolve(@NotNull BuildContext context) {
        String attrKeyStr = Resolvable.resolve(context, this.attributeKey);
        AttributeModifier.Operation operation = this.operation.resolve(context);
        Double amountVal = Resolvable.resolve(context, this.amount);
        String slotKeyStr = Resolvable.resolve(context, this.slotKey);
        NamespacedKey nsk = Resolvable.resolve(context, this.namespacedKey);

        if (attrKeyStr == null || operation == null || amountVal == null || slotKeyStr == null) return null;

        NamespacedKey attrNsk = NamespacedKey.fromString(attrKeyStr.toLowerCase(Locale.ROOT));
        if (attrNsk == null) return null;
        Attribute attribute = Registry.ATTRIBUTE.get(attrNsk);
        if (attribute == null) return null;

        EquipmentSlotGroup slot = EquipmentSlotGroup.getByName(slotKeyStr);
        if (slot == null) return null;


        return new AttributeWrapper(attribute, operation, amountVal, slot, nsk);
    }

    /**
     * Writes the modifier map {@link #fromMap} reads: {@code type}, {@code operation}, {@code amount}, {@code slot} and, when set, {@code name}.
     */
    @Override
    public @NotNull Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", this.attributeKey.serialize());
        map.put("operation", this.operation.serialize());
        map.put("amount", this.amount.serialize());
        map.put("slot", this.slotKey.serialize());
        if (this.namespacedKey != null) map.put("name", this.namespacedKey.serialize());
        return map;
    }
}
