package fr.maxlego08.menu.itemstack;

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
import fr.maxlego08.menu.ZMenuItemStack;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.AmountType;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.item.MenuItemBuilder;
import fr.maxlego08.menu.api.item.MenuItemRarity;

/**
 * Builds a {@link ZMenuItemStack}: every method calls the setter of the same name on the item being built.
 */
public final class ZMenuItemBuilder implements MenuItemBuilder {

    private ZMenuItemStack item;

    public ZMenuItemBuilder(@NotNull ZMenuItemStack item) {
        this.item = item;
    }

    private ZMenuItemStack item() {
        if (this.item == null) throw new IllegalStateException("this builder already built its item");
        return this.item;
    }

    @Override
    public @NotNull MenuItemBuilder material(String material) {
        this.item().setMaterial(material);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder targetPlayer(String targetPlayer) {
        this.item().setTargetPlayer(targetPlayer);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder amount(String amount) {
        this.item().setAmount(amount);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder amountType(AmountType amountType) {
        this.item().setAmountType(amountType);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder url(String url) {
        this.item().setUrl(url);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder data(String data) {
        this.item().setData(data);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder durability(int durability) {
        this.item().setDurability(durability);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder durability(String durability) {
        this.item().setDurability(durability);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder potion(Potion potion) {
        this.item().setPotion(potion);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder lore(List<String> lore) {
        this.item().setLore(lore);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder flags(List<ItemFlag> flags) {
        this.item().setFlags(flags);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder displayName(String displayName) {
        this.item().setDisplayName(displayName);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder glowing(boolean isGlowing) {
        this.item().setGlowing(isGlowing);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder modelId(String modelID) {
        this.item().setModelID(modelID);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder modelId(int modelID) {
        this.item().setModelID(modelID);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder enchantments(Map<Enchantment, Integer> enchantments) {
        this.item().setEnchantments(enchantments);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder attributes(List<AttributeWrapper> attributes) {
        this.item().setAttributes(attributes);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder attributeMergeStrategy(AttributeMergeStrategy attributeMergeStrategy) {
        this.item().setAttributeMergeStrategy(attributeMergeStrategy);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder banner(Banner banner) {
        this.item().setBanner(banner);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder firework(Firework firework) {
        this.item().setFirework(firework);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder leatherArmor(LeatherArmor leatherArmor) {
        this.item().setLeatherArmor(leatherArmor);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder tooltipStyle(String toolTipStyle) {
        this.item().setToolTipStyle(toolTipStyle);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder translatedDisplayName(Map<String, String> translatedDisplayName) {
        this.item().setTranslatedDisplayName(translatedDisplayName);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder translatedLore(Map<String, List<String>> translatedLore) {
        this.item().setTranslatedLore(translatedLore);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder displayNameTemplate(@Nullable Template displayName) {
        this.item().setDisplayNameTemplate(displayName);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder loreTemplate(@NotNull TemplateList lore) {
        this.item().setLoreTemplate(lore);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder maxStackSize(int maxStackSize) {
        this.item().setMaxStackSize(maxStackSize);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder maxDamage(int maxDamage) {
        this.item().setMaxDamage(maxDamage);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder damage(int damage) {
        this.item().setDamage(damage);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder repairCost(int repairCost) {
        this.item().setRepairCost(repairCost);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder unbreakableEnabled(Boolean unbreakableEnabled) {
        this.item().setUnbreakableEnabled(unbreakableEnabled);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder unbreakableShowInTooltip(Boolean unbreakableShowInTooltip) {
        this.item().setUnbreakableShowInTooltip(unbreakableShowInTooltip);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder fireResistant(Boolean fireResistant) {
        this.item().setFireResistant(fireResistant);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder hideTooltip(Boolean hideTooltip) {
        this.item().setHideTooltip(hideTooltip);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder hideAdditionalTooltip(Boolean hideAdditionalTooltip) {
        this.item().setHideAdditionalTooltip(hideAdditionalTooltip);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder enchantmentGlint(Boolean enchantmentGlint) {
        this.item().setEnchantmentGlint(enchantmentGlint);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder enchantmentShowInTooltip(Boolean enchantmentShowInTooltip) {
        this.item().setEnchantmentShowInTooltip(enchantmentShowInTooltip);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder attributeShowInTooltip(Boolean attributeShowInTooltip) {
        this.item().setAttributeShowInTooltip(attributeShowInTooltip);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder trimConfiguration(TrimConfiguration trimConfiguration) {
        this.item().setTrimConfiguration(trimConfiguration);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder itemRarity(MenuItemRarity itemRarity) {
        this.item().setItemRarity(itemRarity);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder centerLore(boolean centerLore) {
        this.item().setCenterLore(centerLore);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder centerName(boolean centerName) {
        this.item().setCenterName(centerName);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder loreType(LoreType loreType) {
        this.item().setLoreType(loreType);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder itemModel(NamespacedKey itemModel) {
        this.item().setItemModel(itemModel);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder itemModel(String itemModel) {
        this.item().setItemModel(itemModel);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder equippedModel(String equippedModel) {
        this.item().setEquippedModel(equippedModel);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder clearDefaultAttributes(boolean clearDefaultAttributes) {
        this.item().setClearDefaultAttributes(clearDefaultAttributes);
        return this;
    }

    @Override
    public @NotNull MenuItemBuilder component(@NotNull ItemComponent itemMetadata) {
        this.item().addItemComponent(itemMetadata);
        return this;
    }

    @Override
    public @NotNull MenuItem build() {
        ZMenuItemStack built = this.item();
        this.item = null;
        return built;
    }
}
