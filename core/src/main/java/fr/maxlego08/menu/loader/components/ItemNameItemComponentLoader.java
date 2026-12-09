package fr.maxlego08.menu.loader.components;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItemStackContext;
import fr.maxlego08.menu.api.item.component.ItemComponentLoader;
import fr.maxlego08.menu.api.item.component.builtin.ItemNameComponent;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableString;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;

@AutoComponentLoader
public class ItemNameItemComponentLoader extends ItemComponentLoader {

    public ItemNameItemComponentLoader(){
        super("item-name");
    }

    @Override
    public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
        path = this.normalizePath(path);
        String name = configuration.getString(path);
        if (name == null) {
            return null;
        }
        ResolvableString itemName = ResolvableString.autoOrNull(name);
        return new ItemNameComponent(itemName);
    }

    @Override
    public @Nullable ItemComponent fromItemStack(@NotNull ItemStack itemStack) {
        Component itemName = itemStack.getData(DataComponentTypes.ITEM_NAME);
        String text = itemName == null ? null : toLegacyText(itemName);
        return text == null ? null : new ItemNameComponent(ResolvableString.of(text));
    }
}
