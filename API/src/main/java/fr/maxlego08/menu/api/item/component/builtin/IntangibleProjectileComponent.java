package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code intangible_projectile} data component: the projectile shot from the item cannot be picked up.
 */
public class IntangibleProjectileComponent extends ItemComponent {
    private final boolean intangible;

    /**
     * Creates the component.
     *
     * @param intangible {@code true} to add the component, {@code false} to leave the item unchanged
     */
    public IntangibleProjectileComponent(boolean intangible) {
        this.intangible = intangible;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        if (this.intangible)
            itemStack.setData(DataComponentTypes.INTANGIBLE_PROJECTILE);
    }

    @Override
    public @Nullable Object serialize() {
        return this.intangible;
    }
}
