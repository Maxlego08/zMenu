package fr.maxlego08.menu.loader.components;

import fr.maxlego08.menu.api.annotations.AutoComponentLoader;
import fr.maxlego08.menu.api.context.MenuItemStackContext;
import fr.maxlego08.menu.api.itemstack.ItemComponent;
import fr.maxlego08.menu.api.itemstack.components.ContainerLootComponent;
import fr.maxlego08.menu.api.loader.ItemComponentLoader;
import fr.maxlego08.menu.api.utils.resolvable.lang.ResolvableEnum;
import fr.maxlego08.menu.api.utils.resolvable.lang.ResolvableLong;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.SeededContainerLoot;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.loot.LootTables;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;

@AutoComponentLoader
public class ContainerLootItemComponentLoader extends ItemComponentLoader {

    public ContainerLootItemComponentLoader(){
        super("container-loot");
    }

    @Override
    public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
        if (componentSection == null) return null;ResolvableEnum<LootTables> lootTablesResolvable = ResolvableEnum.autoOrNull(LootTables.class, componentSection.getString("loot-table"));
        ResolvableLong seed = this.asResolvableLong(componentSection, "seed", 0L);
        return new ContainerLootComponent(lootTablesResolvable, seed);
    }

    @Override
    public @Nullable ItemComponent fromItemStack(@NotNull ItemStack itemStack) {
        SeededContainerLoot containerLoot = itemStack.getData(DataComponentTypes.CONTAINER_LOOT);
        if (containerLoot == null) return null;
        String lootTableKey = containerLoot.lootTable().asString();
        for (LootTables lootTable : LootTables.values()) {
            if (lootTable.getKey().asString().equals(lootTableKey)) {
                return new ContainerLootComponent(ResolvableEnum.of(LootTables.class, lootTable), ResolvableLong.of(containerLoot.seed()));
            }
        }
        return null;
    }
}
