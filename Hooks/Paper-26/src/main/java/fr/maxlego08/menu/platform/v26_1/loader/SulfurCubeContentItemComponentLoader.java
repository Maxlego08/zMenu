package fr.maxlego08.menu.platform.v26_1.loader;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.item.MenuItemStackContext;
import fr.maxlego08.menu.loader.components.AbstractMenuItemStackListComponentLoaderBase;
import fr.maxlego08.menu.platform.v26_1.component.SulfurCubeContentComponent;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.Map;

@AutoComponentLoader
@SinceVersion("26.2")
public class SulfurCubeContentItemComponentLoader extends AbstractMenuItemStackListComponentLoaderBase {

    public SulfurCubeContentItemComponentLoader(MenuPlugin plugin) {
        super("sulfur-cube-content", plugin);
    }

    @Override
    public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
        if (componentSection == null) return null;
        Map<String, Object> values = componentSection.getValues(true);
        MenuItem menuItemStack = this.loadItemStack(values, file);
        return menuItemStack == null ? null : new SulfurCubeContentComponent(menuItemStack);
    }

    @Override
    public @Nullable ItemComponent fromItemStack(@NotNull ItemStack itemStack) {
        ItemStack absorbedItem = SulfurCubeContentComponent.getAbsorbedItem(itemStack);
        if (absorbedItem == null || absorbedItem.isEmpty()) return null;

        MenuItem menuItemStack = this.convertItemStack(absorbedItem);
        return menuItemStack == null ? null : new SulfurCubeContentComponent(menuItemStack);
    }
}
