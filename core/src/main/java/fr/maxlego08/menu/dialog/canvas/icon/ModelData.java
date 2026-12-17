package fr.maxlego08.menu.dialog.canvas.icon;

import org.bukkit.Color;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The {@code custom_model_data} of an item, as its item definition reads it: {@code range_dispatch} on its
 * floats, {@code condition} on its flags, {@code select} on its strings and tints on its colors.
 * <p>
 * Written in a glyph reference after the item, in brackets: {@code minecraft-item:stick[cmd=10000]} for one float,
 * else {@code [floats=1,2.5;flags=true,false;strings=red;colors=16711680]}.
 *
 * @param floats  The floats.
 * @param flags   The flags.
 * @param strings The strings.
 * @param colors  The colors, as {@code 0xRRGGBB}.
 */
public record ModelData(@NotNull List<Float> floats, @NotNull List<Boolean> flags, @NotNull List<String> strings, @NotNull List<Integer> colors) {

    /**
     * No data: every dispatch takes the value an item without the component gets.
     */
    public static final ModelData NONE = new ModelData(List.of(), List.of(), List.of(), List.of());

    public ModelData {
        floats = List.copyOf(floats);
        flags = List.copyOf(flags);
        strings = List.copyOf(strings);
        colors = List.copyOf(colors);
    }

    /**
     * @param value The only float.
     * @return Data holding one float, as ItemsAdder and Nexo give their items.
     */
    public static @NotNull ModelData ofFloat(float value) {
        return new ModelData(List.of(value), List.of(), List.of(), List.of());
    }

    /**
     * @param stack An item.
     * @return Its {@code custom_model_data}, or {@link #NONE}.
     */
    public static @NotNull ModelData of(@NotNull ItemStack stack) {
        if (!stack.hasItemMeta()) return NONE;
        ItemMeta meta = stack.getItemMeta();
        if (!meta.hasCustomModelDataComponent()) return NONE;
        CustomModelDataComponent data = meta.getCustomModelDataComponent();
        List<Integer> colors = new ArrayList<>(data.getColors().size());
        for (Color color : data.getColors()) colors.add(color.asRGB());
        return new ModelData(data.getFloats(), data.getFlags(), data.getStrings(), colors);
    }

    /**
     * @return True when there is no data.
     */
    public boolean isEmpty() {
        return this.floats.isEmpty() && this.flags.isEmpty() && this.strings.isEmpty() && this.colors.isEmpty();
    }

    /**
     * @param index An index of a dispatch.
     * @return The float at that index, 0 when there is none.
     */
    public float floatAt(int index) {
        return index >= 0 && index < this.floats.size() ? this.floats.get(index) : 0;
    }

    /**
     * @param index An index of a dispatch.
     * @return The flag at that index, false when there is none.
     */
    public boolean flagAt(int index) {
        return index >= 0 && index < this.flags.size() && this.flags.get(index);
    }

    /**
     * @param index An index of a dispatch.
     * @return The string at that index, or null.
     */
    public @Nullable String stringAt(int index) {
        return index >= 0 && index < this.strings.size() ? this.strings.get(index) : null;
    }

    /**
     * @param index An index of a tint.
     * @return The color at that index, or null.
     */
    public @Nullable Integer colorAt(int index) {
        return index >= 0 && index < this.colors.size() ? this.colors.get(index) : null;
    }

    /**
     * @return The bracket part of a glyph reference, empty when there is no data.
     */
    public @NotNull String suffix() {
        if (this.isEmpty()) return "";
        if (this.floats.size() == 1 && this.flags.isEmpty() && this.strings.isEmpty() && this.colors.isEmpty()) {
            return "[cmd=" + number(this.floats.getFirst()) + "]";
        }
        List<String> parts = new ArrayList<>(4);
        if (!this.floats.isEmpty()) parts.add("floats=" + String.join(",", this.floats.stream().map(ModelData::number).toList()));
        if (!this.flags.isEmpty()) parts.add("flags=" + String.join(",", this.flags.stream().map(String::valueOf).toList()));
        if (!this.strings.isEmpty()) parts.add("strings=" + String.join(",", this.strings));
        if (!this.colors.isEmpty()) parts.add("colors=" + String.join(",", this.colors.stream().map(String::valueOf).toList()));
        return "[" + String.join(";", parts) + "]";
    }

    private static @NotNull String number(float value) {
        return value == Math.rint(value) && Math.abs(value) < 1e9 ? Long.toString((long) value) : Float.toString(value);
    }

    /**
     * Splits a glyph path into its item and its data.
     *
     * @param path A path such as {@code stick[cmd=10000]} or {@code nexo:ruby}.
     * @return The item and its data, or an empty result if the brackets cannot be read.
     */
    public static @NotNull Optional<Parsed> parse(@NotNull String path) {
        int open = path.indexOf('[');
        if (open < 0) return Optional.of(new Parsed(path, NONE));
        if (!path.endsWith("]") || open == 0) return Optional.empty();
        String body = path.substring(open + 1, path.length() - 1);
        List<Float> floats = new ArrayList<>();
        List<Boolean> flags = new ArrayList<>();
        List<String> strings = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        try {
            for (String part : body.split(";")) {
                int equals = part.indexOf('=');
                if (equals <= 0) return Optional.empty();
                String name = part.substring(0, equals).trim().toLowerCase(Locale.ROOT);
                String[] values = part.substring(equals + 1).split(",");
                for (String raw : values) {
                    String value = raw.trim();
                    switch (name) {
                        case "cmd", "floats" -> floats.add(Float.parseFloat(value));
                        case "flags" -> {
                            if (!value.equals("true") && !value.equals("false")) return Optional.empty();
                            flags.add(Boolean.parseBoolean(value));
                        }
                        case "strings" -> strings.add(value);
                        case "colors" -> colors.add(Integer.parseInt(value) & 0xFFFFFF);
                        default -> {
                            return Optional.empty();
                        }
                    }
                }
            }
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
        return Optional.of(new Parsed(path.substring(0, open), new ModelData(floats, flags, strings, colors)));
    }

    /**
     * A glyph path split in two.
     *
     * @param item The item, such as {@code stick}.
     * @param data Its data.
     */
    public record Parsed(@NotNull String item, @NotNull ModelData data) {
    }
}
