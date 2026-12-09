package fr.maxlego08.menu.loader.components;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItemStackContext;
import fr.maxlego08.menu.api.item.component.ItemComponentLoader;
import fr.maxlego08.menu.api.item.component.builtin.BaseColorComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.SimpleResolvable;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.DyeColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.Locale;

@AutoComponentLoader
public class BaseColorItemComponentLoader extends ItemComponentLoader {

    public BaseColorItemComponentLoader(){
        super("base-color");
    }

    @Override
    public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
        path = this.normalizePath(path);
        String string = configuration.getString(path);
        if (string == null) return null;
        Resolvable<DyeColor> dyeColorResolvable;
        try {
            DyeColor baseColor = DyeColor.valueOf(string.toUpperCase(Locale.ROOT));
            dyeColorResolvable = SimpleResolvable.of(baseColor, DyeColor::valueOf);
        } catch (IllegalArgumentException e) {
            dyeColorResolvable = SimpleResolvable.ofExpression(string, s -> {
                String normalized = s.trim()
                        .replace(" ", "_")
                        .replace("-", "_")
                        .toUpperCase(Locale.ROOT);
                return Enum.valueOf(DyeColor.class, normalized);
            });
        }

        return new BaseColorComponent(dyeColorResolvable);
    }

    @Override
    public @Nullable ItemComponent fromItemStack(@NotNull ItemStack itemStack) {
        DyeColor baseColor = itemStack.getData(DataComponentTypes.BASE_COLOR);
        return baseColor == null ? null : new BaseColorComponent(SimpleResolvable.of(baseColor, DyeColor::valueOf));
    }
}
