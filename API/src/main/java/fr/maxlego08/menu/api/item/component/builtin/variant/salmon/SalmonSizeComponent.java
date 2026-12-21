package fr.maxlego08.menu.api.item.component.builtin.variant.salmon;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.entity.Salmon;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code salmon/size} data component: the size of the salmon spawned from the item.
 */
public final class SalmonSizeComponent extends ItemComponent {
    private final ResolvableEnum<Salmon.Variant> size;

    /**
     * Creates the component.
     *
     * @param size the salmon size, resolved when the item is built
     */
    public SalmonSizeComponent(ResolvableEnum<Salmon.Variant> size) {
        this.size = size;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.size, resolvedSize -> itemStack.setData(DataComponentTypes.SALMON_SIZE, resolvedSize));
    }

    @Override
    public @Nullable Object serialize() {
        return this.size.serialize();
    }
}
