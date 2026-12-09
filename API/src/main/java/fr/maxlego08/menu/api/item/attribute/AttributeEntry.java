package fr.maxlego08.menu.api.item.attribute;

import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.jetbrains.annotations.NotNull;

/**
 * An attribute modifier as stored on an item.
 *
 * @param attribute the modified attribute
 * @param modifier  the modifier
 */
public record AttributeEntry(@NotNull Attribute attribute,@NotNull AttributeModifier modifier) {}