package fr.maxlego08.menu.api.item;

import fr.maxlego08.menu.api.config.SectionSerializable;
import fr.maxlego08.menu.api.item.attribute.AttributeMergeStrategy;
import fr.maxlego08.menu.api.item.attribute.AttributeWrapper;
import fr.maxlego08.menu.api.item.meta.Banner;
import fr.maxlego08.menu.api.item.meta.Firework;
import fr.maxlego08.menu.api.item.meta.LeatherArmor;
import fr.maxlego08.menu.api.item.meta.Potion;
import fr.maxlego08.menu.api.item.meta.TrimConfiguration;
import fr.maxlego08.menu.api.text.LoreType;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.robie.minimessageflow.Template;
import fr.robie.minimessageflow.TemplateList;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.OfflinePlayer;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public interface MenuItem extends MenuItemStackContext, SectionSerializable {

    /**
     * Build an item stack using the provided build context.
     * This method constructs an ItemStack instance based on the given context,
     * applying any necessary configurations and customizations.
     *
     * @param context The build context containing relevant information.
     * @return The constructed ItemStack.
     */
    ItemStack build(BuildContext context);

    /**
     * Build an item stack using the provided player context.
     * This method constructs an ItemStack instance for the player,
     * applying any necessary configurations and customizations.
     *
     * @param player The player for whom the item stack is being built.
     * @return The constructed ItemStack for the specified player.
     */
    ItemStack build(Player player);

    /**
     * Build an item stack using the given player and whether to use the cache or not.
     *
     * @param player   The player to use to build the item stack.
     * @param useCache Whether to use the cache or not.
     * @return The built item stack.
     */
    ItemStack build(Player player, boolean useCache);

    /**
     * Build an item stack using the given player, use cache and placeholders.
     *
     * @param player       The player to use to build the item stack.
     * @param useCache     Whether to use the cache or not.
     * @param placeholders The placeholders to use in the item stack construction.
     * @return The built item stack.
     */
    ItemStack build(Player player, boolean useCache, Placeholders placeholders);

    String getDura();

    int parseDura(Player player);

    int parseDura(OfflinePlayer offlinePlayer, Placeholders placeholders);

    Potion getPotion();

    /**
     * Parses the configured amount for the provided player.
     *
     * @param player the player context.
     * @return the parsed amount.
     */
    int parseAmount(Player player);

    /**
     * Parses the configured amount for the provided player using placeholders.
     *
     * @param player       the player context.
     * @param placeholders placeholder values to apply.
     * @return the parsed amount.
     */
    int parseAmount(Player player, Placeholders placeholders);

    /**
     * Parses the configured amount for the provided offline player using placeholders.
     *
     * @param offlinePlayer the offline player context.
     * @param placeholders  placeholder values to apply.
     * @return the parsed amount.
     */
    int parseAmount(OfflinePlayer offlinePlayer, Placeholders placeholders);

    /**
     * Writes this item in the format the item loader reads.
     *
     * @param section The section to write into.
     * @throws UnsupportedOperationException If this implementation cannot be serialized.
     */
    @Override
    default void serialize(@NotNull ConfigurationSection section) {
        throw new UnsupportedOperationException(this.getClass().getName() + " cannot be serialized");
    }

    /**
     * @return a builder holding a copy of this item, to build a changed one; this item does not change
     */
    @NotNull MenuItemBuilder toBuilder();

    /**
     * @param component an item component
     * @return a copy of this item with the component added
     */
    default @NotNull MenuItem with(@NotNull ItemComponent component) {
        return this.toBuilder().component(component).build();
    }

}
