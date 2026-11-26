package fr.maxlego08.menu.api.item;

import fr.maxlego08.menu.api.item.attribute.AttributeMergeStrategy;
import fr.maxlego08.menu.api.item.attribute.AttributeWrapper;
import fr.maxlego08.menu.api.item.meta.Banner;
import fr.maxlego08.menu.api.item.meta.Firework;
import fr.maxlego08.menu.api.item.meta.LeatherArmor;
import fr.maxlego08.menu.api.item.meta.Potion;
import fr.maxlego08.menu.api.item.meta.TrimConfiguration;
import fr.maxlego08.menu.api.text.LoreType;
import fr.robie.minimessageflow.Template;
import fr.robie.minimessageflow.TemplateList;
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

    @NotNull MenuItemBuilder material(String material);

    @NotNull MenuItemBuilder targetPlayer(String targetPlayer);

    @NotNull MenuItemBuilder amount(String amount);

    @NotNull MenuItemBuilder amountType(AmountType amountType);

    @NotNull MenuItemBuilder url(String url);

    @NotNull MenuItemBuilder data(String data);

    @NotNull MenuItemBuilder durability(int durability);

    @NotNull MenuItemBuilder durability(String durability);

    @NotNull MenuItemBuilder potion(Potion potion);

    @NotNull MenuItemBuilder lore(List<String> lore);

    @NotNull MenuItemBuilder flags(List<ItemFlag> flags);

    @NotNull MenuItemBuilder displayName(String displayName);

    @NotNull MenuItemBuilder glowing(boolean isGlowing);

    @NotNull MenuItemBuilder modelId(String modelID);

    @NotNull MenuItemBuilder modelId(int modelID);

    @NotNull MenuItemBuilder enchantments(Map<Enchantment, Integer> enchantments);

    @NotNull MenuItemBuilder attributes(List<AttributeWrapper> attributes);

    @NotNull MenuItemBuilder attributeMergeStrategy(AttributeMergeStrategy attributeMergeStrategy);

    @NotNull MenuItemBuilder banner(Banner banner);

    @NotNull MenuItemBuilder firework(Firework firework);

    @NotNull MenuItemBuilder leatherArmor(LeatherArmor leatherArmor);

    @NotNull MenuItemBuilder tooltipStyle(String toolTipStyle);

    @NotNull MenuItemBuilder translatedDisplayName(Map<String, String> translatedDisplayName);

    @NotNull MenuItemBuilder translatedLore(Map<String, List<String>> translatedLore);

    @NotNull MenuItemBuilder displayNameTemplate(@Nullable Template displayName);

    @NotNull MenuItemBuilder loreTemplate(@NotNull TemplateList lore);

    @NotNull MenuItemBuilder maxStackSize(int maxStackSize);

    @NotNull MenuItemBuilder maxDamage(int maxDamage);

    @NotNull MenuItemBuilder damage(int damage);

    @NotNull MenuItemBuilder repairCost(int repairCost);

    @NotNull MenuItemBuilder unbreakableEnabled(Boolean unbreakableEnabled);

    @NotNull MenuItemBuilder unbreakableShowInTooltip(Boolean unbreakableShowInTooltip);

    @NotNull MenuItemBuilder fireResistant(Boolean fireResistant);

    @NotNull MenuItemBuilder hideTooltip(Boolean hideTooltip);

    @NotNull MenuItemBuilder hideAdditionalTooltip(Boolean hideAdditionalTooltip);

    @NotNull MenuItemBuilder enchantmentGlint(Boolean enchantmentGlint);

    @NotNull MenuItemBuilder enchantmentShowInTooltip(Boolean enchantmentShowInTooltip);

    @NotNull MenuItemBuilder attributeShowInTooltip(Boolean attributeShowInTooltip);

    @NotNull MenuItemBuilder trimConfiguration(TrimConfiguration trimConfiguration);

    @NotNull MenuItemBuilder itemRarity(MenuItemRarity itemRarity);

    @NotNull MenuItemBuilder centerLore(boolean centerLore);

    @NotNull MenuItemBuilder centerName(boolean centerName);

    @NotNull MenuItemBuilder loreType(LoreType loreType);

    @NotNull MenuItemBuilder itemModel(NamespacedKey itemModel);

    @NotNull MenuItemBuilder itemModel(String itemModel);

    @NotNull MenuItemBuilder equippedModel(String equippedModel);

    @NotNull MenuItemBuilder clearDefaultAttributes(boolean clearDefaultAttributes);

    @NotNull MenuItemBuilder component(@NotNull ItemComponent itemMetadata);

    /**
     * @return the item; the builder must not be used after
     */
    @NotNull MenuItem build();
}
