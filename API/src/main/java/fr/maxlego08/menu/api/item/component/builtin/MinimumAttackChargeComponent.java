package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableFloat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code minimum_attack_charge} data component: the attack charge needed before the item can attack.
 */
@SuppressWarnings("unused")
public class MinimumAttackChargeComponent extends ItemComponent {
    private final @NotNull ResolvableFloat minimumAttackCharge;

    /**
     * Creates the component.
     *
     * @param minimumAttackCharge the minimum charge, from 0 to 1
     */
    public MinimumAttackChargeComponent(@NotNull ResolvableFloat minimumAttackCharge) {
        this.minimumAttackCharge = minimumAttackCharge;
    }

    /**
     * Returns the minimum attack charge.
     *
     * @return the charge, from 0 to 1
     */
    public @NotNull ResolvableFloat getMinimumAttackCharge() {
        return this.minimumAttackCharge;
    }

    @Override
    public @Nullable Object serialize() {
        return this.minimumAttackCharge.serialize();
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Float resolvedMinimumAttackCharge = Resolvable.resolve(context, this.minimumAttackCharge);
        if (resolvedMinimumAttackCharge != null) {
            itemStack.setData(DataComponentTypes.MINIMUM_ATTACK_CHARGE, resolvedMinimumAttackCharge);
        }
    }
}
