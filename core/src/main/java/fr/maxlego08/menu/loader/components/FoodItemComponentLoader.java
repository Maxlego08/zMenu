package fr.maxlego08.menu.loader.components;

import fr.maxlego08.menu.api.annotations.AutoComponentLoader;
import fr.maxlego08.menu.api.context.MenuItemStackContext;
import fr.maxlego08.menu.api.itemstack.ItemComponent;
import fr.maxlego08.menu.api.itemstack.components.FoodComponent;
import fr.maxlego08.menu.api.loader.ItemComponentLoader;
import fr.maxlego08.menu.api.utils.resolvable.lang.ResolvableBoolean;
import fr.maxlego08.menu.api.utils.resolvable.lang.ResolvableFloat;
import fr.maxlego08.menu.api.utils.resolvable.lang.ResolvableInt;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.FoodProperties;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;

@AutoComponentLoader
public class FoodItemComponentLoader extends ItemComponentLoader {

    public FoodItemComponentLoader() {
        super("food");
    }

    @Override
    public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
        if (componentSection == null) return null;

        ResolvableInt nutrition = this.asResolvableInt(componentSection, "nutrition");
        ResolvableFloat saturation = this.asResolvableFloat(componentSection, "saturation");
        ResolvableBoolean canAlwaysEat = this.asResolvableBoolean(componentSection, "can-always-eat");

        if (nutrition == null || saturation == null) {
            return null;
        }

        canAlwaysEat = canAlwaysEat != null ? canAlwaysEat : ResolvableBoolean.of(false);
        return new FoodComponent(nutrition, saturation, canAlwaysEat);
    }

    @Override
    public @Nullable ItemComponent fromItemStack(@NotNull ItemStack itemStack) {
        FoodProperties food = itemStack.getData(DataComponentTypes.FOOD);
        if (food == null) return null;
        return new FoodComponent(ResolvableInt.of(food.nutrition()), ResolvableFloat.of(food.saturation()), ResolvableBoolean.of(food.canAlwaysEat()));
    }
}
