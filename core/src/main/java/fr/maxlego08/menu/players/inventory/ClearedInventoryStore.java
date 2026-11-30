package fr.maxlego08.menu.players.inventory;

import fr.maxlego08.menu.api.menu.saved.ClearedInventory;
import fr.maxlego08.menu.zcore.logger.Logger;
import net.kyori.adventure.key.Key;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Reads and writes the emptied inventory of a player in their own persistent data, saved with the inventory itself.
 *
 * <p>Items are kept as {@link ItemStack#serializeAsBytes()} bytes, decoded only when they are given back: an item that
 * cannot be decoded any more (a server downgrade, a removed item plugin) is moved to the quarantine list, never
 * dropped. A record of an unknown version is moved aside the same way, never guessed.</p>
 */
final class ClearedInventoryStore {

    static final int VERSION = 1;
    static final String SUSPECTED_DUPLICATE_PREFIX = "suspected_duplicate_";
    static final String UNREADABLE_PREFIX = "unreadable_inventory_";

    private final NamespacedKey recordKey;
    private final NamespacedKey pendingKey;
    private final NamespacedKey quarantineKey;
    private final NamespacedKey legacyKey;
    private final Plugin plugin;
    private final RecoveryLog recoveryLog;
    private final NamespacedKey versionKey;
    private final NamespacedKey modeKey;
    private final NamespacedKey storedKey;
    private final NamespacedKey serverKey;
    private final NamespacedKey timeKey;
    private final NamespacedKey slotsKey;
    private final NamespacedKey itemsKey;
    private final NamespacedKey stashKey;
    private final NamespacedKey stashSlotsKey;

    ClearedInventoryStore(@NotNull Plugin plugin, @NotNull RecoveryLog recoveryLog) {
        this.plugin = plugin;
        this.recoveryLog = recoveryLog;
        this.recordKey = new NamespacedKey(plugin, "cleared_inventory");
        this.pendingKey = new NamespacedKey(plugin, "pending_items");
        this.quarantineKey = new NamespacedKey(plugin, "quarantined_items");
        this.legacyKey = new NamespacedKey(plugin, "legacy_inventory_given");
        this.versionKey = new NamespacedKey(plugin, "version");
        this.modeKey = new NamespacedKey(plugin, "mode");
        this.storedKey = new NamespacedKey(plugin, "stored");
        this.serverKey = new NamespacedKey(plugin, "server");
        this.timeKey = new NamespacedKey(plugin, "time");
        this.slotsKey = new NamespacedKey(plugin, "slots");
        this.itemsKey = new NamespacedKey(plugin, "items");
        this.stashKey = new NamespacedKey(plugin, "stash");
        this.stashSlotsKey = new NamespacedKey(plugin, "stash_slots");
    }

    /**
     * The emptied inventory as written: items still encoded. {@code stashSlots} holds the slot each set-aside item was
     * in, -1 when unknown (records written before the slots were kept), in the order of {@code stash}.
     */
    record Record(@NotNull Key mode, boolean stored, @NotNull Map<Integer, byte[]> saved, @NotNull List<byte[]> stash,
                  @NotNull List<Integer> stashSlots, @NotNull String server, long time) {

        ClearedInventory view() {
            return new ClearedInventory(this.mode, this.stored, new TreeSet<>(this.saved.keySet()), this.stash.size(), this.server, Instant.ofEpochMilli(this.time));
        }

        /**
         * @return the slot the set-aside item at {@code index} was in, or -1
         */
        int stashSlot(int index) {
            return index < this.stashSlots.size() ? this.stashSlots.get(index) : -1;
        }
    }

    boolean has(@NotNull Player player) {
        return player.getPersistentDataContainer().has(this.recordKey, PersistentDataType.TAG_CONTAINER);
    }

    /**
     * @return the record, or null when there is none or it could not be read (then it is moved aside)
     */
    @Nullable Record read(@NotNull Player player) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        PersistentDataContainer container = data.get(this.recordKey, PersistentDataType.TAG_CONTAINER);
        if (container == null) return null;
        try {
            return this.parse(container);
        } catch (Exception exception) {
            NamespacedKey aside = this.moveAside(player, UNREADABLE_PREFIX);
            Logger.error("The emptied inventory of " + player.getName() + " (" + player.getUniqueId() + ") could not be read and was kept as " + (aside == null ? "?" : aside.asString()), exception);
            if (aside != null) this.recoveryLog.write(player, "unreadable-record", Map.of("kept-as", aside.asString(), "error", String.valueOf(exception.getMessage())), container);
            return null;
        }
    }

    /**
     * Reads a record written by {@link #write}.
     *
     * @throws IllegalStateException when it is of another version or broken
     */
    @NotNull Record parse(@NotNull PersistentDataContainer container) {
        Integer version = container.get(this.versionKey, PersistentDataType.INTEGER);
        if (version == null || version != VERSION) {
            throw new IllegalStateException("unknown version " + version);
        }
        String mode = container.getOrDefault(this.modeKey, PersistentDataType.STRING, "zmenu:default");
        boolean stored = container.getOrDefault(this.storedKey, PersistentDataType.BOOLEAN, true);
        int[] slots = container.getOrDefault(this.slotsKey, PersistentDataType.INTEGER_ARRAY, new int[0]);
        List<byte[]> items = container.getOrDefault(this.itemsKey, PersistentDataType.LIST.byteArrays(), List.of());
        if (slots.length != items.size()) {
            throw new IllegalStateException(slots.length + " slots for " + items.size() + " items");
        }
        Map<Integer, byte[]> saved = new LinkedHashMap<>();
        for (int index = 0; index < slots.length; index++) {
            saved.put(slots[index], items.get(index));
        }
        List<byte[]> stash = new ArrayList<>(container.getOrDefault(this.stashKey, PersistentDataType.LIST.byteArrays(), List.of()));
        int[] writtenSlots = container.getOrDefault(this.stashSlotsKey, PersistentDataType.INTEGER_ARRAY, new int[0]);
        List<Integer> stashSlots = new ArrayList<>(stash.size());
        for (int index = 0; index < stash.size(); index++) {
            stashSlots.add(writtenSlots.length == stash.size() ? writtenSlots[index] : -1);
        }
        String server = container.getOrDefault(this.serverKey, PersistentDataType.STRING, "");
        long time = container.getOrDefault(this.timeKey, PersistentDataType.LONG, 0L);
        return new Record(Key.key(mode), stored, saved, stash, stashSlots, server, time);
    }

    /**
     * @return the records moved aside ({@link #SUSPECTED_DUPLICATE_PREFIX}, {@link #UNREADABLE_PREFIX}), by key
     */
    @NotNull Map<NamespacedKey, PersistentDataContainer> setAside(@NotNull Player player) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        Map<NamespacedKey, PersistentDataContainer> records = new LinkedHashMap<>();
        for (NamespacedKey key : data.getKeys()) {
            if (!key.getNamespace().equals(this.recordKey.getNamespace())) continue;
            if (!key.getKey().startsWith(SUSPECTED_DUPLICATE_PREFIX) && !key.getKey().startsWith(UNREADABLE_PREFIX)) continue;
            PersistentDataContainer container = data.get(key, PersistentDataType.TAG_CONTAINER);
            if (container != null) records.put(key, container);
        }
        return records;
    }

    /**
     * @return the fingerprints of the zMenu 1.1 entries already given back to the player
     */
    @NotNull java.util.Set<String> legacyGiven(@NotNull Player player) {
        return new java.util.LinkedHashSet<>(player.getPersistentDataContainer().getOrDefault(this.legacyKey, PersistentDataType.LIST.strings(), List.of()));
    }

    void setLegacyGiven(@NotNull Player player, @NotNull java.util.Set<String> fingerprints) {
        if (fingerprints.isEmpty()) return;
        player.getPersistentDataContainer().set(this.legacyKey, PersistentDataType.LIST.strings(), new ArrayList<>(fingerprints));
    }

    void removeSetAside(@NotNull Player player, @NotNull NamespacedKey key) {
        player.getPersistentDataContainer().remove(key);
    }

    @NotNull List<byte[]> quarantined(@NotNull Player player) {
        return new ArrayList<>(player.getPersistentDataContainer().getOrDefault(this.quarantineKey, PersistentDataType.LIST.byteArrays(), List.of()));
    }

    void setQuarantined(@NotNull Player player, @NotNull List<byte[]> items) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        if (items.isEmpty()) data.remove(this.quarantineKey);
        else data.set(this.quarantineKey, PersistentDataType.LIST.byteArrays(), items);
    }

    /**
     * Moves the record, as written, to a key of its own: it is no longer given back, and never deleted.
     *
     * @return the key it was moved to, or null when there was no record
     */
    @Nullable NamespacedKey moveAside(@NotNull Player player, @NotNull String prefix) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        PersistentDataContainer container = data.get(this.recordKey, PersistentDataType.TAG_CONTAINER);
        if (container == null) return null;
        NamespacedKey aside = new NamespacedKey(this.plugin, prefix + System.currentTimeMillis());
        data.set(aside, PersistentDataType.TAG_CONTAINER, container);
        data.remove(this.recordKey);
        return aside;
    }

    void write(@NotNull Player player, @NotNull Record record) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        PersistentDataContainer container = data.getAdapterContext().newPersistentDataContainer();
        container.set(this.versionKey, PersistentDataType.INTEGER, VERSION);
        container.set(this.modeKey, PersistentDataType.STRING, record.mode().asString());
        container.set(this.storedKey, PersistentDataType.BOOLEAN, record.stored());
        container.set(this.serverKey, PersistentDataType.STRING, record.server());
        container.set(this.timeKey, PersistentDataType.LONG, record.time());
        int[] slots = new int[record.saved().size()];
        List<byte[]> items = new ArrayList<>(record.saved().size());
        int index = 0;
        for (Map.Entry<Integer, byte[]> entry : record.saved().entrySet()) {
            slots[index++] = entry.getKey();
            items.add(entry.getValue());
        }
        container.set(this.slotsKey, PersistentDataType.INTEGER_ARRAY, slots);
        container.set(this.itemsKey, PersistentDataType.LIST.byteArrays(), items);
        container.set(this.stashKey, PersistentDataType.LIST.byteArrays(), record.stash());
        int[] stashSlots = new int[record.stash().size()];
        for (int stashIndex = 0; stashIndex < stashSlots.length; stashIndex++) stashSlots[stashIndex] = record.stashSlot(stashIndex);
        container.set(this.stashSlotsKey, PersistentDataType.INTEGER_ARRAY, stashSlots);
        data.set(this.recordKey, PersistentDataType.TAG_CONTAINER, container);
    }

    void remove(@NotNull Player player) {
        player.getPersistentDataContainer().remove(this.recordKey);
    }

    @NotNull List<byte[]> pending(@NotNull Player player) {
        return new ArrayList<>(player.getPersistentDataContainer().getOrDefault(this.pendingKey, PersistentDataType.LIST.byteArrays(), List.of()));
    }

    void setPending(@NotNull Player player, @NotNull List<byte[]> pending) {
        PersistentDataContainer data = player.getPersistentDataContainer();
        if (pending.isEmpty()) data.remove(this.pendingKey);
        else data.set(this.pendingKey, PersistentDataType.LIST.byteArrays(), pending);
    }

    void quarantine(@NotNull Player player, @NotNull Collection<byte[]> items) {
        if (items.isEmpty()) return;
        PersistentDataContainer data = player.getPersistentDataContainer();
        List<byte[]> quarantined = new ArrayList<>(data.getOrDefault(this.quarantineKey, PersistentDataType.LIST.byteArrays(), List.of()));
        quarantined.addAll(items);
        data.set(this.quarantineKey, PersistentDataType.LIST.byteArrays(), quarantined);
        Logger.info(items.size() + " items of " + player.getName() + " (" + player.getUniqueId() + ") could not be decoded and were kept in " + this.quarantineKey.asString(), Logger.LogType.ERROR);
        this.recoveryLog.write(player, "quarantine", Map.of("kept-in", this.quarantineKey.asString()), "items", items);
    }

    static byte[] encode(@NotNull ItemStack itemStack) {
        return itemStack.serializeAsBytes();
    }

    /**
     * @return the item, or null when it cannot be decoded
     */
    static @Nullable ItemStack decode(byte[] bytes) {
        try {
            ItemStack itemStack = ItemStack.deserializeBytes(bytes);
            return itemStack.isEmpty() ? null : itemStack;
        } catch (Exception exception) {
            Logger.error("Unable to decode a saved item", exception);
            return null;
        }
    }
}
