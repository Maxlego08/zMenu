package fr.maxlego08.menu.api.item.component.builtin.variant.rabbit;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import org.bukkit.entity.Player;
import org.bukkit.entity.Rabbit;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code rabbit/variant} data component: the type of the rabbit spawned from the item.
 */
public final class RabbitVariantComponent extends ItemComponent {
    private final ResolvableEnum<Rabbit.Type> variant;

    /**
     * Creates the component.
     *
     * @param variant the rabbit type, resolved when the item is built
     */
    public RabbitVariantComponent(ResolvableEnum<Rabbit.Type> variant) {
        this.variant = variant;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.variant, resolvedVariant -> itemStack.setData(io.papermc.paper.datacomponent.DataComponentTypes.RABBIT_VARIANT, resolvedVariant));
    }

    @Override
    public @Nullable Object serialize() {
        return this.variant.serialize();
    }
}
