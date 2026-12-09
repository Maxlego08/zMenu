package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code max_stack_size} data component: how many items fit in one stack (1 to 99).
 */
public class MaxStackSizeComponent extends ItemComponent {
    private final ResolvableInt maxStackSize;

    /**
     * Creates the component.
     *
     * @param maxStackSize the maximum stack size, from 1 to 99
     */
    public MaxStackSizeComponent(ResolvableInt maxStackSize) {
        this.maxStackSize = maxStackSize;
    }

    /**
     * Returns the maximum stack size.
     *
     * @return the maximum stack size
     */
    public ResolvableInt getMaxStackSize() {
        return this.maxStackSize;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.maxStackSize, resolved -> itemStack.setData(DataComponentTypes.MAX_STACK_SIZE, resolved));
    }

    @Override
    public @Nullable Object serialize() {
        return this.maxStackSize.serialize();
    }
}
