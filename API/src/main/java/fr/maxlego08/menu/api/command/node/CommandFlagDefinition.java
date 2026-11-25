package fr.maxlego08.menu.api.command.node;

import fr.maxlego08.menu.api.command.argument.CommandArgumentType;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

/**
 * A flag of a command node ({@code --name}), given after the arguments in any order.
 *
 * @param name         the flag name, also its placeholder
 * @param aliases      other names of the flag
 * @param type         the type of its value, or {@code null} for a switch ({@code true} when given)
 * @param options      the flag's section, holding the type's own options
 * @param defaultValue the placeholder value when the flag is not given, or {@code null}
 */
public record CommandFlagDefinition(@NotNull String name, @NotNull List<String> aliases, @Nullable CommandArgumentType type,
                                    @NotNull ConfigurationSection options, @Nullable String defaultValue) {

    public CommandFlagDefinition {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(options, "options");
        aliases = List.copyOf(aliases);
    }

    /**
     * @return whether this flag is a switch without value
     */
    public boolean isSwitch() {
        return this.type == null;
    }
}
