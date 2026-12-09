package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableBoolean;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableFloat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.UseEffects;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Sets the {@code use_effects} data component: how the holder moves while using the item.
 */
@SuppressWarnings("unused")
public class UseEffectsComponent extends ItemComponent {

    private final @NotNull ResolvableBoolean canSprint;
    private final @NotNull ResolvableFloat speedMultiplier;
    private final @NotNull ResolvableBoolean interactVibration;

    /**
     * Creates the component.
     *
     * @param canSprint         whether the holder can sprint while using the item
     * @param speedMultiplier   the movement speed multiplier while using the item
     * @param interactVibration whether using the item emits a vibration (sculk)
     */
    public UseEffectsComponent(@NotNull ResolvableBoolean canSprint, @NotNull ResolvableFloat speedMultiplier, @NotNull ResolvableBoolean interactVibration) {
        this.canSprint = canSprint;
        this.speedMultiplier = speedMultiplier;
        this.interactVibration = interactVibration;
    }

    /**
     * Returns whether the holder can sprint while using the item.
     *
     * @return the flag
     */
    public @NotNull ResolvableBoolean isCanSprint() {
        return this.canSprint;
    }

    /**
     * Returns the movement speed multiplier while using the item.
     *
     * @return the multiplier
     */
    public @NotNull ResolvableFloat getSpeedMultiplier() {
        return this.speedMultiplier;
    }

    /**
     * Returns whether using the item emits a vibration.
     *
     * @return the flag
     */
    public @NotNull ResolvableBoolean isInteractVibration() {
        return this.interactVibration;
    }

    @Override
    public @Nullable Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        if (!Boolean.FALSE.equals(this.canSprint.serialize())) map.put("can-sprint", this.canSprint.serialize());
        if (!Objects.equals(this.speedMultiplier.serialize(), 0.2f)) map.put("speed-multiplier", this.speedMultiplier.serialize());
        if (!Boolean.TRUE.equals(this.interactVibration.serialize())) map.put("interact-vibrations", this.interactVibration.serialize());
        return map;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        UseEffects.Builder builder = UseEffects.useEffects();

        this.applyResolvable(context, builder::canSprint, this.canSprint);
        this.applyResolvable(context, builder::speedMultiplier, this.speedMultiplier);
        this.applyResolvable(context, builder::interactVibrations, this.interactVibration);

        itemStack.setData(DataComponentTypes.USE_EFFECTS, builder.build());
    }
}
