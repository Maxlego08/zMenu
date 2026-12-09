package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code max_damage} data component: the item's maximum durability.
 */
@SuppressWarnings("unused")
public class MaxDamageComponent extends ItemComponent {

    private final ResolvableInt maxDamage;

    /**
     * Creates the component with a fixed value.
     *
     * @param maxDamage the maximum durability
     */
    public MaxDamageComponent(int maxDamage) {
        this.maxDamage = ResolvableInt.of(maxDamage);
    }

    /**
     * Creates the component.
     *
     * @param maxDamage the maximum durability, resolved when the item is built
     */
    public MaxDamageComponent(ResolvableInt maxDamage) {
        this.maxDamage = maxDamage;
    }

    /**
     * Returns the maximum durability.
     *
     * @return the maximum durability
     */
    public ResolvableInt getMaxDamage() {
        return this.maxDamage;
    }

    @Override
    public @Nullable Object serialize() {
        return this.maxDamage.serialize();
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        this.applyResolvable(context, maxDamage -> itemStack.setData(DataComponentTypes.MAX_DAMAGE, maxDamage), this.maxDamage);
    }

}
