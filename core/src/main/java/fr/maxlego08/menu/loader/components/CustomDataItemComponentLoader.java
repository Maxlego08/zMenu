package fr.maxlego08.menu.loader.components;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItemStackContext;
import fr.maxlego08.menu.api.item.component.ItemComponentLoader;
import fr.maxlego08.menu.api.item.component.builtin.CustomDataComponent;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvablePersistentDataEntry;
import io.papermc.paper.persistence.PersistentDataContainerView;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

@AutoComponentLoader
public class CustomDataItemComponentLoader extends ItemComponentLoader {

    public CustomDataItemComponentLoader() {
        super("custom-data");
    }

    @Override
    public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
        if (componentSection == null) return null;

        List<ResolvablePersistentDataEntry> pdcEntries = new ArrayList<>();

        for (String key : componentSection.getKeys(false)) {
            Object value = componentSection.get(key);
            if (value == null) continue;

            ResolvablePersistentDataEntry entry = ResolvablePersistentDataEntry.fromKeyValue(key, value);
            if (entry != null) {
                pdcEntries.add(entry);
            }
        }

        if (pdcEntries.isEmpty()) return null;
        return new CustomDataComponent(pdcEntries);
    }

    @Override
    public @Nullable ItemComponent fromItemStack(@NotNull ItemStack itemStack) {
        PersistentDataContainerView container = itemStack.getPersistentDataContainer();
        if (container.isEmpty()) return null;

        List<ResolvablePersistentDataEntry> entries = new ArrayList<>();
        for (NamespacedKey key : container.getKeys()) {
            ResolvablePersistentDataEntry entry = ResolvablePersistentDataEntry.fromContainer(container, key);
            if (entry == null) return null;
            entries.add(entry);
        }
        return new CustomDataComponent(entries);
    }
}
