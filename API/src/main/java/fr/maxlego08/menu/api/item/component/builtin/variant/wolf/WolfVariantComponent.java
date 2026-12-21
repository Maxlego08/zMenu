package fr.maxlego08.menu.api.item.component.builtin.variant.wolf;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableRegistryEntry;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code wolf/variant} data component: the variant of the wolf spawned from the item.
 */
public final class WolfVariantComponent extends ItemComponent {
    private final ResolvableRegistryEntry<Wolf.Variant> variant;

    /**
     * Creates the component.
     *
     * @param variant the wolf variant registry entry, resolved when the item is built
     */
    public WolfVariantComponent(ResolvableRegistryEntry<Wolf.Variant> variant) {
        this.variant = variant;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.variant, resolvedVariant -> itemStack.setData(DataComponentTypes.WOLF_VARIANT, resolvedVariant));
    }

    @Override
    public @Nullable Object serialize() {
        return this.variant.serialize();
    }
}
