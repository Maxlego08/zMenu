package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code repair_cost} data component: the extra experience levels charged when the item is used in an anvil.
 */
public class RepairCostComponent extends ItemComponent {
    private final ResolvableInt repairCost;

    /**
     * Creates the component with a fixed value.
     *
     * @param repairCost the extra levels
     */
    public RepairCostComponent(int repairCost) {
        this.repairCost = ResolvableInt.of(repairCost);
    }

    /**
     * Creates the component.
     *
     * @param repairCost the extra levels, resolved when the item is built
     */
    public RepairCostComponent(ResolvableInt repairCost) {
        this.repairCost = repairCost;
    }

    /**
     * Returns the extra levels charged in an anvil.
     *
     * @return the repair cost
     */
    public ResolvableInt getRepairCost() {
        return this.repairCost;
    }

    @Override
    public @Nullable Object serialize() {
        return this.repairCost.serialize();
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        this.applyResolvable(context, repairCost -> itemStack.setData(DataComponentTypes.REPAIR_COST, repairCost), this.repairCost);
    }
}
