package fr.maxlego08.menu.api.command.node;

import fr.maxlego08.menu.api.command.argument.CommandArgumentType;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A flag of a command node ({@code --name}), given after the arguments in any order.
 *
 * @param name         the flag name, also its placeholder
 * @param aliases      other names of the flag
 * @param type         the type of its value, or {@code null} for a switch ({@code true} when given)
 * @param options      the flag's section, holding the type's own options
 * @param defaultValue the placeholder value when the flag is not given, or {@code null}
 * @param suggestions  suggested values with their hover tooltip (MiniMessage, empty for none), in order; empty to keep the
 *                     type's own suggestions. Always empty for a switch
 */
public record CommandFlagDefinition(@NotNull String name, @NotNull List<String> aliases, @Nullable CommandArgumentType type,
                                    @NotNull ConfigurationSection options, @Nullable String defaultValue,
                                    @NotNull Map<String, String> suggestions) {

    /**
     * Creates a flag; the aliases and suggestions are copied.
     *
     * @param name         the flag name, also its placeholder
     * @param aliases      other names of the flag
     * @param type         the type of its value, or {@code null} for a switch
     * @param options      the flag's section, holding the type's own options
     * @param defaultValue the placeholder value when the flag is not given, or {@code null}
     * @param suggestions  suggested values with their hover tooltip, in order
     * @throws IllegalArgumentException when a switch has suggestions
     */
    public CommandFlagDefinition {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(options, "options");
        aliases = List.copyOf(aliases);
        suggestions = Collections.unmodifiableMap(new LinkedHashMap<>(suggestions));
        if (type == null && !suggestions.isEmpty()) {
            throw new IllegalArgumentException("the switch flag '" + name + "' takes no value, so it cannot have suggestions");
        }
    }

    /**
     * A flag without suggestions of its own.
     *
     * @param name         the flag name, also its placeholder
     * @param aliases      other names of the flag
     * @param type         the type of its value, or {@code null} for a switch
     * @param options      the flag's section, holding the type's own options
     * @param defaultValue the placeholder value when the flag is not given, or {@code null}
     */
    public CommandFlagDefinition(@NotNull String name, @NotNull List<String> aliases, @Nullable CommandArgumentType type,
                                 @NotNull ConfigurationSection options, @Nullable String defaultValue) {
        this(name, aliases, type, options, defaultValue, Map.of());
    }

    /**
     * Whether this flag takes no value.
     *
     * @return whether this flag is a switch without value
     */
    public boolean isSwitch() {
        return this.type == null;
    }
}
