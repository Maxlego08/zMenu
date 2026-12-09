package fr.maxlego08.menu.api.resolvable.bukkit;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableBoolean;
import org.bukkit.FireworkEffect;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A firework effect; resolves to null when the shape is missing or does not resolve. The other parts are optional.
 */
public final class ResolvableFireworkEffect implements Resolvable<FireworkEffect> {

    private final @Nullable Resolvable<FireworkEffect.Type> shape;
    private final @Nullable ResolvableColor color;
    private final @Nullable ResolvableColor fadeColor;
    private final @Nullable ResolvableBoolean hasTrail;
    private final @Nullable ResolvableBoolean hasTwinkle;

    /**
     * Creates a firework effect.
     *
     * @param shape      the effect shape, required for the effect to resolve
     * @param color      the main color, or null
     * @param fadeColor  the fade color, or null
     * @param hasTrail   whether the effect has a trail, or null
     * @param hasTwinkle whether the effect twinkles, or null
     */
    public ResolvableFireworkEffect(
            @Nullable Resolvable<FireworkEffect.Type> shape,
            @Nullable ResolvableColor color,
            @Nullable ResolvableColor fadeColor,
            @Nullable ResolvableBoolean hasTrail,
            @Nullable ResolvableBoolean hasTwinkle
    ) {
        this.shape = shape;
        this.color = color;
        this.fadeColor = fadeColor;
        this.hasTrail = hasTrail;
        this.hasTwinkle = hasTwinkle;
    }

    @Override
    public @Nullable FireworkEffect resolve(@NotNull BuildContext context) {
        FireworkEffect.Builder builder = FireworkEffect.builder();

        if (this.shape != null) {
            FireworkEffect.Type resolved = this.shape.resolve(context);
            if (resolved == null) return null;
            builder.with(resolved);
        } else {
            return null;
        }

        Resolvable.applyResolvable(context, this.color, builder::withColor);

        Resolvable.applyResolvable(context, this.fadeColor, builder::withFade);

        Resolvable.applyResolvable(context, this.hasTrail, builder::trail);

        Resolvable.applyResolvable(context, this.hasTwinkle, builder::flicker);

        return builder.build();
    }

    @Override
    public @NotNull Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        if (this.shape != null) map.put("shape", this.shape.serialize());
        if (this.color != null) map.put("colors", this.color.serialize());
        if (this.fadeColor != null) map.put("fade-colors", this.fadeColor.serialize());
        if (this.hasTrail != null) map.put("has-trail", this.hasTrail.serialize());
        if (this.hasTwinkle != null) map.put("has-twinkle", this.hasTwinkle.serialize());
        return map;
    }
}
