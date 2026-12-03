package fr.maxlego08.menu.hooks.headdatabase;
import fr.maxlego08.menu.api.item.MaterialLoader;
import fr.maxlego08.menu.zcore.logger.Logger;

import fr.maxlego08.menu.api.annotation.AutoMaterialLoader;
import fr.maxlego08.menu.api.annotation.RequiresPlugin;
import me.arcaniax.hdb.api.HeadDatabaseAPI;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NonNull;

@AutoMaterialLoader
@RequiresPlugin("HeadDatabase")
public class HeadDatabaseLoader extends MaterialLoader {

    private final HeadDatabaseAPI api = new HeadDatabaseAPI();

    public HeadDatabaseLoader() {
        super("hdb");
    }

    @Override
    public ItemStack load(@NonNull Player player, @NonNull YamlConfiguration configuration, @NonNull String path, @NonNull String materialString) {

        try {

            return this.api.getItemHead(materialString);

        } catch (Exception exception) {
            Logger.error(exception);
        }

        return null;
    }

    @Override
    public boolean isCacheable() {
        return true;
    }

}
