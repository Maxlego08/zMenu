package fr.maxlego08.menu.hooks.itemsadder;

import dev.lone.itemsadder.api.CustomStack;
import fr.maxlego08.menu.api.annotation.AutoMaterialLoader;
import fr.maxlego08.menu.api.annotation.RequiresPlugin;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.item.MaterialLoader;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

@AutoMaterialLoader
@RequiresPlugin("ItemsAdder")
public class ItemsAdderLoader extends MaterialLoader {

    public ItemsAdderLoader() {
        super("itemsadder");
    }

    @Override
    public ItemStack load(@NonNull Player player, @NonNull YamlConfiguration configuration, @NonNull String path, @NonNull String materialString) {
        CustomStack customStack = CustomStack.getInstance(materialString);
        if (customStack == null) {
            if (Configuration.enableDebug)
                Logger.info("ItemsAdderLoader: Item '" + materialString + "' not found, available items: " + CustomStack.getNamespacedIdsInRegistry());
            return null;
        }
        return customStack.getItemStack().clone();
    }

    @Override
    public @Nullable ItemStack icon(@NonNull String material) {
        CustomStack customStack = CustomStack.getInstance(material);
        return customStack == null ? null : customStack.getItemStack().clone();
    }
}
