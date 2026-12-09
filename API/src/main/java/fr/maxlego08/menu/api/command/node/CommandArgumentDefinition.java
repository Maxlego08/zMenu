package fr.maxlego08.menu.api.command.node;

import fr.maxlego08.menu.api.command.argument.CommandArgumentType;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * A positional argument of a command node.
 *
 * @param name         the argument name, also its placeholder
 * @param type         the argument type
 * @param options      the argument's section, holding the type's own options
 * @param optional     whether the argument may be left out
 * @param defaultValue the placeholder value when an optional argument is left out, or {@code null}
 * @param suggestions  suggested values with their hover tooltip (MiniMessage, empty for none), in order; empty to keep the
 *                     type's own suggestions
 * @param executes     what runs when this argument is the last one given, before the node's own {@code executes}; its
 *                     inventory replaces the node's. {@code null} for none
 * @param mainExecutes whether the node's own {@code executes} also runs when this argument is the last one given
 */
public record CommandArgumentDefinition(@NotNull String name, @NotNull CommandArgumentType type, @NotNull ConfigurationSection options,
                                        boolean optional, @Nullable String defaultValue, @NotNull Map<String, String> suggestions,
                                        @Nullable CommandExecution executes, boolean mainExecutes) {

    /**
     * Creates an argument; the suggestions are copied.
     *
     * @param name         the argument name, also its placeholder
     * @param type         the argument type
     * @param options      the argument's section, holding the type's own options
     * @param optional     whether the argument may be left out
     * @param defaultValue the placeholder value when an optional argument is left out, or {@code null}
     * @param suggestions  suggested values with their hover tooltip, in order
     * @param executes     what runs when this argument is the last one given, or {@code null}
     * @param mainExecutes whether the node's own {@code executes} also runs when this argument is the last one given
     */
    public CommandArgumentDefinition {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(options, "options");
        suggestions = Collections.unmodifiableMap(new LinkedHashMap<>(suggestions));
    }

    /**
     * An argument without its own {@code executes}.
     *
     * @param name         the argument name, also its placeholder
     * @param type         the argument type
     * @param options      the argument's section, holding the type's own options
     * @param optional     whether the argument may be left out
     * @param defaultValue the placeholder value when an optional argument is left out, or {@code null}
     * @param suggestions  suggested values with their hover tooltip, in order
     */
    public CommandArgumentDefinition(@NotNull String name, @NotNull CommandArgumentType type, @NotNull ConfigurationSection options,
                                     boolean optional, @Nullable String defaultValue, @NotNull Map<String, String> suggestions) {
        this(name, type, options, optional, defaultValue, suggestions, null, true);
    }
}
