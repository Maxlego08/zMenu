package fr.maxlego08.menu.hooks.zhead;

import fr.maxlego08.head.api.HeadManager;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.annotation.AutoMaterialLoader;
import fr.maxlego08.menu.api.annotation.RequiresPlugin;
import fr.maxlego08.menu.api.item.MaterialLoader;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NonNull;

@AutoMaterialLoader
@RequiresPlugin("zHead")
public class ZHeadLoader extends MaterialLoader {

    private final HeadManager headManager;

    public ZHeadLoader(MenuPlugin plugin) {
        super("zhd");
        this.headManager = plugin.getProvider(HeadManager.class);
    }

    @Override
    public ItemStack load(@NonNull Player player, @NonNull YamlConfiguration configuration, @NonNull String path, @NonNull String materialString) {
        return this.headManager.createItemStack(materialString);
    }
}
