package fr.maxlego08.menu.loader.components;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItemStackContext;
import fr.maxlego08.menu.api.item.component.ItemComponentLoader;
import fr.maxlego08.menu.api.item.component.builtin.ItemModelComponent;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableNamespacedKey;
import org.bukkit.NamespacedKey;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;

@AutoComponentLoader
@SinceVersion("1.21.3")
public class ItemModelItemComponentLoader extends ItemComponentLoader {

    public ItemModelItemComponentLoader(){
        super("item-model");
    }

    @Override
    public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
        path = this.normalizePath(path);
        String modelIdStr = configuration.getString(path);
        if (modelIdStr == null) return null;

        if (modelIdStr.contains("%")) {
            return new ItemModelComponent(ResolvableNamespacedKey.of(modelIdStr));
        }

        NamespacedKey namespacedKey = NamespacedKey.fromString(modelIdStr);

        return namespacedKey != null ? new ItemModelComponent(ResolvableNamespacedKey.of(namespacedKey)) : null;
    }

    @Override
    public @Nullable ItemComponent fromItemStack(@NotNull ItemStack itemStack) {
        Key model = itemStack.getData(DataComponentTypes.ITEM_MODEL);
        NamespacedKey namespacedKey = model == null ? null : NamespacedKey.fromString(model.asString());
        return namespacedKey == null ? null : new ItemModelComponent(ResolvableNamespacedKey.of(namespacedKey));
    }
}
