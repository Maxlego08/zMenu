package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvablePotionEffect;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.SuspiciousStewEffects;
import io.papermc.paper.potion.SuspiciousEffectEntry;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Sets the {@code suspicious_stew_effects} data component: the effects given when a suspicious stew is eaten.
 */
@SuppressWarnings("unused")
public class SuspiciousStewEffectsComponent extends ItemComponent {

    private final @NotNull List<ResolvablePotionEffect> effects;

    /**
     * Creates the component.
     *
     * @param effects the effects
     */
    public SuspiciousStewEffectsComponent(@NotNull List<ResolvablePotionEffect> effects) {
        this.effects = effects;
    }

    /**
     * Returns the effects.
     *
     * @return the effects
     */
    public @NotNull List<ResolvablePotionEffect> getEffects() {
        return this.effects;
    }

    @Override
    public @Nullable Object serialize() {
        return Resolvable.serializeList(this.effects);
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        SuspiciousStewEffects.Builder builder = SuspiciousStewEffects.suspiciousStewEffects();

        for (ResolvablePotionEffect effect : this.effects) {
            PotionEffect resolvedEffect = Resolvable.resolve(context, effect);
            if (resolvedEffect != null) {
                builder.add(SuspiciousEffectEntry.create(resolvedEffect.getType(), resolvedEffect.getDuration()));
            }
        }

        itemStack.setData(DataComponentTypes.SUSPICIOUS_STEW_EFFECTS, builder.build());
    }

}
