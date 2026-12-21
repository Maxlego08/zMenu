package fr.maxlego08.menu.api.item.component.builtin.variant.villager;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableRegistryEntry;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code villager/variant} data component: the biome type of the villager spawned from the item.
 */
public final class VillagerVariantComponent extends ItemComponent {
    private final ResolvableRegistryEntry<Villager.Type> variant;

    /**
     * Creates the component.
     *
     * @param variant the villager type registry entry, resolved when the item is built
     */
    public VillagerVariantComponent(ResolvableRegistryEntry<Villager.Type> variant) {
        this.variant = variant;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.variant, resolvedVariant -> itemStack.setData(DataComponentTypes.VILLAGER_VARIANT, resolvedVariant));
    }

    @Override
    public @Nullable Object serialize() {
        return this.variant.serialize();
    }
}
