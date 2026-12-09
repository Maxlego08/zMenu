package fr.maxlego08.menu.api.item.component.builtin.variant.mooshroom;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.MushroomCow;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code mooshroom/variant} data component: the variant of the mooshroom spawned from the item.
 */
public final class MushroomVariantComponent extends ItemComponent {
    private final ResolvableEnum<MushroomCow.Variant> variant;

    /**
     * Creates the component.
     *
     * @param variant the mooshroom variant, resolved when the item is built
     */
    public MushroomVariantComponent(ResolvableEnum<MushroomCow.Variant> variant) {
        this.variant = variant;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.variant, resolvedVariant -> itemStack.setData(DataComponentTypes.MOOSHROOM_VARIANT, resolvedVariant));
    }

    @Override
    public @Nullable Object serialize() {
        return this.variant.serialize();
    }
}
