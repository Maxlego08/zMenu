package fr.maxlego08.menu.hooks.nova;

import fr.maxlego08.menu.api.annotation.AutoMaterialLoader;
import fr.maxlego08.menu.api.annotation.RequiresPlugin;
import fr.maxlego08.menu.api.item.MaterialLoader;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NonNull;
import xyz.xenondevs.nova.api.Nova;
import xyz.xenondevs.nova.api.block.NovaBlock;
import xyz.xenondevs.nova.api.block.NovaBlockRegistry;
import xyz.xenondevs.nova.api.item.NovaItem;
import xyz.xenondevs.nova.api.item.NovaItemRegistry;

@AutoMaterialLoader
@RequiresPlugin("Nova")
public class NovaLoader extends MaterialLoader {
    public NovaLoader() {
        super("nova");
    }

    @Override
    public ItemStack load(@NonNull Player player, @NonNull YamlConfiguration configuration, @NonNull String path, @NonNull String materialString) {
        NovaBlockRegistry blockRegistry = Nova.getNova().getBlockRegistry();
        NovaItemRegistry itemRegistry = Nova.getNova().getItemRegistry();
        NovaBlock block = blockRegistry.getOrNull(materialString);
        if (block != null) {
            NovaItem blockItem = block.getItem();
            return blockItem == null ? null : blockItem.createItemStack();
        }
        NovaItem item = itemRegistry.getOrNull(materialString);
        return item == null ? null : item.createItemStack();
    }
}
