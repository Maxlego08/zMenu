package fr.maxlego08.menu.api.command.node;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

/**
 * A YAML command, or one of its sub-commands: every node has the same keys.
 *
 * @param name        the literal typed to reach this node
 * @param aliases     other literals for it
 * @param description the description of a root command, or {@code null}
 * @param permission  the permission needed, or {@code null}
 * @param denyMessage the message sent to a sender without the permission, or {@code null} to hide the node from them
 * @param sender      who may run the node
 * @param arguments   its positional arguments, required ones first
 * @param flags       its flags
 * @param executes    what it does, or {@code null} for a node that only groups sub-commands
 * @param usage       the usage message replacing the generated one, or {@code null}
 * @param subCommands its sub-commands
 */
public record CommandNodeDefinition(@NotNull String name, @NotNull List<String> aliases, @Nullable String description,
                                    @Nullable String permission, @Nullable String denyMessage, @NotNull CommandSenderType sender,
                                    @NotNull List<CommandArgumentDefinition> arguments, @NotNull List<CommandFlagDefinition> flags,
                                    @Nullable CommandExecution executes, @Nullable String usage,
                                    @NotNull List<CommandNodeDefinition> subCommands) {

    public CommandNodeDefinition {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(sender, "sender");
        aliases = List.copyOf(aliases);
        arguments = List.copyOf(arguments);
        flags = List.copyOf(flags);
        subCommands = List.copyOf(subCommands);
        boolean optionalSeen = false;
        for (CommandArgumentDefinition argument : arguments) {
            if (optionalSeen && !argument.optional()) {
                throw new IllegalArgumentException("required argument '" + argument.name() + "' comes after an optional one");
            }
            optionalSeen |= argument.optional();
        }
    }
}
