package fr.maxlego08.menu.view;

import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Marks built items as shown by a view, skipping the ones already marked.
 *
 * <p>Marking copies an item's meta and writes it back. A cached build hands back the very
 * same instance each time, whether it lands on nine slots at once or on every turn of an idle
 * cycle, and marking it again changes nothing. Items rebuilt each time are new instances,
 * and are always marked. The build is copied first: a cached build can be shared with other
 * views, which mark their items with their own token.</p>
 */
final class ProtectedItemCache {

    private final BaseMenuView view;
    private final Map<Object, ItemStack[]> lastBuiltAndProtectedBySource = new ConcurrentHashMap<>();

    ProtectedItemCache(BaseMenuView view) {
        this.view = view;
    }

    ItemStack protect(Object source, ItemStack built) {
        ItemStack[] lastBuiltAndProtected = this.lastBuiltAndProtectedBySource.get(source);
        if (lastBuiltAndProtected != null && lastBuiltAndProtected[0] == built) return lastBuiltAndProtected[1];

        ItemStack protectedItem = this.view.markItem(built.clone());
        this.lastBuiltAndProtectedBySource.put(source, new ItemStack[]{built, protectedItem});
        return protectedItem;
    }
}
