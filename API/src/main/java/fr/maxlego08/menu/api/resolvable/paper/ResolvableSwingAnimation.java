package fr.maxlego08.menu.api.resolvable.paper;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import io.papermc.paper.datacomponent.item.SwingAnimation;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The {@code swing_animation} item component; parts that are null or do not resolve keep Paper's defaults.
 */
public final class ResolvableSwingAnimation implements Resolvable<SwingAnimation> {
    private final ResolvableEnum<SwingAnimation.Animation> animation;
    private final ResolvableInt duration;

    /**
     * Creates the component.
     *
     * @param animation the animation type
     * @param duration  the animation duration, in ticks
     */
    public ResolvableSwingAnimation(ResolvableEnum<SwingAnimation.Animation> animation, ResolvableInt duration) {
        this.animation = animation;
        this.duration = duration;
    }

    @Override
    public @Nullable SwingAnimation resolve(@NotNull BuildContext context) {
        SwingAnimation.Builder builder = SwingAnimation.swingAnimation();

        Resolvable.applyResolvable(context, this.animation, builder::type);
        Resolvable.applyResolvable(context, this.duration, builder::duration);

        return builder.build();
    }

    @Override
    public @NotNull Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        if (this.animation != null) map.put("type", this.animation.serialize());
        if (this.duration != null) map.put("duration", this.duration.serialize());
        return map;
    }
}
