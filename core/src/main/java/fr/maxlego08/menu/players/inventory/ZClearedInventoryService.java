package fr.maxlego08.menu.players.inventory;

import fr.maxlego08.menu.api.text.Placeholders;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import fr.maxlego08.menu.api.menu.saved.ClearedInventory;
import fr.maxlego08.menu.api.menu.saved.ClearedInventoryService;
import fr.maxlego08.menu.api.menu.saved.LeaveReason;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.common.utils.nms.ItemStackUtils;
import fr.maxlego08.menu.storage.ZStorageManager;
import fr.maxlego08.menu.view.BaseMenuView;
import fr.maxlego08.menu.zcore.logger.Logger;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * {@link ClearedInventoryService} on the player's persistent data, see {@link ClearedInventoryStore}.
 *
 * <p>Giving the inventory back is one algorithm for every reason: remove the menu items, take out what the player got
 * meanwhile, put the stored items back in their slots (empty by then, so nothing is overwritten), add what was taken
 * out, and keep what does not fit as pending items. After a crash ({@link LeaveReason#RECOVERY}) the same happens,
 * unless the whole stored inventory is still in place, see {@link #isStillInPlace}.</p>
 *
 * <p>Inventories saved in the {@code saved_inventories} table by zMenu 1.1 are read before the player joins and given
 * back the same careful way, then deleted once the player data holding them is saved.</p>
 */
public class ZClearedInventoryService implements ClearedInventoryService, Listener {

    private static final int OFF_HAND = 40;
    private static final int STORAGE_SIZE = 36;
    private static final long PRE_LOGIN_TIMEOUT_SECONDS = 10;
    private static final Key STASH_ONLY = ZMenuKeys.key("stash");

    private final ZMenuPlugin plugin;
    private final ClearedInventoryStore store;
    private final RecoveryLog recoveryLog;
    private final Map<UUID, String> legacyInventories = new ConcurrentHashMap<>();
    private final Map<UUID, DeathDrops> deathDrops = new ConcurrentHashMap<>();

    public ZClearedInventoryService(@NotNull ZMenuPlugin plugin) {
        this.plugin = plugin;
        this.recoveryLog = new RecoveryLog(plugin);
        this.store = new ClearedInventoryStore(plugin, this.recoveryLog);
    }

    private void logRecord(Player player, String event, ClearedInventoryStore.Record record, Map<String, String> details) {
        Map<String, String> all = new LinkedHashMap<>(details);
        all.put("mode", record.mode().asString());
        all.put("stored", String.valueOf(record.stored()));
        all.put("server", record.server());
        all.put("emptied-at", String.valueOf(record.time()));
        all.put("slots", record.saved().keySet().toString());
        Map<String, java.util.Collection<byte[]>> items = new LinkedHashMap<>();
        items.put("items", record.saved().values());
        items.put("stash", record.stash());
        this.recoveryLog.write(player, event, all, items);
    }

    private static int[] clearedSlots() {
        int[] slots = new int[STORAGE_SIZE + 1];
        for (int slot = 0; slot < STORAGE_SIZE; slot++) slots[slot] = slot;
        slots[STORAGE_SIZE] = OFF_HAND;
        return slots;
    }

    private static final int[] CLEARED_SLOTS = clearedSlots();

    private static boolean isEmpty(@Nullable ItemStack itemStack) {
        return itemStack == null || itemStack.isEmpty();
    }

    private boolean isMarked(@Nullable ItemStack itemStack) {
        return !isEmpty(itemStack) && this.plugin.getDupeManager().isDupeItem(itemStack);
    }

    private String serverId() {
        try {
            String serverId = this.plugin.getVariableService().serverId();
            return serverId == null ? "" : serverId;
        } catch (Exception exception) {
            return "";
        }
    }

    private void hideAll(Player player, ClearInventoryMode mode) {
        for (int slot : CLEARED_SLOTS) mode.hideSlot(player, slot);
    }

    @Override
    public void enter(@NotNull Player player, @NotNull ClearInventoryMode mode) {
        ClearedInventoryStore.Record current = this.store.read(player);
        if (current != null) {
            if (current.mode().equals(mode.key())) {
                if (!mode.storesInventory()) this.hideAll(player, mode);
                return;
            }
            this.leave(player, LeaveReason.SWITCH);
        }

        Map<Integer, byte[]> saved = new LinkedHashMap<>();
        if (mode.storesInventory()) {
            PlayerInventory inventory = player.getInventory();
            for (int slot : CLEARED_SLOTS) {
                ItemStack itemStack = inventory.getItem(slot);
                if (isEmpty(itemStack) || this.isMarked(itemStack)) continue;
                saved.put(slot, ClearedInventoryStore.encode(itemStack));
            }
            this.store.write(player, new ClearedInventoryStore.Record(mode.key(), true, saved, List.of(), List.of(), this.serverId(), System.currentTimeMillis()));
            for (int slot : saved.keySet()) inventory.setItem(slot, null);
        } else {
            this.store.write(player, new ClearedInventoryStore.Record(mode.key(), false, saved, List.of(), List.of(), this.serverId(), System.currentTimeMillis()));
        }
        this.hideAll(player, mode);
    }

    /**
     * Sets an item aside. Without an emptied inventory, a record of its own is written, with a key no mode has and
     * nothing taken out: leaving gives the items back where there is room, without moving the player's other items, and
     * the next {@link #enter} gives them back before emptying the inventory.
     */
    @Override
    public void stash(@NotNull Player player, int slot, @NotNull ItemStack itemStack) {
        if (isEmpty(itemStack)) return;
        ClearedInventoryStore.Record record = this.store.read(player);
        List<byte[]> stash = new ArrayList<>(record == null ? List.of() : record.stash());
        List<Integer> stashSlots = new ArrayList<>(stash.size() + 1);
        for (int index = 0; index < stash.size(); index++) stashSlots.add(record.stashSlot(index));
        stash.add(ClearedInventoryStore.encode(itemStack));
        stashSlots.add(slot);
        if (record == null) {
            this.store.write(player, new ClearedInventoryStore.Record(STASH_ONLY, false, Map.of(), stash, stashSlots, this.serverId(), System.currentTimeMillis()));
        } else {
            this.store.write(player, new ClearedInventoryStore.Record(record.mode(), record.stored(), record.saved(), stash, stashSlots, record.server(), record.time()));
        }
    }

    @Override
    public void leave(@NotNull Player player, @NotNull LeaveReason reason) {
        List<ItemStack> overflow = this.restore(player, reason);
        this.keepPending(player, overflow, reason);
    }

    /**
     * Gives the inventory back and returns what did not fit. Removes the record in the same tick.
     */
    private List<ItemStack> restore(Player player, LeaveReason reason) {
        ClearedInventoryStore.Record record = this.store.read(player);
        if (record == null) return new ArrayList<>();

        PlayerInventory inventory = player.getInventory();
        BaseMenuView shown = reason == LeaveReason.OPEN_FAILED ? shownView(player) : null;
        this.removeMenuItems(player, shown);

        if (reason == LeaveReason.RECOVERY) this.logRecord(player, "crash-recovery", record, Map.of());
        if (reason == LeaveReason.RECOVERY && this.isStillInPlace(inventory, record)) {
            NamespacedKey aside = this.store.moveAside(player, ClearedInventoryStore.SUSPECTED_DUPLICATE_PREFIX);
            this.logRecord(player, "suspected-duplicate", record, Map.of("kept-as", String.valueOf(aside)));
            Logger.info("The inventory emptied for " + player.getName() + " (" + player.getUniqueId() + ") on " + record.server()
                    + " is still in place, item for item: the player data was saved before the menu emptied it, by another plugin"
                    + " that keeps inventories without the player data. It is not given a second time; it is kept as " + aside
                    + " in case it was not a duplicate.", Logger.LogType.WARNING);
            this.reveal(player, record);
            return new ArrayList<>();
        }

        List<ItemStack> extra = new ArrayList<>();
        List<byte[]> quarantine = new ArrayList<>();
        if (record.stored()) {
            for (int slot : CLEARED_SLOTS) {
                ItemStack itemStack = inventory.getItem(slot);
                if (isEmpty(itemStack) || this.isMarked(itemStack)) continue;
                extra.add(itemStack.clone());
                inventory.setItem(slot, null);
            }
            for (Map.Entry<Integer, byte[]> entry : record.saved().entrySet()) {
                ItemStack itemStack = ClearedInventoryStore.decode(entry.getValue());
                if (itemStack == null) {
                    quarantine.add(entry.getValue());
                    continue;
                }
                this.putBack(inventory, entry.getKey(), itemStack, false, extra);
            }
        }
        for (int index = 0; index < record.stash().size(); index++) {
            byte[] bytes = record.stash().get(index);
            ItemStack itemStack = ClearedInventoryStore.decode(bytes);
            int slot = record.stashSlot(index);
            if (itemStack == null) quarantine.add(bytes);
            else if (slot >= 0) this.putBack(inventory, slot, itemStack, false, extra);
            else extra.add(itemStack);
        }

        List<ItemStack> overflow = new ArrayList<>(inventory.addItem(extra.toArray(new ItemStack[0])).values());
        this.store.remove(player);
        this.store.quarantine(player, quarantine);
        if (!quarantine.isEmpty() && reason != LeaveReason.QUIT && reason != LeaveReason.SHUTDOWN) {
            MessageUtils.message(player, Message.CLEAR_INVENTORY_QUARANTINED, new Placeholders().withNumber("amount", quarantine.size()));
        }

        this.reveal(player, record);
        return overflow;
    }

    /**
     * Whether every stored item, and every item set aside from a slot, is still in its slot, the same item in the same
     * amount. zMenu writes the copy in the
     * same tick it empties the inventory, so the player data the server saves holds both or neither; after a crash,
     * finding the inventory from before the menu next to the copy means another plugin brought the inventory back
     * without the player data. Comparing every slot, not one, keeps an item the player got meanwhile in one of these
     * slots from being taken for the stored one.
     */
    private boolean isStillInPlace(PlayerInventory inventory, ClearedInventoryStore.Record record) {
        Map<Integer, byte[]> expected = new LinkedHashMap<>();
        if (record.stored()) expected.putAll(record.saved());
        for (int index = 0; index < record.stash().size(); index++) {
            int slot = record.stashSlot(index);
            if (slot >= 0 && expected.putIfAbsent(slot, record.stash().get(index)) != null) return false;
        }
        if (expected.isEmpty()) return false;
        for (Map.Entry<Integer, byte[]> entry : expected.entrySet()) {
            ItemStack current = inventory.getItem(entry.getKey());
            ItemStack stored = ClearedInventoryStore.decode(entry.getValue());
            if (isEmpty(current) || this.isMarked(current) || stored == null || !current.isSimilar(stored) || current.getAmount() != stored.getAmount()) return false;
        }
        return true;
    }

    /**
     * Puts a stored item back in its slot. With {@code careful} (inventories saved by zMenu 1.1, whose player data may
     * be from before the menu), an item already in its slot is not given again.
     */
    private void putBack(PlayerInventory inventory, int slot, ItemStack itemStack, boolean careful, List<ItemStack> extra) {
        ItemStack current = inventory.getItem(slot);
        if (isEmpty(current)) {
            inventory.setItem(slot, itemStack);
        } else if (careful && current.isSimilar(itemStack) && current.getAmount() == itemStack.getAmount()) {
            Logger.info("Item already back in slot " + slot + ", not given again", Logger.LogType.INFO);
        } else {
            extra.add(itemStack);
        }
    }

    private void reveal(Player player, ClearedInventoryStore.Record record) {
        Optional<ClearInventoryMode> mode = this.plugin.getInventoryManager().getRegistries().registry(Registries.CLEAR_INVENTORY_MODE).get(record.mode());
        if (mode.isPresent()) {
            mode.get().reveal(player);
        } else if (!record.stored()) {
            player.updateInventory();
        }
    }

    /**
     * @return the zMenu view the player sees, if any
     */
    private static @Nullable BaseMenuView shownView(Player player) {
        Inventory top = player.getOpenInventory().getTopInventory();
        InventoryHolder holder = top == null ? null : top.getHolder();
        return holder instanceof BaseMenuView view && !view.isClosed() ? view : null;
    }

    /**
     * Removes the menu items from the inventory and the cursor, except the buttons of {@code shown}: the menu staying
     * on screen after another one failed to open. On a switch the menu being replaced loses its buttons here, so the
     * items given back find their own slots free.
     */
    private void removeMenuItems(Player player, @Nullable BaseMenuView shown) {
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack itemStack = inventory.getItem(slot);
            if (this.isMarked(itemStack) && (shown == null || !shown.isOwnItem(itemStack))) inventory.setItem(slot, null);
        }
        ItemStack cursor = player.getItemOnCursor();
        if (this.isMarked(cursor) && (shown == null || !shown.isOwnItem(cursor))) player.setItemOnCursor(null);
    }

    /**
     * Gives back the pending items with the overflow, and keeps what still does not fit.
     */
    private void keepPending(Player player, List<ItemStack> overflow, LeaveReason reason) {
        List<byte[]> previous = this.store.pending(player);
        if (previous.isEmpty() && overflow.isEmpty()) return;

        List<ItemStack> toGive = new ArrayList<>(overflow);
        List<byte[]> quarantine = new ArrayList<>();
        for (byte[] bytes : previous) {
            ItemStack itemStack = ClearedInventoryStore.decode(bytes);
            if (itemStack == null) quarantine.add(bytes);
            else toGive.add(itemStack);
        }
        this.store.quarantine(player, quarantine);

        int given = toGive.stream().mapToInt(ItemStack::getAmount).sum();
        List<byte[]> stillPending = new ArrayList<>();
        int left = 0;
        for (ItemStack leftover : player.getInventory().addItem(toGive.toArray(new ItemStack[0])).values()) {
            stillPending.add(ClearedInventoryStore.encode(leftover));
            left += leftover.getAmount();
        }
        this.store.setPending(player, stillPending);

        if (reason == LeaveReason.QUIT || reason == LeaveReason.SHUTDOWN) return;
        if (left > 0) {
            MessageUtils.message(player, Message.CLEAR_INVENTORY_PENDING, new Placeholders().withNumber("amount", left));
        } else if (!previous.isEmpty() && given > 0) {
            MessageUtils.message(player, Message.CLEAR_INVENTORY_PENDING_GIVEN, new Placeholders().withNumber("amount", given));
        }
    }

    @Override
    public @NotNull Optional<ClearedInventory> state(@NotNull Player player) {
        return Optional.ofNullable(this.store.read(player)).map(ClearedInventoryStore.Record::view);
    }

    @Override
    public int givePending(@NotNull Player player) {
        this.keepPending(player, List.of(), LeaveReason.CLOSED);
        return this.store.pending(player).size();
    }

    /**
     * What zMenu keeps for a player, for {@code /zm inventory inspect}.
     *
     * @param emptied     the emptied inventory, if any
     * @param pending     stacks waiting for room in the inventory
     * @param quarantined items that could not be read back
     * @param setAside    records moved aside, by key, with their number of stacks (-1 when the record cannot be read)
     */
    public record Inspection(@NotNull Optional<ClearedInventory> emptied, int pending, int quarantined, @NotNull Map<String, Integer> setAside) {
    }

    /**
     * What a restore gave.
     *
     * @param given      stacks put in the inventory
     * @param pending    stacks that did not fit, kept as pending items
     * @param unreadable items that still cannot be read, kept where they were
     */
    public record Restored(int given, int pending, int unreadable) {
    }

    public @NotNull Inspection inspect(@NotNull Player player) {
        Optional<ClearedInventory> emptied = this.state(player);
        Map<String, Integer> setAside = new LinkedHashMap<>();
        this.store.setAside(player).forEach((key, container) -> {
            try {
                ClearedInventoryStore.Record record = this.store.parse(container);
                setAside.put(key.asString(), record.saved().size() + record.stash().size());
            } catch (Exception exception) {
                setAside.put(key.asString(), -1);
            }
        });
        return new Inspection(emptied, this.store.pending(player).size(), this.store.quarantined(player).size(), setAside);
    }

    /**
     * Gives back the records moved aside (suspected duplicates, records that could not be read before). A record that
     * still cannot be read stays where it is; an item of it that cannot be decoded goes to the quarantine.
     */
    public @NotNull Restored restoreSetAside(@NotNull Player player) {
        List<ItemStack> items = new ArrayList<>();
        int unreadable = 0;
        for (Map.Entry<NamespacedKey, PersistentDataContainer> entry : this.store.setAside(player).entrySet()) {
            ClearedInventoryStore.Record record;
            try {
                record = this.store.parse(entry.getValue());
            } catch (Exception exception) {
                unreadable++;
                continue;
            }
            this.logRecord(player, "restore-set-aside", record, Map.of("key", entry.getKey().asString()));
            List<byte[]> broken = new ArrayList<>();
            List<byte[]> all = new ArrayList<>(record.saved().values());
            all.addAll(record.stash());
            for (byte[] bytes : all) {
                ItemStack itemStack = ClearedInventoryStore.decode(bytes);
                if (itemStack == null) broken.add(bytes);
                else items.add(itemStack);
            }
            this.store.removeSetAside(player, entry.getKey());
            this.store.quarantine(player, broken);
            unreadable += broken.size();
        }
        return this.give(player, items, unreadable);
    }

    /**
     * Tries again to read the quarantined items, and gives back those that can be read now.
     */
    public @NotNull Restored restoreQuarantine(@NotNull Player player) {
        List<ItemStack> items = new ArrayList<>();
        List<byte[]> broken = new ArrayList<>();
        for (byte[] bytes : this.store.quarantined(player)) {
            ItemStack itemStack = ClearedInventoryStore.decode(bytes);
            if (itemStack == null) broken.add(bytes);
            else items.add(itemStack);
        }
        this.store.setQuarantined(player, broken);
        return this.give(player, items, broken.size());
    }

    /**
     * Gives back the pending items that fit, for {@code /zm inventory claim}.
     */
    public @NotNull Restored claim(@NotNull Player player) {
        List<ItemStack> items = new ArrayList<>();
        List<byte[]> broken = new ArrayList<>();
        for (byte[] bytes : this.store.pending(player)) {
            ItemStack itemStack = ClearedInventoryStore.decode(bytes);
            if (itemStack == null) broken.add(bytes);
            else items.add(itemStack);
        }
        this.store.setPending(player, List.of());
        this.store.quarantine(player, broken);
        return this.give(player, items, broken.size());
    }

    private Restored give(Player player, List<ItemStack> items, int unreadable) {
        List<ItemStack> overflow = new ArrayList<>(player.getInventory().addItem(items.toArray(new ItemStack[0])).values());
        if (!overflow.isEmpty()) {
            List<byte[]> pending = this.store.pending(player);
            for (ItemStack itemStack : overflow) pending.add(ClearedInventoryStore.encode(itemStack));
            this.store.setPending(player, pending);
        }
        return new Restored(items.size() - overflow.size(), overflow.size(), unreadable);
    }

    @Override
    public void leaveAll(@NotNull LeaveReason reason) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            try {
                if (this.store.has(player)) this.leave(player, reason);
            } catch (Exception exception) {
                Logger.error("Unable to give the inventory of " + player.getName() + " back, it stays in their data and is given back when they join", exception);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent event) {
        this.leave(event.getPlayer(), LeaveReason.QUIT);
    }

    /**
     * Gives the inventory back before the drops are handed out, then makes the drops what they would be without a
     * menu: the inventory without menu items or items with curse of vanishing. Other plugins see the real inventory
     * and drops; whether the player keeps their inventory is only read once they had their say, in
     * {@link #onDeathDecided}.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (!this.store.has(player)) return;

        List<ItemStack> overflow = this.restore(player, LeaveReason.DEATH);

        List<ItemStack> drops = event.getDrops();
        drops.clear();
        List<ItemStack> added = new ArrayList<>();
        for (ItemStack itemStack : player.getInventory().getContents()) {
            if (this.isDrop(itemStack)) added.add(itemStack.clone());
        }
        for (ItemStack itemStack : overflow) {
            if (this.isDrop(itemStack)) added.add(itemStack);
        }
        drops.addAll(added);
        this.deathDrops.put(player.getUniqueId(), new DeathDrops(added, overflow));
    }

    /**
     * When the player keeps their inventory after all, takes back the drops {@link #onDeath} added, since the items
     * stay in the inventory, and keeps what did not fit for later.
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeathDecided(PlayerDeathEvent event) {
        Player player = event.getEntity();
        DeathDrops deathDrops = this.deathDrops.remove(player.getUniqueId());
        if (deathDrops == null || (!event.getKeepInventory() && !event.isCancelled())) return;

        Set<ItemStack> added = Collections.newSetFromMap(new IdentityHashMap<>());
        added.addAll(deathDrops.added());
        event.getDrops().removeIf(added::contains);
        this.keepPending(player, deathDrops.overflow(), LeaveReason.DEATH);
    }

    private record DeathDrops(List<ItemStack> added, List<ItemStack> overflow) {
    }

    private boolean isDrop(@Nullable ItemStack itemStack) {
        return !isEmpty(itemStack) && !this.isMarked(itemStack) && !itemStack.containsEnchantment(Enchantment.VANISHING_CURSE);
    }

    /**
     * No menu is open when a player joins: menu items still in the inventory were saved by a crash, with or without an
     * emptied inventory, and are removed before anything is given back.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        this.removeMenuItems(player, null);
        String legacy = this.legacyInventories.remove(player.getUniqueId());
        if (legacy != null) this.restoreLegacy(player, legacy);
        if (this.store.has(player)) this.leave(player, LeaveReason.RECOVERY);
        else this.givePending(player);
    }

    /**
     * Reads the inventory zMenu 1.1 saved in the database for a player before they join. It stays in the database when
     * it cannot be read, and is read again on their next join.
     */
    @EventHandler(priority = EventPriority.LOW)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) return;
        if (!(this.plugin.getStorageManager() instanceof ZStorageManager storageManager)) return;
        UUID uniqueId = event.getUniqueId();
        try {
            storageManager.loadSavedInventory(uniqueId).get(PRE_LOGIN_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .filter(encoded -> !encoded.isBlank())
                    .ifPresent(encoded -> this.legacyInventories.put(uniqueId, encoded));
        } catch (Exception exception) {
            if (exception instanceof InterruptedException) Thread.currentThread().interrupt();
            Logger.error("Unable to read the inventory saved by zMenu 1.1 for " + event.getName() + " (" + uniqueId + "), it is read again on their next join", exception);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLoginResult(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) this.legacyInventories.remove(event.getUniqueId());
    }

    /**
     * Gives back an inventory of the {@code saved_inventories} table ({@code slot:base64;...}). The player data may be
     * from before or after the menu emptied it, so an item already in its slot is not given again. The row is deleted
     * once the player data holding the items is saved.
     *
     * <p>The deletion runs later and may fail, or the server may stop before it is done: the row would be read again on
     * the next join. So a fingerprint of each entry given is written in the player data in the same tick; an entry
     * whose fingerprint is there is never given again. Entries that cannot be read are kept in the row, and given the
     * first time they can be read.</p>
     */
    private void restoreLegacy(Player player, String encoded) {
        this.recoveryLog.write(player, "legacy-row", Map.of("row", encoded), "items", List.of());
        java.util.Set<String> given = this.store.legacyGiven(player);
        int skipped = 0;

        PlayerInventory inventory = player.getInventory();
        List<ItemStack> extra = new ArrayList<>();
        List<String> unreadable = new ArrayList<>();
        for (String entry : encoded.split(";")) {
            String[] parts = entry.split(":", 2);
            if (parts.length != 2 || parts[0].isEmpty() || parts[1].isEmpty()) continue;
            ItemStack itemStack;
            int slot;
            try {
                slot = Integer.parseInt(parts[0]);
                itemStack = ItemStackUtils.deserializeItemStack(parts[1]);
            } catch (Exception exception) {
                itemStack = null;
                slot = -1;
            }
            if (isEmpty(itemStack) || slot < 0) {
                unreadable.add(entry);
                continue;
            }
            if (!given.add(fingerprint(entry))) {
                skipped++;
                continue;
            }
            this.putBack(inventory, slot, itemStack, true, extra);
        }
        this.keepPending(player, new ArrayList<>(inventory.addItem(extra.toArray(new ItemStack[0])).values()), LeaveReason.RECOVERY);
        this.store.setLegacyGiven(player, given);
        if (!this.plugin.isMockBukkitServer()) player.saveData();
        if (skipped > 0) {
            Logger.info(skipped + " items saved by zMenu 1.1 for " + player.getName() + " were already given back, they are not given again", Logger.LogType.WARNING);
        }

        if (!(this.plugin.getStorageManager() instanceof ZStorageManager storageManager)) return;
        if (unreadable.isEmpty()) {
            storageManager.removeInventory(player.getUniqueId());
        } else {
            String remaining = String.join(";", unreadable);
            if (!remaining.equals(encoded)) storageManager.saveLegacyInventory(player.getUniqueId(), remaining);
            Logger.info(unreadable.size() + " items saved by zMenu 1.1 for " + player.getName() + " could not be read; they stay in saved_inventories", Logger.LogType.ERROR);
        }
    }

    private static String fingerprint(String encoded) {
        try {
            return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(encoded.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
