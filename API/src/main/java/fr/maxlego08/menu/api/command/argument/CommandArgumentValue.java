package fr.maxlego08.menu.api.command.argument;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The value of a parsed command argument.
 *
 * @param value the typed value ({@link org.bukkit.entity.Player}, {@link Integer}, {@link org.bukkit.Location}...)
 * @param text  the value as text, used for the argument's placeholder
 */
public record CommandArgumentValue(@Nullable Object value, @NotNull String text) {

    /**
     * Creates a value for a text argument.
     *
     * @param text a text value
     * @return a value whose typed value is the text itself
     */
    @NotNull
    public static CommandArgumentValue of(@NotNull String text) {
        return new CommandArgumentValue(text, text);
    }
}
