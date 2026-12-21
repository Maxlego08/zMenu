package fr.maxlego08.menu.platform.v26_1.loader;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItemStackContext;
import fr.maxlego08.menu.api.item.component.ItemComponentLoader;
import fr.maxlego08.menu.platform.v26_1.component.DyeComponent;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.DyeColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;

@AutoComponentLoader
@SinceVersion("26.1")
public class DyeItemComponentLoader extends ItemComponentLoader {

    public DyeItemComponentLoader() {
        super("dye");
    }

    @Override
    public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
        path = this.normalizePath(path);
        ResolvableEnum<DyeColor> dyeColorResolvableEnum = ResolvableEnum.autoOrNull(DyeColor.class, configuration.getString(path));
        return dyeColorResolvableEnum == null ? null : new DyeComponent(dyeColorResolvableEnum);
    }

    @Override
    public @Nullable ItemComponent fromItemStack(@NotNull ItemStack itemStack) {
        DyeColor dyeColor = itemStack.getData(DataComponentTypes.DYE);
        return dyeColor == null ? null : new DyeComponent(ResolvableEnum.of(DyeColor.class, dyeColor));
    }
}
