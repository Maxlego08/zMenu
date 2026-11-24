package fr.maxlego08.menu.loader.components;

import fr.maxlego08.menu.api.annotation.AutoComponentLoader;
import fr.maxlego08.menu.api.annotation.SinceVersion;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItemStackContext;
import fr.maxlego08.menu.api.item.component.ItemComponentLoader;
import fr.maxlego08.menu.api.item.component.builtin.CanBreakComponent;
import fr.maxlego08.menu.api.resolvable.paper.ResolvableBlockPredicate;
import fr.maxlego08.menu.api.resolvable.paper.ResolvableRegistryKeySet;
import fr.maxlego08.menu.api.resolvable.paper.TypedKeySetResolvable;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemAdventurePredicate;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.block.BlockType;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

@AutoComponentLoader
@SinceVersion("1.21.3")
public final class CanBreakItemComponentLoader extends ItemComponentLoader {

    public CanBreakItemComponentLoader() {
        super("can-break");
    }

    @Override
    public @Nullable ItemComponent load(@NotNull MenuItemStackContext context, @NotNull File file, @NotNull YamlConfiguration configuration, @NotNull String path, @Nullable ConfigurationSection componentSection) {
        if (componentSection == null) return null;
        List<ResolvableBlockPredicate> blockPredicateList = new ArrayList<>();
        List<String> blocks = componentSection.getStringList("blocks");
        for (String block : blocks) {
            TypedKeySetResolvable<BlockType> blockTypes = ResolvableRegistryKeySet.typedKeySetOrNull(RegistryKey.BLOCK, block);
            if (blockTypes != null) {
                blockPredicateList.add(new ResolvableBlockPredicate(blockTypes));
            }
        }
        return blockPredicateList.isEmpty() ? null : new CanBreakComponent(blockPredicateList);
    }

    @Override
    public @Nullable ItemComponent fromItemStack(@NotNull ItemStack itemStack) {
        ItemAdventurePredicate predicate = itemStack.getData(DataComponentTypes.CAN_BREAK);
        if (predicate == null) return null;
        List<ResolvableBlockPredicate> blockPredicates = CanPlaceOnItemComponentLoader.toResolvableBlockPredicates(predicate);
        return blockPredicates == null ? null : new CanBreakComponent(blockPredicates);
    }
}
