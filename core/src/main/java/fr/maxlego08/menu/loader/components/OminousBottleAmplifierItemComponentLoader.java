package fr.maxlego08.menu.loader.components;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItemStackContext;
import fr.maxlego08.menu.api.item.component.ItemComponentLoader;
import fr.maxlego08.menu.api.item.component.builtin.OminousBottleAmplifierComponent;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.OminousBottleAmplifier;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;

@AutoComponentLoader
public class OminousBottleAmplifierItemComponentLoader extends ItemComponentLoader {

    public OminousBottleAmplifierItemComponentLoader(){
        super("ominous-bottle-amplifier");
    }

    @Override
    public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
        path = this.normalizePath(path);
        ResolvableInt amplifier = this.asResolvableInt(configuration, path);
        if (amplifier == null) return null;
        return new OminousBottleAmplifierComponent(amplifier);
    }

    @Override
    public @Nullable ItemComponent fromItemStack(@NotNull ItemStack itemStack) {
        OminousBottleAmplifier amplifier = itemStack.getData(DataComponentTypes.OMINOUS_BOTTLE_AMPLIFIER);
        return amplifier == null ? null : new OminousBottleAmplifierComponent(ResolvableInt.of(amplifier.amplifier()));
    }
}
