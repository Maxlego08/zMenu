package fr.maxlego08.menu.loader.materials;

import fr.maxlego08.menu.api.annotation.AutoMaterialLoader;
import fr.maxlego08.menu.api.item.MaterialLoader;
import fr.maxlego08.menu.common.utils.nms.ItemStackUtils;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NonNull;

@AutoMaterialLoader
public class Base64Loader extends MaterialLoader {
    
    public Base64Loader() {
        super("base64");
    }

    @Override
    public ItemStack load(@NonNull Player player, @NonNull YamlConfiguration configuration, @NonNull String path, @NonNull String materialString) {
        return ItemStackUtils.deserializeItemStack(materialString);
    }

    @Override
    public boolean isCacheable() {
        return true;
    }
}
