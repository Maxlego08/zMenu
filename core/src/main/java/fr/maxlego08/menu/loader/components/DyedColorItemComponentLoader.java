package fr.maxlego08.menu.loader.components;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItemStackContext;
import fr.maxlego08.menu.api.item.component.builtin.DyeColorComponent;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableColor;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.DyedItemColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;

@AutoComponentLoader
public class DyedColorItemComponentLoader extends AbstractColorItemComponentLoader {

    public DyedColorItemComponentLoader(){
        super("dyed-color");
    }

    @Override
    public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
        path = this.normalizePath(path);

        Object obj = configuration.get(path);
        if (obj == null) return null;

        ResolvableColor color = this.parseColor(obj);
        if (color == null) return null;

        return new DyeColorComponent(color);
    }

    @Override
    public @Nullable ItemComponent fromItemStack(@NotNull ItemStack itemStack) {
        DyedItemColor dyedColor = itemStack.getData(DataComponentTypes.DYED_COLOR);
        return dyedColor == null ? null : new DyeColorComponent(ResolvableColor.of(dyedColor.color()));
    }
}
