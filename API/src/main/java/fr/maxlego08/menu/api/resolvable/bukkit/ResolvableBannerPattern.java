package fr.maxlego08.menu.api.resolvable.bukkit;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.DyeColor;
import org.bukkit.block.banner.Pattern;
import org.bukkit.block.banner.PatternType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A banner pattern layer; resolves to null when the color or the pattern type does not resolve.
 */
public final class ResolvableBannerPattern implements Resolvable<Pattern> {

    private final ResolvableEnum<DyeColor> color;
    private final ResolvableRegistryEntry<PatternType> patternType;

    /**
     * Creates a pattern layer.
     *
     * @param color       the dye color
     * @param patternType the pattern type
     */
    public ResolvableBannerPattern(
            @NotNull ResolvableEnum<DyeColor> color,
            @NotNull ResolvableRegistryEntry<PatternType> patternType
    ) {
        this.color = color;
        this.patternType = patternType;
    }

    /**
     * Reads a pattern map: {@code color}, a dye color name, and {@code pattern}, a banner pattern registry key.
     *
     * @param map the configuration map
     * @return the pattern layer, or null when either entry is missing or not a string
     */
    @Nullable
    public static ResolvableBannerPattern fromMap(@NotNull Map<String, Object> map) {
        Object colorObj = map.get("color");
        Object patternObj = map.get("pattern");
        if (!(colorObj instanceof String colorStr) || !(patternObj instanceof String patternStr)) return null;

        ResolvableEnum<DyeColor> color = ResolvableEnum.auto(DyeColor.class, colorStr);
        ResolvableRegistryEntry<PatternType> patternTypeRegistry = ResolvableRegistry.auto(patternStr, RegistryKey.BANNER_PATTERN);

        return new ResolvableBannerPattern(color, patternTypeRegistry);
    }

    @Override
    public @Nullable Pattern resolve(@NotNull BuildContext context) {
        DyeColor color = this.color.resolve(context);
        PatternType patternType = this.patternType.resolve(context);
        if (color == null || patternType == null) return null;

        return new Pattern(color, patternType);
    }

    /**
     * Writes the pattern map {@link #fromMap} reads: {@code color} as the dye name and {@code pattern} as a registry key.
     */
    @Override
    public @NotNull Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("color", this.color.serialize());
        map.put("pattern", this.patternType.serialize());
        return map;
    }
}
