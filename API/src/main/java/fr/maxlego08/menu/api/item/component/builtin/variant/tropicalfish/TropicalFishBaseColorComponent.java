package fr.maxlego08.menu.api.item.component.builtin.variant.tropicalfish;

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
 * Sets the {@code tropical_fish/base_color} data component: the body color of the tropical fish spawned from the item.
 */
public final class TropicalFishBaseColorComponent extends ItemComponent {
    private final ResolvableDyeColor baseColor;

    /**
     * Creates the component.
     *
     * @param baseColor the body color, resolved when the item is built
     */
    public TropicalFishBaseColorComponent(ResolvableDyeColor baseColor) {
        this.baseColor = baseColor;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.baseColor, resolvedBaseColor -> itemStack.setData(DataComponentTypes.TROPICAL_FISH_BASE_COLOR, resolvedBaseColor));
    }

    @Override
    public @Nullable Object serialize() {
        return this.baseColor.serialize();
    }
}
