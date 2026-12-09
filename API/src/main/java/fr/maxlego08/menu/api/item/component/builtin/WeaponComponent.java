package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableFloat;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Weapon;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Sets the {@code weapon} data component: the durability cost of attacks and the shield-disabling effect.
 */
@SuppressWarnings("unused")
public class WeaponComponent extends ItemComponent {
    private final ResolvableInt itemDamagePerAttack;
    private final ResolvableFloat disableBlockingForSeconds;

    /**
     * Creates the component with fixed values.
     *
     * @param itemDamagePerAttack       the durability lost per attack
     * @param disableBlockingForSeconds the time, in seconds, a hit disables the target's shield ({@code 0} for none)
     */
    public WeaponComponent(int itemDamagePerAttack, float disableBlockingForSeconds) {
        this.itemDamagePerAttack = ResolvableInt.of(itemDamagePerAttack);
        this.disableBlockingForSeconds = ResolvableFloat.of(disableBlockingForSeconds);
    }

    /**
     * Creates the component.
     *
     * @param itemDamagePerAttack       the durability lost per attack
     * @param disableBlockingForSeconds the time, in seconds, a hit disables the target's shield ({@code 0} for none)
     */
    public WeaponComponent(ResolvableInt itemDamagePerAttack, ResolvableFloat disableBlockingForSeconds) {
        this.itemDamagePerAttack = itemDamagePerAttack;
        this.disableBlockingForSeconds = disableBlockingForSeconds;
    }

    /**
     * Returns the durability lost per attack.
     *
     * @return the damage per attack
     */
    public ResolvableInt getItemDamagePerAttack() {
        return this.itemDamagePerAttack;
    }

    /**
     * Returns the time a hit disables the target's shield.
     *
     * @return the time, in seconds
     */
    public ResolvableFloat getDisableBlockingForSeconds() {
        return this.disableBlockingForSeconds;
    }

    @Override
    public @Nullable Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        if (!Objects.equals(this.itemDamagePerAttack.serialize(), 1)) map.put("item-damage-per-attack", this.itemDamagePerAttack.serialize());
        if (!Objects.equals(this.disableBlockingForSeconds.serialize(), 0f)) map.put("disable-blocking-for-seconds", this.disableBlockingForSeconds.serialize());
        return map;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Weapon.Builder weapon = Weapon.weapon();

        Resolvable.applyResolvable(context, this.itemDamagePerAttack, weapon::itemDamagePerAttack);
        Resolvable.applyResolvable(context, this.disableBlockingForSeconds, weapon::disableBlockingForSeconds);

        itemStack.setData(DataComponentTypes.WEAPON, weapon.build());
    }
}
