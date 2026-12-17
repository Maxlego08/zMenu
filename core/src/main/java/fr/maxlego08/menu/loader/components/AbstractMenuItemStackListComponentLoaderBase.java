package fr.maxlego08.menu.loader.components;

import fr.maxlego08.menu.loader.context.ZLoadContext;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.item.MenuItemStackConversion;
import fr.maxlego08.menu.api.item.component.ItemComponentLoader;
import fr.maxlego08.menu.common.utils.itemstack.MenuItemStackFromItemStack;
import fr.maxlego08.menu.loader.MenuItemStackLoader;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public abstract class AbstractMenuItemStackListComponentLoaderBase extends ItemComponentLoader {
    private final MenuPlugin plugin;

    public AbstractMenuItemStackListComponentLoaderBase(@NotNull String componentName, MenuPlugin plugin) {
        super(componentName);
        this.plugin = plugin;
    }

    @NotNull
    protected List<@NotNull MenuItem> loadItemStackList(@NotNull List<Map<?,?>> rawList, @NotNull File file) {
        List<MenuItem> itemStacks = new ArrayList<>();
        MenuItemStackLoader menuItemStackLoader = new MenuItemStackLoader(this.plugin.getInventoryManager());
        for (var rawMap : rawList) {
            @SuppressWarnings("unchecked")
            Map<String, Object> itemMap = (Map<String, Object>) rawMap;
            YamlConfiguration yamlConfiguration = new YamlConfiguration();
            yamlConfiguration.createSection("item", itemMap);
            MenuItem menuItemStack = menuItemStackLoader.load(ZLoadContext.of(this.plugin, this.plugin, file, yamlConfiguration).at("item."));
            if (menuItemStack != null) {
                itemStacks.add(menuItemStack);
            }
        }
        return itemStacks;
    }

    @Nullable
    protected MenuItem loadItemStack(@NotNull Map<String, Object> itemMap, @NotNull File file) {
        MenuItemStackLoader menuItemStackLoader = new MenuItemStackLoader(this.plugin.getInventoryManager());
        YamlConfiguration yamlConfiguration = new YamlConfiguration();
        yamlConfiguration.createSection("item", itemMap);
        return menuItemStackLoader.load(ZLoadContext.of(this.plugin, this.plugin, file, yamlConfiguration).at("item."));
    }

    /**
     * @return The menu item of a nested item, or null when it cannot be written without {@code base64:}.
     */
    @Nullable
    protected MenuItem convertItemStack(@NotNull ItemStack itemStack) {
        MenuItemStackConversion conversion = MenuItemStackFromItemStack.convert(this.plugin.getInventoryManager(), itemStack);
        return conversion.isReadable() ? conversion.menuItemStack() : null;
    }

    /**
     * @return The menu items of nested items, or null when one of them cannot be written without {@code base64:}.
     */
    @Nullable
    protected List<@NotNull MenuItem> convertItemStackList(@NotNull List<ItemStack> itemStacks) {
        List<MenuItem> menuItemStacks = new ArrayList<>(itemStacks.size());
        for (ItemStack itemStack : itemStacks) {
            MenuItem menuItemStack = this.convertItemStack(itemStack);
            if (menuItemStack == null) return null;
            menuItemStacks.add(menuItemStack);
        }
        return menuItemStacks;
    }

}
