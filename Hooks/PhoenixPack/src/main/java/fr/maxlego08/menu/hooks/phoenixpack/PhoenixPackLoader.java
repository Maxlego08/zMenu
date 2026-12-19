package fr.maxlego08.menu.hooks.phoenixpack;

import com.phoenixplugins.phoenixpack.api.PhoenixPack;
import com.phoenixplugins.phoenixpack.api.PhoenixPackAPI;
import fr.maxlego08.menu.api.annotation.AutoMaterialLoader;
import fr.maxlego08.menu.api.annotation.RequiresPlugin;
import fr.maxlego08.menu.api.item.MaterialLoader;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

/**
 * Custom items of PhoenixPack, written {@code material: phoenixpack:<item id>}.
 */
@AutoMaterialLoader
@RequiresPlugin("PhoenixPack")
public class PhoenixPackLoader extends MaterialLoader {

    public PhoenixPackLoader() {
        super("phoenixpack");
    }

    @Override
    public ItemStack load(@NonNull Player player, @NonNull YamlConfiguration configuration, @NonNull String path, @NonNull String materialString) {
        return this.stack(materialString);
    }

    @Override
    public @Nullable ItemStack icon(@NonNull String material) {
        return this.stack(material);
    }

    private @Nullable ItemStack stack(@NonNull String id) {
        return PhoenixPackAPI.find().filter(PhoenixPack::isLoaded).flatMap(pack -> pack.items().stack(id, 1)).orElse(null);
    }
}
