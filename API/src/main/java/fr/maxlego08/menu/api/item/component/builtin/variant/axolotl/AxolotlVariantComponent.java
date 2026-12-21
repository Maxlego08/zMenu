package fr.maxlego08.menu.api.item.component.builtin.variant.axolotl;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Axolotl;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code axolotl/variant} data component: the variant of the axolotl spawned from the item (bucket or spawn egg).
 */
public final class AxolotlVariantComponent extends ItemComponent {
    private final ResolvableEnum<Axolotl.Variant> variant;

    /**
     * Creates the component.
     *
     * @param variant the axolotl variant, resolved when the item is built
     */
    public AxolotlVariantComponent(ResolvableEnum<Axolotl.Variant> variant) {
        this.variant = variant;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.variant, resolvedVariant -> itemStack.setData(DataComponentTypes.AXOLOTL_VARIANT, resolvedVariant));
    }

    @Override
    public @Nullable Object serialize() {
        return this.variant.serialize();
    }
}
