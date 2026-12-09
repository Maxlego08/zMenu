package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableFloat;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.AttackRange;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Sets the {@code attack_range} data component: the reach of melee attacks made with the item. Distances are in blocks;
 * a {@code null} value keeps the vanilla default.
 */
public final class AttackRangeComponent extends ItemComponent {

    private final ResolvableFloat minReach;
    private final ResolvableFloat maxReach;
    private final ResolvableFloat minCreativeReach;
    private final ResolvableFloat maxCreativeReach;
    private final ResolvableFloat hitboxMargin;
    private final ResolvableFloat mobFactor;

    /**
     * Creates the component. Each value may be {@code null} to keep the vanilla default.
     *
     * @param minReach         the minimum attack distance in survival
     * @param maxReach         the maximum attack distance in survival
     * @param minCreativeReach the minimum attack distance in creative
     * @param maxCreativeReach the maximum attack distance in creative
     * @param hitboxMargin     the margin added to the target's hitbox
     * @param mobFactor        the multiplier applied to the reach when a mob uses the item
     */
    public AttackRangeComponent(
            @Nullable ResolvableFloat minReach,
            @Nullable ResolvableFloat maxReach,
            @Nullable ResolvableFloat minCreativeReach,
            @Nullable ResolvableFloat maxCreativeReach,
            @Nullable ResolvableFloat hitboxMargin,
            @Nullable ResolvableFloat mobFactor) {
        this.minReach = minReach;
        this.maxReach = maxReach;
        this.minCreativeReach = minCreativeReach;
        this.maxCreativeReach = maxCreativeReach;
        this.hitboxMargin = hitboxMargin;
        this.mobFactor = mobFactor;
    }

    /**
     * Returns the minimum attack distance in survival.
     *
     * @return the minimum reach, or {@code null} for the default
     */
    public ResolvableFloat getMinReach() {
        return this.minReach;
    }

    /**
     * Returns the maximum attack distance in survival.
     *
     * @return the maximum reach, or {@code null} for the default
     */
    public ResolvableFloat getMaxReach() {
        return this.maxReach;
    }

    /**
     * Returns the minimum attack distance in creative.
     *
     * @return the minimum creative reach, or {@code null} for the default
     */
    public ResolvableFloat getMinCreativeReach() {
        return this.minCreativeReach;
    }

    /**
     * Returns the maximum attack distance in creative.
     *
     * @return the maximum creative reach, or {@code null} for the default
     */
    public ResolvableFloat getMaxCreativeReach() {
        return this.maxCreativeReach;
    }

    /**
     * Returns the margin added to the target's hitbox.
     *
     * @return the hitbox margin, or {@code null} for the default
     */
    public ResolvableFloat getHitboxMargin() {
        return this.hitboxMargin;
    }

    /**
     * Returns the reach multiplier used when a mob attacks with the item.
     *
     * @return the mob factor, or {@code null} for the default
     */
    public ResolvableFloat getMobFactor() {
        return this.mobFactor;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        AttackRange.Builder builder = AttackRange.attackRange();

        Resolvable.applyResolvable(context, this.minReach, builder::minReach);
        Resolvable.applyResolvable(context, this.maxReach, builder::maxReach);
        Resolvable.applyResolvable(context, this.minCreativeReach, builder::minCreativeReach);
        Resolvable.applyResolvable(context, this.maxCreativeReach, builder::maxCreativeReach);
        Resolvable.applyResolvable(context, this.hitboxMargin, builder::hitboxMargin);
        Resolvable.applyResolvable(context, this.mobFactor, builder::mobFactor);

        itemStack.setData(
                DataComponentTypes.ATTACK_RANGE,
                builder.build()
        );
    }

    @Override
    public @NotNull Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        putIfNotDefault(map, "min-reach", this.minReach, 0f);
        putIfNotDefault(map, "max-reach", this.maxReach, 3f);
        putIfNotDefault(map, "min-creative-reach", this.minCreativeReach, 0f);
        putIfNotDefault(map, "max-creative-reach", this.maxCreativeReach, 5f);
        putIfNotDefault(map, "hitbox-margin", this.hitboxMargin, 0.3f);
        putIfNotDefault(map, "mob-factor", this.mobFactor, 1f);
        return map;
    }

    private static void putIfNotDefault(@NotNull Map<String, Object> map, @NotNull String key, @Nullable ResolvableFloat value, float defaultValue) {
        if (value == null) return;
        Object serialized = value.serialize();
        if (!Objects.equals(serialized, defaultValue)) map.put(key, serialized);
    }
}