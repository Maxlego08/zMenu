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
 * Sets the {@code damage} data component: the durability already lost by the item.
 */
@SuppressWarnings("unused")
public class DamageComponent extends ItemComponent {

    private final ResolvableInt damage;

    /**
     * Creates the component with a fixed value.
     *
     * @param damage the durability points lost
     */
    public DamageComponent(int damage) {
        this.damage = ResolvableInt.of(damage);
    }

    /**
     * Creates the component.
     *
     * @param damage the durability points lost, resolved when the item is built
     */
    public DamageComponent(ResolvableInt damage) {
        this.damage = damage;
    }

    /**
     * Returns the durability points lost.
     *
     * @return the damage
     */
    public ResolvableInt getDamage() {
        return this.damage;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        this.applyResolvable(context, damage -> itemStack.setData(DataComponentTypes.DAMAGE, damage), this.damage);
    }

    @Override
    public @Nullable Object serialize() {
        return this.damage.serialize();
    }

}
