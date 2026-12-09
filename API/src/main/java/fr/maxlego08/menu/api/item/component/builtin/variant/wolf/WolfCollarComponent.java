package fr.maxlego08.menu.api.item.component.builtin.variant.wolf;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableDyeColor;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code wolf/collar} data component: the collar color of the wolf spawned from the item.
 */
public final class WolfCollarComponent extends ItemComponent {
    private final ResolvableDyeColor color;

    /**
     * Creates the component.
     *
     * @param color the collar color, resolved when the item is built
     */
    public WolfCollarComponent(ResolvableDyeColor color) {
        this.color = color;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.color, resolvedColor -> itemStack.setData(DataComponentTypes.WOLF_COLLAR, resolvedColor));
    }

    @Override
    public @Nullable Object serialize() {
        return this.color.serialize();
    }
}
