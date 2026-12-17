package fr.maxlego08.menu.loader.components;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItemStackContext;
import fr.maxlego08.menu.api.item.component.ItemComponentLoader;
import fr.maxlego08.menu.api.item.component.builtin.RepairCostComponent;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;

@AutoComponentLoader
public class RepairCostItemComponentLoader extends ItemComponentLoader {

    public RepairCostItemComponentLoader(){
        super("repair-cost");
    }

    @Override
    public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
        path = this.normalizePath(path);
        ResolvableInt cost = this.asResolvableInt(configuration, path);
        if (cost == null) return null;
        return new RepairCostComponent(cost);
    }

    @Override
    public @Nullable ItemComponent fromItemStack(@NotNull ItemStack itemStack) {
        Integer cost = itemStack.getData(DataComponentTypes.REPAIR_COST);
        return cost == null ? null : new RepairCostComponent(ResolvableInt.of(cost));
    }
}
