package fr.maxlego08.menu.click;

import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.menu.option.OpenWithItem;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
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
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * The menus that open with an item. A tagged item belongs to its menu; the others are compared with the item of each menu,
 * sorted by key so the same menu always wins when two of them have the same item. Made again when the loaded menus
 * changed.
 */
public final class OpenItemIndex implements ClickItemSource {

    private final MenuService menuService;
    private final Supplier<Collection<Menu>> menus;
    private final LongSupplier revision;
    private final Set<String> reported = ConcurrentHashMap.newKeySet();
    private volatile Snapshot snapshot = new Snapshot(Long.MIN_VALUE, List.of(), Map.of(), false);

    /**
     * @param menuService opens the menus
     * @param menus       the loaded menus
     * @param revision    changes with every menu loaded or removed
     */
    public OpenItemIndex(@NotNull MenuService menuService, @NotNull Supplier<Collection<Menu>> menus, @NotNull LongSupplier revision) {
        this.menuService = menuService;
        this.menus = menus;
        this.revision = revision;
    }

    private record Snapshot(long revision, List<OpenItem> items, Map<String, OpenItem> byKey, boolean liveText) {
    }

    @Override
    public @Nullable ClickItem find(@NotNull ItemClick click) {
        ItemStack item = click.item();
        if (OpenItemTag.read(item) != null) {
            OpenItem owner = this.owner(item);
            if (owner != null && owner.accepts(click)) return owner;
            item = OpenItemTag.untagged(item);
        }
        for (OpenItem openItem : this.snapshot().items()) {
            if (openItem.accepts(click) && openItem.looksLike(click.player(), item)) return openItem;
        }
        return null;
    }

    /**
     * @return the menu a tagged item belongs to, or null when it has no tag, or that of a menu without an item any more
     */
    @Nullable OpenItem owner(@NotNull ItemStack itemStack) {
        String menu = OpenItemTag.read(itemStack);
        return menu == null ? null : this.snapshot().byKey().get(menu);
    }

    /**
     * Builds the item of a menu to give to a player. It keeps opening the menu when its text or its file changes. With
     * placeholders, it takes the stored text of the one the player already has, so both go in one stack.
     *
     * @return the item, or null when the menu does not open with one, or its item cannot be built
     */
    public @Nullable ItemStack create(@NotNull Player player, @NotNull Menu menu) {
        OpenItem openItem = this.snapshot().byKey().get(menu.key().asString());
        ItemStack created = openItem == null ? null : openItem.create(player);
        if (created == null || !openItem.hasLiveText()) return created;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && !item.isEmpty() && this.owner(item) == openItem) return LiveItemText.withTextOf(created, item);
        }
        return created;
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
            if (owner == null || owner.openWithItem().isUsable() || holdsItems(item)) continue;
            ItemStack current = owner.create(player);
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
        this.snapshot = new Snapshot(Long.MIN_VALUE, List.of(), Map.of(), false);
        this.snapshot();
    }

    private Snapshot snapshot() {
        long current = this.revision.getAsLong();
        Snapshot last = this.snapshot;
        if (last.revision() == current) return last;

        List<OpenItem> items = new ArrayList<>();
        for (Menu menu : this.menus.get()) {
            if (!(menu instanceof ContainerMenu containerMenu)) continue;
            OpenWithItem openWithItem = containerMenu.getOpenWithItem();
            if (openWithItem != null) items.add(new OpenItem(this, this.menuService, containerMenu, openWithItem));
        }
        items.sort(Comparator.comparing(openItem -> openItem.menu().key().asString()));
        this.reportSharedItems(items);
        Map<String, OpenItem> byKey = new HashMap<>();
        for (OpenItem openItem : items) byKey.put(openItem.menu().key().asString(), openItem);
        Snapshot made = new Snapshot(current, List.copyOf(items), Map.copyOf(byKey), items.stream().anyMatch(OpenItem::hasLiveText));
        this.snapshot = made;
        return made;
    }

    private void reportSharedItems(List<OpenItem> items) {
        for (int index = 1; index < items.size(); index++) {
            OpenItem hidden = items.get(index);
            for (OpenItem winner : items.subList(0, index)) {
                if (!sharesItem(winner.openWithItem(), hidden.openWithItem())) continue;
                String first = winner.menu().key().asString();
                String second = hidden.menu().key().asString();
                if (this.reported.add(first + " " + second)) {
                    Logger.info("The menus " + first + " and " + second + " have the same open-with-item: a click opens " + first, Logger.LogType.WARNING);
                }
                break;
            }
        }
    }

    private static boolean sharesItem(OpenWithItem first, OpenWithItem second) {
        String type = first.getItemStackSimilar().getName();
        if (type.equals(TagSimilar.NAME) || type.equals(RuleSimilar.NAME)) return false;
        if (!type.equals(second.getItemStackSimilar().getName()) || Collections.disjoint(first.getActions(), second.getActions())) return false;
        if (type.equals("material")) return String.valueOf(first.getItemStack().getMaterial()).equalsIgnoreCase(second.getItemStack().getMaterial());
        return first.getItemStack().serializeToMap().equals(second.getItemStack().serializeToMap());
    }
}
