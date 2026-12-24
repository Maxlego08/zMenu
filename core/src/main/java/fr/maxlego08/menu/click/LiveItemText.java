package fr.maxlego08.menu.click;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The names and the lore each player is shown on the tagged items whose text has placeholders. Only the packets carry this
 * text: the item in the inventory never changes, so two of them still go in one stack.
 *
 * <p>The client does not tell the server when a player looks at an item. The text is read when the player may be about to,
 * see {@link LiveItemTextListener}, on the thread of the player; the packets only read what was kept.</p>
 */
public final class LiveItemText {

    private final OpenItemIndex openItems;
    private final Map<UUID, Map<String, Text>> shown = new ConcurrentHashMap<>();

    public LiveItemText(@NotNull OpenItemIndex openItems) {
        this.openItems = openItems;
    }

    private record Text(@Nullable Component name, @Nullable Component itemName, @Nullable List<Component> lore) {

        private static Text of(ItemMeta meta) {
            return new Text(meta.displayName(), meta.hasItemName() ? meta.itemName() : null, meta.lore());
        }

        private ItemStack on(ItemStack itemStack) {
            ItemStack copy = itemStack.clone();
            copy.editMeta(meta -> {
                meta.displayName(this.name);
                meta.itemName(this.itemName);
                meta.lore(this.lore);
            });
            return copy;
        }
    }

    /**
     * @return what the text of an item depends on, besides the player: the menu, and the uses left
     */
    private static String key(String menu, ItemStack itemStack) {
        return ItemUses.isUsed(itemStack) ? menu + " " + ItemUses.left(itemStack, Integer.MAX_VALUE) : menu;
    }

    static @NotNull ItemStack withTextOf(@NotNull ItemStack itemStack, @NotNull ItemStack other) {
        return Text.of(other.getItemMeta()).on(itemStack);
    }

    /**
     * @return whether the player has such an item, so the packets have to be read; from any thread
     */
    public boolean isShownTo(@NotNull UUID playerUniqueId) {
        return this.shown.containsKey(playerUniqueId);
    }

    /**
     * Gives an item the text its player is shown, from any thread.
     *
     * @return the item to send, a copy, or null when it is sent as it is
     */
    public @Nullable ItemStack shown(@NotNull UUID playerUniqueId, @NotNull ItemStack itemStack) {
        Map<String, Text> texts = this.shown.get(playerUniqueId);
        if (texts == null || itemStack.isEmpty()) return null;
        String menu = OpenItemTag.read(itemStack);
        Text text = menu == null ? null : texts.get(key(menu, itemStack));
        return text == null || text.equals(Text.of(itemStack.getItemMeta())) ? null : text.on(itemStack);
    }

    /**
     * Reads the placeholders again for the items the player can see, and sends the inventory when a text changed.
     */
    public void refresh(@NotNull Player player) {
        if (this.read(player, player.getOpenInventory().getTopInventory())) player.updateInventory();
    }

    /**
     * Reads the placeholders again before the content of an inventory is sent.
     */
    void prepare(@NotNull Player player, @NotNull Inventory opened) {
        this.read(player, opened);
    }

    /**
     * Reads the placeholders of an item before it is sent. When the player already sees one of the same menu, the new one
     * is shown with the same text.
     */
    void prepare(@NotNull Player player, @NotNull ItemStack itemStack) {
        if (!this.openItems.hasLiveText()) return;
        Map<String, Text> before = this.shown.getOrDefault(player.getUniqueId(), Map.of());
        Map<String, Text> texts = new ConcurrentHashMap<>(before);
        this.read(player, itemStack, texts);
        if (texts.size() != before.size()) this.shown.put(player.getUniqueId(), texts);
    }

    void forget(@NotNull UUID playerUniqueId) {
        this.shown.remove(playerUniqueId);
    }

    /**
     * @return whether a text is not the one the player was last sent
     */
    private boolean read(Player player, @Nullable Inventory top) {
        UUID playerUniqueId = player.getUniqueId();
        Map<String, Text> texts = new ConcurrentHashMap<>();
        if (this.openItems.hasLiveText()) {
            for (ItemStack item : player.getInventory().getContents()) this.read(player, item, texts);
            if (top != null) {
                for (ItemStack item : top.getContents()) this.read(player, item, texts);
            }
            this.read(player, player.getItemOnCursor(), texts);
        }
        Map<String, Text> before = texts.isEmpty() ? this.shown.remove(playerUniqueId) : this.shown.put(playerUniqueId, texts);
        for (Map.Entry<String, Text> entry : texts.entrySet()) {
            if (before == null || !Objects.equals(entry.getValue(), before.get(entry.getKey()))) return true;
        }
        return false;
    }

    private void read(Player player, @Nullable ItemStack item, Map<String, Text> texts) {
        if (item == null || item.isEmpty()) return;
        OpenItem owner = this.openItems.owner(item);
        if (owner == null || !owner.hasLiveText()) return;
        String key = key(owner.id(), item);
        if (texts.containsKey(key)) return;
        ItemStack built = owner.createLike(player, item);
        if (built != null) texts.put(key, Text.of(built.getItemMeta()));
    }
}
