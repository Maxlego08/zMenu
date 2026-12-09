package fr.maxlego08.menu.dupe;

import fr.maxlego08.menu.api.item.dupe.DupeManager;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.NonNull;

import java.util.OptionalInt;

public class PDCDupeManager implements DupeManager {

    private final NamespacedKey namespacedKey;

    public PDCDupeManager(Plugin plugin) {
        this.namespacedKey = new NamespacedKey(plugin, DupeManager.KEY);
    }

    @Override
    public @NonNull ItemStack protectItem(@NonNull ItemStack itemStack) {
        return this.protectItem(itemStack, NO_OWNER);
    }

    @Override
    public @NonNull ItemStack protectItem(@NonNull ItemStack itemStack, int owner) {

        try {

            if (itemStack.getType().isAir()) {
                return itemStack;
            }

            ItemMeta itemMeta = itemStack.getItemMeta();
            if (itemMeta == null) {
                itemMeta = Bukkit.getItemFactory().getItemMeta(itemStack.getType());
            }
            if (itemMeta == null) return itemStack;
            itemMeta.getPersistentDataContainer().set(this.namespacedKey, PersistentDataType.INTEGER, owner);
            itemStack.setItemMeta(itemMeta);
            return itemStack;
        } catch (Exception exception) {
            Logger.info("Error with the item " + itemStack, Logger.LogType.ERROR);
            Logger.info("Error: " + exception.getMessage(), Logger.LogType.ERROR);
            return itemStack;
        }
    }

    @Override
    public boolean isDupeItem(@NonNull ItemStack itemStack) {
        return this.readMarker(itemStack) != null;
    }

    @Override
    public @NonNull OptionalInt getOwner(@NonNull ItemStack itemStack) {
        Integer marker = this.readMarker(itemStack);
        return marker == null || marker == NO_OWNER ? OptionalInt.empty() : OptionalInt.of(marker);
    }

    private Integer readMarker(ItemStack itemStack) {
        if (itemStack.getType().isAir() || !itemStack.hasItemMeta()) {
            return null;
        }

        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta == null) return null;

        return itemMeta.getPersistentDataContainer().get(this.namespacedKey, PersistentDataType.INTEGER);
    }
}
