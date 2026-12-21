package fr.maxlego08.menu.loader.components;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.item.MenuItemStackContext;
import fr.maxlego08.menu.api.item.component.builtin.ContainerComponent;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableContainerSlot;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemContainerContents;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@AutoComponentLoader
public class ContainerItemComponentLoader extends AbstractMenuItemStackListComponentLoaderBase {

    public ContainerItemComponentLoader(MenuPlugin plugin) {
        super("container", plugin);
    }

    @Override
    public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
        path = this.normalizePath(path);

        List<Map<?, ?>> mapList = configuration.getMapList(path);
        List<ResolvableContainerSlot> contents = new ArrayList<>();
        int index = 0;
        for (var rawMap : mapList){
            @SuppressWarnings("unchecked")
            Map<String, Object> itemMap = (Map<String, Object>) rawMap;
            MenuItem menuItemStack = this.loadItemStack(itemMap, file);
            if (menuItemStack != null) {
                ResolvableInt slotResolvable;
                if (itemMap.containsKey("slot")) {
                    slotResolvable = ResolvableInt.of(itemMap, "slot", 0);
                } else {
                    slotResolvable = ResolvableInt.of(index++);
                }
                contents.add(new ResolvableContainerSlot(menuItemStack, slotResolvable));
            }

        }
        if (contents.isEmpty()) return null;
        return new ContainerComponent(contents);
    }

    @Override
    public @Nullable ItemComponent fromItemStack(@NotNull ItemStack itemStack) {
        ItemContainerContents containerContents = itemStack.getData(DataComponentTypes.CONTAINER);
        if (containerContents == null) return null;

        List<ResolvableContainerSlot> contents = new ArrayList<>();
        List<ItemStack> items = containerContents.contents();
        for (int slot = 0; slot < items.size(); slot++) {
            ItemStack item = items.get(slot);
            if (item.isEmpty()) continue;

            MenuItem menuItemStack = this.convertItemStack(item);
            if (menuItemStack == null) return null;
            contents.add(new ResolvableContainerSlot(menuItemStack, ResolvableInt.of(slot)));
        }
        return contents.isEmpty() ? null : new ContainerComponent(contents);
    }
}
