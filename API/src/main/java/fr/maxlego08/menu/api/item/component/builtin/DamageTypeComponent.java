package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableDamageType;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sets the {@code damage_type} data component: the damage type dealt by attacks made with the item.
 */
@SuppressWarnings("unused")
public class DamageTypeComponent extends ItemComponent {

    private final @NotNull ResolvableDamageType damageType;

    /**
     * Creates the component.
     *
     * @param damageType the damage type dealt
     */
    public DamageTypeComponent(@NotNull ResolvableDamageType damageType) {
        this.damageType = damageType;
    }

    /**
     * Returns the damage type dealt.
     *
     * @return the damage type
     */
    public @NotNull ResolvableDamageType getDamageType() {
        return this.damageType;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        DamageType resolvedDamageType = Resolvable.resolve(context, this.damageType);
        if (resolvedDamageType != null) {
            itemStack.setData(DataComponentTypes.DAMAGE_TYPE, resolvedDamageType);
        }
    }

    @Override
    public @Nullable Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("types", this.damageType.serialize());
        return map;
    }

}
