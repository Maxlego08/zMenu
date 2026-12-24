package fr.maxlego08.menu.click;

import fr.maxlego08.menu.ZItemManager;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.item.click.ClickItem;
import fr.maxlego08.menu.api.item.click.ClickItemService;
import fr.maxlego08.menu.api.item.custom.CustomItemService;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.open.OpenResult;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.common.utils.ZUtils;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.BundleMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * The menus that open with an item. A tagged item belongs to its menu; the others are compared with the item of each menu,
 * sorted by priority, the inventories first, then by name, so the same menu always wins when two of them have the same
 * item. Made again when the loaded menus changed.
 */
public final class OpenItemIndex implements ItemUseSource, ClickItemService {

    /**
     * The most items given at once: as many as an inventory holds.
     */
    public static final int MAXIMUM_AMOUNT = 36 * 64;

    private final MenuService menuService;
    private final OpenItemMenus menus;
    private final PendingUses pendingUses;
    private final Supplier<CustomItemService> customItems;
    private final LongSupplier revision;
    private final Set<String> reported = ConcurrentHashMap.newKeySet();
    private volatile Snapshot snapshot = new Snapshot(Long.MIN_VALUE, List.of(), Map.of(), Map.of(), false);

    /**
     * @param menuService makes what the actions read
     * @param menus       the loaded menus, and how to open them
     * @param pendingUses the menus being opened with an item
     * @param customItems the custom items, which a menu may open with
     * @param revision    changes with every menu loaded or removed
     */
    public OpenItemIndex(@NotNull MenuService menuService, @NotNull OpenItemMenus menus, @NotNull PendingUses pendingUses,
                         @NotNull Supplier<CustomItemService> customItems, @NotNull LongSupplier revision) {
        this.menuService = menuService;
        this.menus = menus;
        this.pendingUses = pendingUses;
        this.customItems = customItems;
        this.revision = revision;
    }

    private record Snapshot(long revision, List<OpenItem> items, Map<String, OpenItem> byId, Map<String, OpenItem> byItemId, boolean liveText) {
    }

    @Override
    public @Nullable ItemUse find(@NotNull ItemClick click) {
        ItemStack item = click.item();
        OpenItem owner = this.owner(item);
        if (owner != null && owner.accepts(click)) return owner;
        if (OpenItemTag.read(item) != null) item = OpenItemTag.untagged(item);
        for (OpenItem openItem : this.snapshot().items()) {
            if (openItem.accepts(click) && openItem.looksLike(click.player(), item)) return openItem;
        }
        return null;
    }

    /**
     * @return the menu an item was made for, by its tag or the id of its custom item; null when it has none, or that of a
     * menu without an item any more
     */
    @Nullable OpenItem owner(@NotNull ItemStack itemStack) {
        String menu = OpenItemTag.read(itemStack);
        Snapshot snapshot = this.snapshot();
        if (menu != null) return snapshot.byId().get(menu);
        return snapshot.byItemId().isEmpty() ? null : this.customItems.get().getItemId(itemStack).map(snapshot.byItemId()::get).orElse(null);
    }

