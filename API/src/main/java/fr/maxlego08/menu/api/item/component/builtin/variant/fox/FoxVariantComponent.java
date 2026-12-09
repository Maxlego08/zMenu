package fr.maxlego08.menu.api.item.component.builtin.variant.fox;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Fox;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code fox/variant} data component: the type of the fox spawned from the item.
 */
public final class FoxVariantComponent extends ItemComponent {
    private final ResolvableEnum<Fox.Type> variant;

    /**
     * Creates the component.
     *
     * @param variant the fox type, resolved when the item is built
     */
    public FoxVariantComponent(ResolvableEnum<Fox.Type> variant) {
        this.variant = variant;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.variant, resolvedVariant -> itemStack.setData(DataComponentTypes.FOX_VARIANT, resolvedVariant));
    }

    @Override
    public @Nullable Object serialize() {
        return this.variant.serialize();
    }
}
