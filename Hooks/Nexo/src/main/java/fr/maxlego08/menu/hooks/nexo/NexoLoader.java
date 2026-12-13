package fr.maxlego08.menu.hooks.nexo;

import com.nexomc.nexo.api.NexoItems;
import com.nexomc.nexo.items.ItemBuilder;
import fr.maxlego08.menu.api.annotation.AutoMaterialLoader;
import fr.maxlego08.menu.api.annotation.RequiresPlugin;
import fr.maxlego08.menu.api.item.MaterialLoader;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

/*
* If you have problems compiling this class, delete it there; At the moment, it is impossible to access the nexo API.
* */
@AutoMaterialLoader
@RequiresPlugin("Nexo")
public class NexoLoader extends MaterialLoader {

    public NexoLoader() {
        super("nexo");
    }

    @Override
    public ItemStack load(@NonNull Player player, @NonNull YamlConfiguration configuration, @NonNull String path, @NonNull String materialString) {
        ItemBuilder builder = NexoItems.itemFromId(materialString);
        return builder == null ? null : builder.build();
    }

    @Override
    public @Nullable ItemStack icon(@NonNull String material) {
        ItemBuilder builder = NexoItems.itemFromId(material);
        return builder == null ? null : builder.build();
    }
}