    /**
     * Builds the item of a menu to give to a player. It keeps opening the menu when its text or its file changes. With
     * placeholders, it takes the stored text of the one the player already has, so both go in one stack.
     *
     * @return the item, or null when the menu does not open with one, or its item cannot be built
     */
    @Override
    public @Nullable ItemStack create(@NotNull Player player, @NotNull Menu menu) {
        OpenItem openItem = this.snapshot().byId().get(OpenItemMenus.id(menu));
        ItemStack created = openItem == null ? null : openItem.create(player);
        if (created == null || !openItem.hasLiveText()) return created;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && !item.isEmpty() && this.owner(item) == openItem && !ItemUses.isUsed(item)) return LiveItemText.withTextOf(created, item);
        }
        return created;
    }

    @Override
    public boolean give(@NotNull Player player, @NotNull Menu menu, int amount, int uses) {
        if (amount < 0 || uses < 0) throw new IllegalArgumentException("amount " + amount + " and uses " + uses + " cannot be negative");
        ItemStack itemStack = this.create(player, menu);
        if (itemStack == null) return false;
        if (uses > 0) itemStack = this.withUses(player, itemStack, uses);
        String itemId = menu.openItem() == null ? null : menu.openItem().itemId();
        int stack = amount == 0 ? itemStack.getAmount() : Math.max(1, itemStack.getMaxStackSize());
        for (int left = amount == 0 ? stack : amount; left > 0; left -= stack) {
            ItemStack given = itemStack.asQuantity(Math.min(left, stack));
            if (itemId != null && this.customItems.get() instanceof ZItemManager items) items.giveItem(player, itemId, given);
            else ZUtils.give(player, given);
        }
        return true;
    }

    /**
     * @return the menus an item can open, to find one by its name
     */
    public @NotNull OpenItemMenus menus() {
        return this.menus;
    }

    @Override
    public @NotNull Optional<Menu> find(@NotNull ItemStack itemStack) {
        return Optional.ofNullable(this.owner(itemStack)).map(OpenItem::menu);
    }

    /**
     * Gives a custom item just built the cooldown group of the menu it opens, when the menu shows its cooldown.
     *
     * @param itemStack the item, changed
     * @param itemId    the id of the custom item
     */
    public void prepare(@NotNull ItemStack itemStack, @NotNull String itemId) {
        OpenItem openItem = this.snapshot().byItemId().get(itemId);
        if (openItem != null && openItem.showsCooldown()) CooldownGroup.set(itemStack, openItem.id());
    }

    /**
     * @param itemId the id of a custom item
     * @return the uses of a new one, by the menu it opens, or 0 when it has no limit
     */
    public int maxUses(@NotNull String itemId) {
        OpenItem openItem = this.snapshot().byItemId().get(itemId);
        return openItem == null ? 0 : openItem.maxUses();
    }

    @NotNull ItemStack customItemWithUses(Player player, ItemStack itemStack, String itemId, int left) {
        return this.customItems.get() instanceof ZItemManager items ? items.withUses(player, itemStack, itemId, left) : itemStack.clone();
    }

    @Override
    public @NotNull OptionalInt usesLeft(@NotNull ItemStack itemStack) {
        OpenItem owner = this.owner(itemStack);
        return owner == null || owner.maxUses() == 0 ? OptionalInt.empty() : OptionalInt.of(ItemUses.left(itemStack, owner.maxUses()));
    }

    @Override
    public @NotNull ItemStack withUses(@NotNull Player player, @NotNull ItemStack itemStack, int uses) {
        OpenItem owner = this.owner(itemStack);
        if (owner == null || owner.maxUses() == 0) return itemStack.clone();
        return owner.withUses(player, itemStack, Math.clamp(uses, 1, owner.maxUses()));
    }

    @NotNull PendingUses pendingUses() {
        return this.pendingUses;
    }

    @NotNull OpenResult open(MenuOpenRequest request, PendingUse pendingUse) {
        return this.menus.open(request, pendingUse);
    }

    @NotNull CustomItemService customItems() {
        return this.customItems.get();
    }

    /**
     * Gives the tagged items of a player the look their menus give them now, for this player. An item that may have
     * changed in use is left alone: a {@code usable} one, or one that holds other items. A text with placeholders is not
     * stored again, see {@link LiveItemText}.
     */
    public void update(@NotNull Player player) {
        PlayerInventory inventory = player.getInventory();
        ItemStack[] contents = inventory.getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item == null || item.isEmpty()) continue;
            OpenItem owner = this.owner(item);
            if (owner == null || owner.itemId() != null || owner.clickItem().usable() || holdsItems(item)) continue;
            ItemStack current = owner.createLike(player, item);
            if (current == null) continue;
            if (owner.hasPlaceholders()) current = LiveItemText.withTextOf(current, item);
            if (current.isSimilar(item)) continue;
            current.setAmount(item.getAmount());
            inventory.setItem(slot, current);
        }
    }

    /**
     * Tags the item of a click that opened nothing, when it is the item of a menu that converts: the first click counts,
     * whatever its kind.
     *
     * @return the menu the item belongs to, already or from now on, or null
     */
    @Nullable OpenItem claim(@NotNull ItemClick click) {
        OpenItem owner = this.owner(click.item());
        if (owner != null) return owner;
        ItemStack item = OpenItemTag.read(click.item()) == null ? click.item() : OpenItemTag.untagged(click.item());
        for (OpenItem openItem : this.snapshot().items()) {
            if (!openItem.converts() || !openItem.looksLike(click.player(), item)) continue;
            openItem.convert(click);
            return openItem;
        }
        return null;
    }

    /**
     * @return whether the item of a loaded menu has placeholders in its name or its lore
     */
    boolean hasLiveText() {
        return this.snapshot().liveText();
    }

    private static boolean holdsItems(ItemStack item) {
        return switch (item.getItemMeta()) {
            case BundleMeta bundle -> bundle.hasItems();
            case BlockStateMeta block when block.hasBlockState() -> block.getBlockState() instanceof Container container && !container.getSnapshotInventory().isEmpty();
            case null, default -> false;
        };
    }

    /**
     * Makes the list now, after every menu was loaded, and warns about the menus sharing an item.
     */
    public void reload() {
        this.reported.clear();
        this.snapshot = new Snapshot(Long.MIN_VALUE, List.of(), Map.of(), Map.of(), false);
        this.snapshot();
    }

    private Snapshot snapshot() {
        long current = this.revision.getAsLong();
        Snapshot last = this.snapshot;
        if (last.revision() == current) return last;

        List<OpenItem> items = new ArrayList<>();
        for (Menu menu : this.menus.all()) {
            ClickItem clickItem = menu.openItem();
            if (clickItem != null) items.add(new OpenItem(this, this.menuService, menu, clickItem));
        }
        items.sort(Comparator.<OpenItem>comparingInt(openItem -> openItem.clickItem().priority()).reversed()
                .thenComparing(openItem -> !(openItem.menu() instanceof ContainerMenu)).thenComparing(OpenItem::id));
        this.reportSharedItems(items);
        this.reportUntaggedLimitedItems(items);
        Map<String, OpenItem> byId = new HashMap<>();
        Map<String, OpenItem> byItemId = new HashMap<>();
        for (OpenItem openItem : items) {
            byId.put(openItem.id(), openItem);
            if (openItem.itemId() != null) byItemId.putIfAbsent(openItem.itemId(), openItem);
        }
        Snapshot made = new Snapshot(current, List.copyOf(items), Map.copyOf(byId), Map.copyOf(byItemId), items.stream().anyMatch(OpenItem::hasLiveText));
        this.snapshot = made;
        return made;
    }

    /**
     * Warns about the menus whose {@code item-id} is not a custom item. Done once the custom items are loaded, which is
     * after the menus.
     */
    public void reportCustomItems() {
        for (OpenItem openItem : this.snapshot().items()) {
            String itemId = openItem.itemId();
            if (itemId == null || this.customItems.get().isCustomItem(itemId)) continue;
            Logger.info("No item opens the menu " + openItem.id() + ": the item-id " + itemId
                    + " of its open-with-item is not a custom item of the items folder, or the custom items are disabled in config.yml", Logger.LogType.WARNING);
        }
    }

    private void reportUntaggedLimitedItems(List<OpenItem> items) {
        for (OpenItem openItem : items) {
            String key = openItem.id();
            if (openItem.itemId() != null || openItem.acceptsUntagged() || openItem.clickItem().comparison() instanceof TagSimilar || !this.reported.add("uses " + key)) continue;
            Logger.info("The open-with-item of the menu " + key + " has a limited number of uses, so only the items given by zMenu open it. To accept the other ones too,"
                    + " it needs the type full, convert, and a name, a lore or a model", Logger.LogType.WARNING);
        }
    }

    private void reportSharedItems(List<OpenItem> items) {
        for (int index = 1; index < items.size(); index++) {
            OpenItem hidden = items.get(index);
            for (OpenItem winner : items.subList(0, index)) {
                if (!sharesItem(winner.clickItem(), hidden.clickItem())) continue;
                String first = winner.id();
                String second = hidden.id();
                if (this.reported.add(first + " " + second)) {
                    Logger.info("The menus " + first + " and " + second + " have the same open-with-item: a click opens " + first + ". Set a higher priority on the one that must open", Logger.LogType.WARNING);
                }
                break;
            }
        }
    }

    private static boolean sharesItem(ClickItem first, ClickItem second) {
        if (first.priority() != second.priority() || !first.filter().overlaps(second.filter())) return false;
        if (first.item() == null || second.item() == null) return first.itemId() != null && first.itemId().equals(second.itemId());
        String type = first.comparison().getName();
        if (type.equals(TagSimilar.NAME) || type.equals(RuleSimilar.NAME)) return false;
        if (!type.equals(second.comparison().getName())) return false;
        if (type.equals("material")) return String.valueOf(first.item().getMaterial()).equalsIgnoreCase(second.item().getMaterial());
        return first.item().serializeToMap().equals(second.item().serializeToMap());
    }
}
