package fr.maxlego08.menu.loader.components;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItemStackContext;
import fr.maxlego08.menu.api.item.component.ItemComponentLoader;
import fr.maxlego08.menu.api.item.component.builtin.PotionDurationScaleComponent;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableFloat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;

@AutoComponentLoader
@SinceVersion("1.21.5")
public class PotionDurationScaleItemComponentLoader extends ItemComponentLoader {

    public PotionDurationScaleItemComponentLoader(){
        super("potion-duration-scale");
    }

    @Override
    public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
        path = this.normalizePath(path);
        ResolvableFloat durationScale = this.asResolvableFloat(configuration, path, 1.0f);
        return new PotionDurationScaleComponent(durationScale);
    }

    @Override
    public @Nullable ItemComponent fromItemStack(@NotNull ItemStack itemStack) {
        Float durationScale = itemStack.getData(DataComponentTypes.POTION_DURATION_SCALE);
        return durationScale == null ? null : new PotionDurationScaleComponent(ResolvableFloat.of(durationScale));
    }
}
