package fr.maxlego08.menu.api.item;

import fr.maxlego08.menu.api.item.attribute.AttributeMergeStrategy;
import fr.maxlego08.menu.api.item.attribute.AttributeWrapper;
import fr.maxlego08.menu.api.item.meta.*;
import fr.maxlego08.menu.api.text.LoreType;
import fr.robie.minimessageflow.Template;
import fr.robie.minimessageflow.TemplateList;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Builds a {@link MenuItem}: from {@link ItemStackService#newItem()} for a new item, or {@link MenuItem#toBuilder()} for a
 * copy of an existing one. Each method sets what the key of the same name sets in a menu file, and returns this builder.
 * A built item does not change: build a new one to change it.
 */
public interface MenuItemBuilder {

    /**
     * Sets the material, as written in a menu file: a material name or a {@code loader:value} handled by a {@link MaterialLoader}.
     *
     * @param material the material expression
     * @return this builder
     */
    @NotNull MenuItemBuilder material(String material);

    /**
     * Sets the material.
     *
     * @param material the material
     * @return this builder
     */
    @NotNull MenuItemBuilder material(Material material);

    /**
     * Sets the player the placeholders are resolved for, instead of the viewer.
     *
     * @param targetPlayer the player name or a placeholder
     * @return this builder
     */
    @NotNull MenuItemBuilder targetPlayer(String targetPlayer);

    /**
     * Sets the amount, which may contain placeholders.
     *
     * @param amount the amount expression
     * @return this builder
     */
    @NotNull MenuItemBuilder amount(String amount);

    /**
     * Sets how the amount is applied to the base item.
     *
     * @param amountType the amount type
     * @return this builder
     */
    @NotNull MenuItemBuilder amountType(AmountType amountType);

    /**
     * Sets the head texture, as a texture URL or value.
     *
     * @param url the texture
     * @return this builder
     */
    @NotNull MenuItemBuilder url(String url);

    /**
     * Sets the legacy data value.
     *
     * @param data the data value expression
     * @return this builder
     */
    @NotNull MenuItemBuilder data(String data);

    /**
     * Sets the durability (damage).
     *
     * @param durability the damage
     * @return this builder
     */
    @NotNull MenuItemBuilder durability(int durability);

    /**
     * Sets the durability (damage), which may contain placeholders.
     *
     * @param durability the damage expression
     * @return this builder
     */
    @NotNull MenuItemBuilder durability(String durability);

    /**
     * Sets the potion.
     *
     * @param potion the potion
     * @return this builder
     */
    @NotNull MenuItemBuilder potion(Potion potion);

    /**
     * Sets the lore lines.
     *
     * @param lore the lines
     * @return this builder
     */
    @NotNull MenuItemBuilder lore(List<String> lore);

    /**
     * Sets the item flags.
     *
     * @param flags the flags
     * @return this builder
     */
    @NotNull MenuItemBuilder flags(List<ItemFlag> flags);

    /**
     * Sets the display name.
     *
     * @param displayName the name
     * @return this builder
     */
    @NotNull MenuItemBuilder displayName(String displayName);

    /**
     * Sets whether the item shows the enchantment glint.
     *
     * @param isGlowing {@code true} to glow
     * @return this builder
     */
    @NotNull MenuItemBuilder glowing(boolean isGlowing);

    /**
     * Sets the custom model data, which may contain placeholders.
     *
     * @param modelID the model data expression
     * @return this builder
     */
    @NotNull MenuItemBuilder modelId(String modelID);

    /**
     * Sets the custom model data.
     *
     * @param modelID the model data
     * @return this builder
     */
    @NotNull MenuItemBuilder modelId(int modelID);

    /**
     * Sets the enchantments.
     *
     * @param enchantments the level of each enchantment
     * @return this builder
     */
    @NotNull MenuItemBuilder enchantments(Map<Enchantment, Integer> enchantments);

    /**
     * Sets the attribute modifiers.
     *
     * @param attributes the modifiers
     * @return this builder
     */
    @NotNull MenuItemBuilder attributes(List<AttributeWrapper> attributes);

    /**
     * Sets how the attribute modifiers are merged with the item's default ones.
     *
     * @param attributeMergeStrategy the strategy
     * @return this builder
     */
    @NotNull MenuItemBuilder attributeMergeStrategy(AttributeMergeStrategy attributeMergeStrategy);

    /**
     * Makes the item a banner.
     *
     * @param banner the banner
     * @return this builder
     */
    @NotNull MenuItemBuilder banner(Banner banner);

    /**
     * Makes the item a firework rocket or star.
     *
     * @param firework the firework
     * @return this builder
     */
    @NotNull MenuItemBuilder firework(Firework firework);

    /**
     * Makes the item a colored leather armor piece.
     *
     * @param leatherArmor the leather armor
     * @return this builder
     */
    @NotNull MenuItemBuilder leatherArmor(LeatherArmor leatherArmor);

    /**
     * Sets the tooltip style.
     *
     * @param toolTipStyle the style key
     * @return this builder
     */
    @NotNull MenuItemBuilder tooltipStyle(String toolTipStyle);

    /**
     * Sets the display name for each client locale.
     *
     * @param translatedDisplayName the name by locale
     * @return this builder
     */
    @NotNull MenuItemBuilder translatedDisplayName(Map<String, String> translatedDisplayName);

    /**
     * Sets the lore for each client locale.
     *
     * @param translatedLore the lines by locale
     * @return this builder
     */
    @NotNull MenuItemBuilder translatedLore(Map<String, List<String>> translatedLore);

    /**
     * Sets the display name as a compiled template.
     *
     * @param displayName the template, or {@code null} for none
     * @return this builder
     */
    @NotNull MenuItemBuilder displayNameTemplate(@Nullable Template displayName);

    /**
     * Sets the lore as compiled templates.
     *
     * @param lore the templates
     * @return this builder
     */
    @NotNull MenuItemBuilder loreTemplate(@NotNull TemplateList lore);

    /**
     * Sets the maximum stack size.
     *
     * @param maxStackSize the size, from 1 to 99
     * @return this builder
     */
    @NotNull MenuItemBuilder maxStackSize(int maxStackSize);

    /**
     * Sets the maximum durability.
     *
     * @param maxDamage the maximum durability
     * @return this builder
     */
    @NotNull MenuItemBuilder maxDamage(int maxDamage);

    /**
     * Sets the durability lost.
     *
     * @param damage the damage
     * @return this builder
     */
    @NotNull MenuItemBuilder damage(int damage);

    /**
     * Sets the anvil repair cost.
     *
     * @param repairCost the extra levels
     * @return this builder
     */
    @NotNull MenuItemBuilder repairCost(int repairCost);

    /**
     * Sets whether the item is unbreakable.
     *
     * @param unbreakableEnabled the flag, or {@code null} to leave it unset
     * @return this builder
     */
    @NotNull MenuItemBuilder unbreakableEnabled(Boolean unbreakableEnabled);

    /**
     * Sets whether the unbreakable line is shown in the tooltip.
     *
     * @param unbreakableShowInTooltip the flag, or {@code null} to leave it unset
     * @return this builder
     */
    @NotNull MenuItemBuilder unbreakableShowInTooltip(Boolean unbreakableShowInTooltip);

    /**
     * Sets whether the item entity resists fire and lava.
     *
     * @param fireResistant the flag, or {@code null} to leave it unset
     * @return this builder
     */
    @NotNull MenuItemBuilder fireResistant(Boolean fireResistant);

    /**
     * Sets whether the whole tooltip is hidden.
     *
     * @param hideTooltip the flag, or {@code null} to leave it unset
     * @return this builder
     */
    @NotNull MenuItemBuilder hideTooltip(Boolean hideTooltip);

    /**
     * Sets whether the additional tooltip lines are hidden.
     *
     * @param hideAdditionalTooltip the flag, or {@code null} to leave it unset
     * @return this builder
     */
    @NotNull MenuItemBuilder hideAdditionalTooltip(Boolean hideAdditionalTooltip);

    /**
     * Forces the enchantment glint on or off.
     *
     * @param enchantmentGlint the flag, or {@code null} to leave it unset
     * @return this builder
     */
    @NotNull MenuItemBuilder enchantmentGlint(Boolean enchantmentGlint);

    /**
     * Sets whether the enchantments are shown in the tooltip.
     *
     * @param enchantmentShowInTooltip the flag, or {@code null} to leave it unset
     * @return this builder
     */
    @NotNull MenuItemBuilder enchantmentShowInTooltip(Boolean enchantmentShowInTooltip);

    /**
     * Sets whether the attribute modifiers are shown in the tooltip.
     *
     * @param attributeShowInTooltip the flag, or {@code null} to leave it unset
     * @return this builder
     */
    @NotNull MenuItemBuilder attributeShowInTooltip(Boolean attributeShowInTooltip);

    /**
     * Sets the armor trim.
     *
     * @param trimConfiguration the trim
     * @return this builder
     */
    @NotNull MenuItemBuilder trimConfiguration(TrimConfiguration trimConfiguration);

    /**
     * Sets the rarity.
     *
     * @param itemRarity the rarity
     * @return this builder
     */
    @NotNull MenuItemBuilder itemRarity(MenuItemRarity itemRarity);

    /**
     * Sets whether the lore lines are centered.
     *
     * @param centerLore {@code true} to center
     * @return this builder
     */
    @NotNull MenuItemBuilder centerLore(boolean centerLore);

    /**
     * Sets whether the display name is centered.
     *
     * @param centerName {@code true} to center
     * @return this builder
     */
    @NotNull MenuItemBuilder centerName(boolean centerName);

    /**
     * Sets the width the lore lines are wrapped at, see {@link MenuItemStackContext#getLoreWrap()}.
     *
     * @param width the width in pixels, 0 to leave the lines as they are
     * @return this builder
     */
    @NotNull MenuItemBuilder loreWrap(int width);

    /**
     * Sets how the lore is combined with the lore of the base item.
     *
     * @param loreType the lore type
     * @return this builder
     */
    @NotNull MenuItemBuilder loreType(LoreType loreType);

    /**
     * Sets the item model.
     *
     * @param itemModel the model key
     * @return this builder
     */
    @NotNull MenuItemBuilder itemModel(NamespacedKey itemModel);

    /**
     * Sets the item model.
     *
     * @param itemModel the model key, as {@code namespace:path}
     * @return this builder
     */
    @NotNull MenuItemBuilder itemModel(String itemModel);

    /**
     * Sets the equipment model rendered when the item is worn.
     *
     * @param equippedModel the model key
     * @return this builder
     */
    @NotNull MenuItemBuilder equippedModel(String equippedModel);

    /**
     * Sets whether the default attribute modifiers of the material are removed.
     *
     * @param clearDefaultAttributes {@code true} to remove them
     * @return this builder
     */
    @NotNull MenuItemBuilder clearDefaultAttributes(boolean clearDefaultAttributes);

    /**
     * Adds an item component.
     *
     * @param itemMetadata the component
     * @return this builder
     */
    @NotNull MenuItemBuilder component(@NotNull ItemComponent itemMetadata);

    /**
     * Builds the item.
     *
     * @return the item; the builder must not be used after
     */
    @NotNull MenuItem build();
}
