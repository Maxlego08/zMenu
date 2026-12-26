package fr.maxlego08.menu.api.text;

import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.ValueTag;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * <p>Formats the texts of zMenu with the text engine and applies them to items, inventories and players.</p>
 * <p>Adds support for <a href="https://docs.advntr.dev/minimessage/index.html">MiniMessage</a> in ItemStacks and messages</p>
 */
public interface MetaUpdater extends MessageSender {

    /**
     * Empties any cache of parsed text this updater keeps.
     *
     * <p>Called on reload so that a name or lore edited in a configuration file is parsed again
     * instead of being served from the previous parse.</p>
     */
    void clearCache();

    /**
     * Adds MiniMessage tags whose output is always the same (a font's glyphs): they are read once, when a text is
     * compiled. For a tag whose output changes with the viewer or with time, use {@link #withValueTag}.
     *
     * @param tagResolver the tags
     */
    void withTagResolver(@NotNull TagResolver tagResolver);

    /**
     * Adds a tag computed at each render, for the viewer ({@code <name:args>}, also {@code %name:args%}): a value
     * that changes with the player or with time. A text using it is never kept as a built item.
     *
     * @param name the tag's name
     * @param tag  computes the value
     */
    default void withValueTag(@NotNull String name, @NotNull ValueTag tag) {
        this.getTextService().flow().valueTag(name, tag);
    }

    /**
     * Builds the MiniMessage instance again with the tag resolvers added so far and gives them to the text service.
     */
    void buildMiniMessage();

    /**
     * Formats a text.
     *
     * @param text the text, may be null
     * @return the formatted component, empty for null
     */
    @NotNull Component getComponent(@Nullable String text);

    /**
     * Returns the text service.
     *
     * @return the text service zMenu formats with
     */
    default @NotNull TextService getTextService() {
        return TextService.get();
    }

    /**
     * Renders a configured text for a player: compiled once (cached by its text), rendered with zMenu's placeholders,
     * then PlaceholderAPI's. Use it instead of {@code getComponent(plugin.parse(player, placeholders.parse(text)))}.
     *
     * @param text         the text as configured, its placeholders not resolved
     * @param placeholders zMenu's placeholders, or null for PlaceholderAPI only
     * @param player       the player PlaceholderAPI is asked for and who sees the text, or null for neither
     * @return the component
     */
    @NotNull Component render(@NotNull String text, @Nullable Placeholders placeholders, @Nullable Player player);

    /**
     * Updates the display name of the {@link ItemMeta}.
     *
     * @param itemMeta The ItemMeta to be updated.
     * @param text     The text to set as the display name.
     * @param player   The player for whom MiniMessage will be applied.
     */
    void updateDisplayName(@NotNull ItemMeta itemMeta, @Nullable String text, @Nullable Player player);

    /**
     * Updates the display name of the {@link ItemMeta}.
     *
     * @param itemMeta      The ItemMeta to be updated.
     * @param text          The text to set as the display name.
     * @param offlinePlayer The player for whom MiniMessage will be applied.
     */
    void updateDisplayName(@NotNull ItemMeta itemMeta, @Nullable String text, @Nullable OfflinePlayer offlinePlayer);

    /**
     * Sets an item's display name, already formatted.
     *
     * @param itemMeta the meta to update
     * @param name     the display name
     */
    void updateDisplayName(@NotNull ItemMeta itemMeta, @NotNull Component name);

    /**
     * Updates the lore of the {@link ItemMeta}.
     *
     * @param itemMeta The ItemMeta to be updated.
     * @param lore     The lore to set.
     * @param loreType The lore type.
     */
    void updateLore(@NotNull ItemMeta itemMeta, @NotNull List<String> lore, @NotNull LoreType loreType);

    /**
     * Formats lore lines as {@link #updateLore} does: not italic, except the parts that ask for it.
     *
     * @param lore the lines
     * @return one component per line, to change before {@link #updateLoreComponents}
     * @since 1.2.0.0
     */
    @NotNull List<Component> formatLore(@NotNull List<String> lore);

    /**
     * Sets an item's lore, already formatted.
     *
     * @param itemMeta the meta to update
     * @param lore     the lore lines
     * @param loreType how the lines are combined with the existing lore
     */
    void updateLoreComponents(@NotNull ItemMeta itemMeta, @NotNull List<Component> lore, @NotNull LoreType loreType);

    /**
     * Create an {@link Inventory}
     *
     * @param inventoryName   Inventory Name.
     * @param size            Inventory size.
     * @param inventoryHolder Inventory Holder.
     * @return Inventory with colored name
     */
    @NotNull
    Inventory createInventory(@NotNull String inventoryName, int size, @Nullable InventoryHolder inventoryHolder);

    /**
     * Create an {@link Inventory}
     *
     * @param inventoryName   Inventory Name.
     * @param inventoryHolder Inventory Holder.
     * @param inventoryType   Inventory Type.
     * @return Inventory with colored name
     */
    @NotNull
    Inventory createInventory(@NotNull String inventoryName, @NotNull InventoryType inventoryType, @Nullable InventoryHolder inventoryHolder);

    /**
     * Creates a chest inventory with a formatted title.
     *
     * @param title  the title
     * @param size   the size, a multiple of 9
     * @param holder the holder
     * @return the inventory
     */
    default @NotNull Inventory createInventory(@NotNull Component title, int size, @Nullable InventoryHolder holder) {
        return Bukkit.createInventory(holder, size, title);
    }

    /**
     * Creates an inventory of a type with a formatted title.
     *
     * @param title  the title
     * @param type   the type
     * @param holder the holder
     * @return the inventory
     */
    default @NotNull Inventory createInventory(@NotNull Component title, @NotNull InventoryType type, @Nullable InventoryHolder holder) {
        return Bukkit.createInventory(holder, type, title);
    }

    /**
     * Opens a book for the specified player.
     *
     * @param player The player who will view the book.
     * @param title  The title of the book.
     * @param author The author of the book.
     * @param lines  The lines of the book.
     */
    void openBook(@NotNull Player player, @NotNull String title, @NotNull String author, @NotNull List<String> lines);

    /**
     * Formats a text and writes it back as legacy text, with section sign color codes.
     *
     * @param message the text, may be null
     * @return the legacy text, or null for null
     */
    @Contract("null -> null; !null -> !null")
    String getLegacyMessage(String message);

    /**
     * Writes a component as MiniMessage text.
     *
     * @param component the component, may be null
     * @return the MiniMessage text, or null for null
     */
    default String getMiniMessage(Component component) {
        return component == null ? null : MiniMessage.miniMessage().serialize(component);
    }
}
