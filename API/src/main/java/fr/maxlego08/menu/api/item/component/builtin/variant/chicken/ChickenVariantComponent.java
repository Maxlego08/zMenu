package fr.maxlego08.menu.api.item.component.builtin.variant.chicken;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableRegistryEntry;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code chicken/variant} data component: the variant of the chicken spawned from the item.
 */
public final class ChickenVariantComponent extends ItemComponent {
    private final ResolvableRegistryEntry<Chicken.Variant> variant;

    /**
     * Creates the component.
     *
     * @param variant the chicken variant registry entry, resolved when the item is built
     */
    public ChickenVariantComponent(ResolvableRegistryEntry<Chicken.Variant> variant) {
        this.variant = variant;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.variant, resolvedVariant -> itemStack.setData(DataComponentTypes.CHICKEN_VARIANT, resolvedVariant));
    }

    @Override
    public @Nullable Object serialize() {
        return this.variant.serialize();
    }
}
