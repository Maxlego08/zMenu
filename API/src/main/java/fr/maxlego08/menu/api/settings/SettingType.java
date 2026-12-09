package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.NotNull;

/**
 * How the values of a kind of {@link Setting} are read from a file, written back, typed by a player and shown.
 * The built-in types are in {@link SettingTypes}; addons implement this interface for their own.
 * <p>
 * Implementations are stateless or immutable, and return immutable values.
 *
 * @param <T> the type of the values
 */
public interface SettingType<T> {

    /**
     * Returns the id of the type.
     *
     * @return a short name of the type, for messages and debugging ({@code integer}, {@code enum}, {@code list})
     */
    @NotNull
    String id();

    /**
     * Reads a value as a YAML file gives it (a {@code Boolean}, a {@code Number}, a {@code String}, a {@code List}…).
     *
     * @param raw the value found in the file, never null
     * @return the value, or why it cannot be read
     */
    @NotNull
    SettingResult<T> read(@NotNull Object raw);

    /**
     * Converts a value for a YAML file.
     *
     * @param value the value
     * @return the value as it is written in a YAML file; {@link #read} of it gives the same value back
     */
    @NotNull
    Object write(@NotNull T value);

    /**
     * Reads a value typed by a player or given to a command.
     *
     * @param text the text
     * @return the value, or why the text is not one
     */
    @NotNull
    SettingResult<T> parse(@NotNull String text);

    /**
     * Formats a value as text.
     *
     * @param value the value
     * @return the value as text; {@link #parse} of it gives the same value back
     */
    @NotNull
    String format(@NotNull T value);
}
