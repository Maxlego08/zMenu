package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableBoolean;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code glider} data component: lets the wearer glide like with an elytra.
 */
@SuppressWarnings("unused")
public class GliderComponent extends ItemComponent {
    private final @NotNull ResolvableBoolean glider;

    /**
     * Creates the component.
     *
     * @param glider whether the item enables gliding
     */
    public GliderComponent(@NotNull ResolvableBoolean glider) {
        this.glider = glider;
    }

    /**
     * Returns whether the item enables gliding.
     *
     * @return the flag
     */
    public @NotNull ResolvableBoolean isGlider() {
        return this.glider;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        this.applyResolvable(context, glider -> {
            if (glider) {
                itemStack.setData(DataComponentTypes.GLIDER);
            } else {
                itemStack.unsetData(DataComponentTypes.GLIDER);
            }
        }, this.glider);
    }

    @Override
    public @Nullable Object serialize() {
        return this.glider.serialize();
    }
}
