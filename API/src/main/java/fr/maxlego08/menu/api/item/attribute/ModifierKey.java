package fr.maxlego08.menu.api.item.attribute;

import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlotGroup;

/**
 * Identifies attribute modifiers that target the same attribute, operation and slot group, used when merging modifiers.
 *
 * @param attribute the attribute
 * @param operation the operation
 * @param slotGroup the equipment slot group
 */
public record ModifierKey(Attribute attribute, AttributeModifier.Operation operation, EquipmentSlotGroup slotGroup) {}