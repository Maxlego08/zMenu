package fr.maxlego08.menu.api.item.component.builtin.variant.zombienautilus;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableRegistryEntry;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.entity.ZombieNautilus;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code zombie_nautilus/variant} data component: the variant of the zombie nautilus spawned from the item.
 */
public final class ZombieNautilusVariantComponent extends ItemComponent {
    private final ResolvableRegistryEntry<ZombieNautilus.Variant> variant;

    /**
     * Creates the component.
     *
     * @param variant the zombie nautilus variant registry entry, resolved when the item is built
     */
    public ZombieNautilusVariantComponent(ResolvableRegistryEntry<ZombieNautilus.Variant> variant) {
        this.variant = variant;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.variant, resolvedVariant -> itemStack.setData(DataComponentTypes.ZOMBIE_NAUTILUS_VARIANT, resolvedVariant));
    }

    @Override
    public @Nullable Object serialize() {
        return this.variant.serialize();
    }
}
