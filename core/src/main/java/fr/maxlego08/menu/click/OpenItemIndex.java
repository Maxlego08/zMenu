package fr.maxlego08.menu.click;

import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.menu.option.OpenWithItem;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * The menus that open with an item, sorted by key so the same menu always wins when two of them have the same item. The
 * list is made again when the loaded menus changed.
 */
public final class OpenItemIndex implements ClickItemSource {

    private final MenuService menuService;
    private final Supplier<Collection<Menu>> menus;
    private final LongSupplier revision;
    private final Set<String> reported = ConcurrentHashMap.newKeySet();
    private volatile Snapshot snapshot = new Snapshot(Long.MIN_VALUE, List.of());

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

    private record Snapshot(long revision, List<OpenItem> items) {
    }

    @Override
    public @Nullable ClickItem find(@NotNull ItemClick click) {
        for (OpenItem openItem : this.items()) {
            if (openItem.matches(click)) return openItem;
        }
        return null;
    }

    /**
     * Makes the list now, after every menu was loaded, and warns about the menus sharing an item.
     */
    public void reload() {
        this.reported.clear();
        this.snapshot = new Snapshot(Long.MIN_VALUE, List.of());
        this.items();
    }

    private List<OpenItem> items() {
        long current = this.revision.getAsLong();
        Snapshot last = this.snapshot;
        if (last.revision() == current) return last.items();

        List<OpenItem> items = new ArrayList<>();
        for (Menu menu : this.menus.get()) {
            if (!(menu instanceof ContainerMenu containerMenu)) continue;
            OpenWithItem openWithItem = containerMenu.getOpenWithItem();
            if (openWithItem != null) items.add(new OpenItem(this.menuService, containerMenu, openWithItem));
        }
        items.sort(Comparator.comparing(openItem -> openItem.menu().key().asString()));
        this.reportSharedItems(items);
        this.snapshot = new Snapshot(current, List.copyOf(items));
        return items;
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
        if (!type.equals(second.getItemStackSimilar().getName()) || Collections.disjoint(first.getActions(), second.getActions())) return false;
        if (type.equals("material")) return String.valueOf(first.getItemStack().getMaterial()).equalsIgnoreCase(second.getItemStack().getMaterial());
        return first.getItemStack().serializeToMap().equals(second.getItemStack().serializeToMap());
    }
}
