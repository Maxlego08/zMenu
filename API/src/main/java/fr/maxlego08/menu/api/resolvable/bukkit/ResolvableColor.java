package fr.maxlego08.menu.api.resolvable.bukkit;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.bukkit.Color;
import org.bukkit.DyeColor;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * A color in any form {@link #parseColor} reads, or a placeholder expression rendered and parsed at each build.
 */
public final class ResolvableColor extends ParsableResolvable<Color> {

    private ResolvableColor(@Nullable Color resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Reads a configured value: a fixed color when {@link #parseColor} reads it, an expression when it is another
     * non-blank string.
     *
     * @param raw the configured value, may be null
     * @return the resolvable, or null when the value is null or neither a color nor a string
     */
    @Nullable
    @Contract("null -> null")
    public static ResolvableColor of(@Nullable Object raw) {
        if (raw == null) {
            return null;
        }

        Color color = parseColor(raw);
        if (color != null) {
            return new ResolvableColor(color, null);
        }

        if (raw instanceof String expression && !expression.isBlank()) {
            return new ResolvableColor(null, expression);
        }

        return null;
    }

    /**
     * Same as {@link #of(Object)}.
     *
     * @param raw the configured value, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null")
    public static ResolvableColor autoOrNull(@Nullable Object raw) {
        return of(raw);
    }

    /**
     * Creates a resolvable holding a fixed color.
     *
     * @param color the color
     * @return the resolvable
     */
    public static @NotNull ResolvableColor of(@NotNull Color color) {
        return new ResolvableColor(color, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, parsed with {@link #parseColor} at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvableColor ofExpression(@NotNull String expression) {
        return new ResolvableColor(null, expression);
    }

    @Override
    protected @Nullable Color parse(@NotNull String value) {
        return parseColor(value);
    }

    /**
     * Writes the color as {@code #RRGGBB}, or {@code #AARRGGBB} when it is not opaque, the hex forms {@link #parseColor} reads.
     */
    @Override
    protected @NotNull Object serializeValue(@NotNull Color value) {
        return toHex(value);
    }

    static @NotNull String toHex(@NotNull Color color) {
        if (color.getAlpha() == 0xFF) {
            return String.format("#%06X", color.asRGB());
        }
        return String.format("#%08X", color.asARGB());
    }

    /**
     * Parses a color from a hex string ({@code #RRGGBB}, {@code #AARRGGBB}, {@code 0x...}), a {@code r, g, b[, a]} string,
     * a dye color name, an RGB integer, an array of 3 or 4 components between 0 and 1, or a list of 3 or 4 components
     * ({@code r, g, b[, a]}): between 0 and 255 when one of them is above 1, else between 0 and 1.
     *
     * @param obj the raw value
     * @return the color, or {@code null} when the value is not a color
     */
    @Nullable
    public static Color parseColor(@NotNull Object obj) {
        switch (obj) {
            case Float[] floatsArray when (floatsArray.length == 3 || floatsArray.length == 4) -> {
                return getColor(floatsArray[0] * 255, floatsArray[1] * 255, floatsArray[2] * 255, floatsArray.length == 3, floatsArray.length == 4 ? floatsArray[3] * 255 : 0);
            }
            case Double[] doublesArray when (doublesArray.length == 3 || doublesArray.length == 4) -> {
                return getColor(doublesArray[0] * 255, doublesArray[1] * 255, doublesArray[2] * 255, doublesArray.length == 3, doublesArray.length == 4 ? doublesArray[3] * 255 : 0);
            }
            case List<?> list when (list.size() == 3 || list.size() == 4) -> {
                try {
                    double scale = 255;
                    for (Object component : list) {
                        if (((Number) component).doubleValue() > 1) scale = 1;
                    }
                    int r = (int) Math.round(((Number) list.get(0)).doubleValue() * scale);
                    int g = (int) Math.round(((Number) list.get(1)).doubleValue() * scale);
                    int b = (int) Math.round(((Number) list.get(2)).doubleValue() * scale);

                    if (list.size() == 3) {
                        return Color.fromRGB(r, g, b);
                    } else {
                        int a = (int) Math.round(((Number) list.get(3)).doubleValue() * scale);
                        return Color.fromARGB(a, r, g, b);
                    }
                } catch (Exception ignored) {
                }
            }
            default -> {
            }
        }

        if (obj instanceof Number number) {
            int rgb = number.intValue();
            return Color.fromRGB(rgb);
        }

        if (obj instanceof String str) {
            String trimmed = str.trim();

            Color delimited = parseDelimited(trimmed);
            if (delimited != null) {
                return delimited;
            }

            DyeColor dyeColor = parseDyeColor(trimmed);
            if (dyeColor != null) {
                return dyeColor.getColor();
            }

            try {
                String cleaned = trimmed
                        .replace("#", "")
                        .replace("0x", "")
                        .replace("0X", "");

                int rgb = Integer.parseInt(cleaned, 16);

                if (cleaned.length() == 8) {
                    return Color.fromARGB(
                            (rgb >> 24) & 0xFF,
                            (rgb >> 16) & 0xFF,
                            (rgb >> 8) & 0xFF,
                            rgb & 0xFF
                    );
                } else if (cleaned.length() == 6) {
                    return Color.fromRGB(rgb);
                }
            } catch (NumberFormatException ignored) {
            }
        }

        return null;
    }

    @Nullable
    private static Color parseDelimited(@NotNull String value) {
        if (!value.contains(",")) {
            return null;
        }

        String[] parts = value.split("\\s*,\\s*");
        if (parts.length != 3 && parts.length != 4) {
            return null;
        }

        try {
            int r = clamp(parseComponent(parts[0]));
            int g = clamp(parseComponent(parts[1]));
            int b = clamp(parseComponent(parts[2]));

            if (parts.length == 3) {
                return Color.fromRGB(r, g, b);
            }

            int a = clamp(parseComponent(parts[3]));
            return Color.fromARGB(a, r, g, b);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    @Nullable
    private static DyeColor parseDyeColor(@NotNull String value) {
        String name = value.startsWith("minecraft:") ? value.substring("minecraft:".length()) : value;
        try {
            return DyeColor.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static int parseComponent(@NotNull String raw) {
        return (int) Math.round(Double.parseDouble(raw.trim()));
    }

    private static int clamp(int value) {
        return Math.clamp(value, 0, 255);
    }

    @NotNull
    private static Color getColor(double v, double v2, double v3, boolean b2, double v4) {
        int r = clamp((int) (v));
        int g = clamp((int) (v2));
        int b = clamp((int) (v3));

        if (b2) {
            return Color.fromRGB(r, g, b);
        } else {
            int a = clamp((int) (v4));
            return Color.fromARGB(a, r, g, b);
        }
    }
}
