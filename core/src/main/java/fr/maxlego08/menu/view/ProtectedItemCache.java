package fr.maxlego08.menu.view;

import fr.maxlego08.menu.api.MenuPlugin;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Protects built items, skipping the ones already protected.
 *
 * <p>Protecting copies an item's meta and writes it back. A cached build hands back the very
 * same instance each time, whether it lands on nine slots at once or on every turn of an idle
 * cycle, and protecting it again changes nothing. Items rebuilt each time are new instances,
 * and are always protected.</p>
 */
final class ProtectedItemCache {

    private final MenuPlugin plugin;

ProtectedItemCache(MenuPlugin plugin) {
    this.plugin = plugin;
}



    private final Map<Object, ItemStack[]> lastBuiltAndProtectedBySource = new ConcurrentHashMap<>();

    ItemStack protect(Object source, ItemStack built) {
        ItemStack[] lastBuiltAndProtected = this.lastBuiltAndProtectedBySource.get(source);
        if (lastBuiltAndProtected != null && lastBuiltAndProtected[0] == built) return lastBuiltAndProtected[1];

        ItemStack protectedItem = this.plugin.getDupeManager().protectItem(built);
        this.lastBuiltAndProtectedBySource.put(source, new ItemStack[]{built, protectedItem});
        return protectedItem;
    }
}
