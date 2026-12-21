package fr.maxlego08.menu.api.dialog.canvas;

import fr.maxlego08.menu.api.exception.DialogException;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.regex.Pattern;

/**
 * Checks shared by the canvas element loaders, with the error messages of the built-in elements.
 */
public final class CanvasSections {

    private static final Pattern TEXTURE = Pattern.compile("[a-z0-9_./-]+");

    private CanvasSections() {
    }

    /**
     * Fails when the section of an element holds a key it does not accept.
     *
     * @param section The section of the element.
     * @param allowed The keys it accepts.
     * @param name    The element name.
     * @param source  Where it is read from.
     * @throws DialogException If the section has another key.
     */
    public static void rejectUnknownKeys(@NotNull ConfigurationSection section, @NotNull Set<String> allowed, @NotNull String name, @NotNull String source) {
        for (String key : section.getKeys(false)) {
            if (!allowed.contains(key)) {
                throw new DialogException("The canvas element " + name + " of " + source + " has the unknown key " + key + ", allowed: " + String.join(", ", allowed));
            }
        }
    }

    /**
     * Reads a whole number the element needs.
     *
     * @param section The section of the element.
     * @param key     The key.
     * @param name    The element name.
     * @param source  Where it is read from.
     * @return The whole number.
     * @throws DialogException If the key does not hold a whole number.
     */
    public static int requireInt(@NotNull ConfigurationSection section, @NotNull String key, @NotNull String name, @NotNull String source) {
        if (!section.isInt(key)) throw new DialogException("The canvas element " + name + " of " + source + " needs a whole number " + key);
        return section.getInt(key);
    }

    /**
     * Reads a text the element needs.
     *
     * @param section The section of the element.
     * @param key     The key.
     * @param name    The element name.
     * @param source  Where it is read from.
     * @return The text.
     * @throws DialogException If the key is missing or blank.
     */
    public static @NotNull String requireString(@NotNull ConfigurationSection section, @NotNull String key, @NotNull String name, @NotNull String source) {
        String value = section.getString(key);
        if (value == null || value.isBlank()) throw new DialogException("The canvas element " + name + " of " + source + " needs " + key);
        return value;
    }

    /**
     * Checks a texture of {@code resource-pack/textures}, written with or without {@code zmenu:}.
     *
     * @param value The texture.
     * @return The texture without {@code zmenu:}.
     * @throws IllegalArgumentException If it is not a texture path.
     */
    public static @NotNull String texture(@NotNull String value) {
        String texture = value.startsWith("zmenu:") ? value.substring("zmenu:".length()) : value;
        if (!TEXTURE.matcher(texture).matches() || texture.contains("..")) {
            throw new IllegalArgumentException("must be a texture of resource-pack/textures, in lowercase letters, digits, _, -, . and /");
        }
        return texture;
    }

    /**
     * Creates the error of an element, naming the element and where it is read from.
     *
     * @param name    The element name.
     * @param source  Where it is read from.
     * @param message What is wrong, such as {@code needs a key}.
     * @return The error to throw.
     */
    public static @NotNull DialogException error(@NotNull String name, @NotNull String source, @NotNull String message) {
        return new DialogException("The canvas element " + name + " of " + source + " " + message);
    }
}
