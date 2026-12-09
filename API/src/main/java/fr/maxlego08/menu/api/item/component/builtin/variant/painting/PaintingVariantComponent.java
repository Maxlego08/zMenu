package fr.maxlego08.menu.api.item.component.builtin.variant.painting;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableRegistryEntry;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.Art;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code painting/variant} data component: the art of the painting placed from the item.
 */
public final class PaintingVariantComponent extends ItemComponent {
    private final ResolvableRegistryEntry<Art> variant;

    /**
     * Creates the component.
     *
     * @param variant the painting art registry entry, resolved when the item is built
     */
    public PaintingVariantComponent(ResolvableRegistryEntry<Art> variant) {
        this.variant = variant;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.variant, resolvedVariant -> itemStack.setData(DataComponentTypes.PAINTING_VARIANT, resolvedVariant));
    }

    @Override
    public @Nullable Object serialize() {
        return this.variant.serialize();
    }
}
