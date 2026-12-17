package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableLong;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.SeededContainerLoot;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.loot.LootTables;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sets the {@code container_loot} data component: the loot table that fills the container when it is placed and opened.
 * Nothing is applied when the loot table resolves to {@code null}.
 */
@SuppressWarnings("unused")
public class ContainerLootComponent extends ItemComponent {

    private final @Nullable ResolvableEnum<LootTables> resolvableLootTable;
    private final @NotNull ResolvableLong seed;

    /**
     * Creates the component.
     *
     * @param resolvableLootTable the loot table, or {@code null} to apply nothing
     * @param seed                the loot seed ({@code 0} for a random one)
     */
    public ContainerLootComponent(@Nullable ResolvableEnum<LootTables> resolvableLootTable, @NotNull ResolvableLong seed) {
        this.resolvableLootTable = resolvableLootTable;
        this.seed = seed;
    }

    /**
     * Returns the loot table.
     *
     * @return the loot table, or {@code null}
     */
    public @Nullable ResolvableEnum<LootTables> getResolvableLootTable() {
        return this.resolvableLootTable;
    }

    /**
     * Returns the loot seed.
     *
     * @return the seed ({@code 0} for a random one)
     */
    public @NotNull ResolvableLong getSeed() {
        return this.seed;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        LootTables lootTable = Resolvable.resolve(context, this.resolvableLootTable);
        if (lootTable == null) return;

        SeededContainerLoot.Builder containerLoot = SeededContainerLoot.seededContainerLoot(lootTable.getKey());
        this.applyResolvable(context, containerLoot::seed, this.seed);

        itemStack.setData(DataComponentTypes.CONTAINER_LOOT, containerLoot.build());
    }

    @Override
    public @Nullable Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        if (this.resolvableLootTable != null) map.put("loot-table", this.resolvableLootTable.serialize());
        if (this.seed.isDynamic() || !Long.valueOf(0L).equals(this.seed.getResolvedValue())) {
            map.put("seed", this.seed.serialize());
        }
        return map;
    }

}
