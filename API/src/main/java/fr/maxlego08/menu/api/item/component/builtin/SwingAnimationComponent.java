package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.paper.ResolvableSwingAnimation;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code swing_animation} data component: the arm animation played when the item is swung.
 */
public final class SwingAnimationComponent extends ItemComponent {
    private final ResolvableSwingAnimation swingAnimation;

    /**
     * Creates the component.
     *
     * @param swingAnimation the animation type and duration
     */
    public SwingAnimationComponent(ResolvableSwingAnimation swingAnimation) {
        this.swingAnimation = swingAnimation;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.swingAnimation, resolvedSwingAnimation -> itemStack.setData(DataComponentTypes.SWING_ANIMATION, resolvedSwingAnimation));
    }

    @Override
    public @Nullable Object serialize() {
        return this.swingAnimation.serialize();
    }
}
