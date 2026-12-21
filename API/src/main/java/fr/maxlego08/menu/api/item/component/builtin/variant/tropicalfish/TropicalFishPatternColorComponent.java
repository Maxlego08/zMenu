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
 * Sets the {@code tropical_fish/pattern_color} data component: the pattern color of the tropical fish spawned from the item.
 */
public final class TropicalFishPatternColorComponent extends ItemComponent {
    private final ResolvableDyeColor patternColor;

    /**
     * Creates the component.
     *
     * @param patternColor the pattern color, resolved when the item is built
     */
    public TropicalFishPatternColorComponent(ResolvableDyeColor patternColor) {
        this.patternColor = patternColor;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.patternColor, resolvedPatternColor -> itemStack.setData(DataComponentTypes.TROPICAL_FISH_PATTERN_COLOR, resolvedPatternColor));
    }

    @Override
    public @Nullable Object serialize() {
        return this.patternColor.serialize();
    }
}
