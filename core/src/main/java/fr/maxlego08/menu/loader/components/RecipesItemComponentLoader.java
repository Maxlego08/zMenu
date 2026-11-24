package fr.maxlego08.menu.loader.components;

import fr.maxlego08.menu.api.annotations.AutoComponentLoader;
import fr.maxlego08.menu.api.context.MenuItemStackContext;
import fr.maxlego08.menu.api.itemstack.ItemComponent;
import fr.maxlego08.menu.api.itemstack.components.RecipesComponent;
import fr.maxlego08.menu.api.loader.ItemComponentLoader;
import fr.maxlego08.menu.api.utils.resolvable.bukkit.ResolvableNamespacedKey;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

@AutoComponentLoader
public class RecipesItemComponentLoader extends ItemComponentLoader {

    public RecipesItemComponentLoader(){
        super("recipes");
    }

    @Override
    public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
        path = this.normalizePath(path);
        List<String> rawRecipes = configuration.getStringList(path);
        List<ResolvableNamespacedKey> recipes = new ArrayList<>();
        for (String rawRecipe : rawRecipes){
            recipes.add(ResolvableNamespacedKey.auto(rawRecipe));
        }
        if (recipes.isEmpty()) return null;
        return new RecipesComponent(recipes);
    }

    @Override
    public @Nullable ItemComponent fromItemStack(@NotNull ItemStack itemStack) {
        List<Key> keys = itemStack.getData(DataComponentTypes.RECIPES);
        if (keys == null || keys.isEmpty()) return null;

        List<ResolvableNamespacedKey> recipes = new ArrayList<>(keys.size());
        for (Key key : keys) {
            NamespacedKey namespacedKey = NamespacedKey.fromString(key.asString());
            if (namespacedKey == null) return null;
            recipes.add(ResolvableNamespacedKey.of(namespacedKey));
        }
        return new RecipesComponent(recipes);
    }
}
