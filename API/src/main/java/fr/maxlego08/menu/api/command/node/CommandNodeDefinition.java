package fr.maxlego08.menu.api.command.node;

import fr.maxlego08.menu.api.command.argument.CommandArgumentType;
import org.bukkit.configuration.MemoryConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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

    /**
     * Creates a node; the lists are copied.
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
     * @throws IllegalArgumentException if a required argument comes after an optional one
     */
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

    /**
     * Starts a command from code:
     * <pre>{@code
     * CommandNodeDefinition shop = CommandNodeDefinition.builder("shop")
     *         .permission("myaddon.shop")
     *         .sender(CommandSenderType.PLAYER)
     *         .argument("category", argumentTypes.getOrThrow(ZMenuKeys.parse("word")))
     *         .switchFlag("silent", "s")
     *         .opens("shop")
     *         .build();
     * menuPlugin.getCommandManager().register(this, shop);
     * }</pre>
     *
     * @param name the literal typed to reach the node
     * @return a builder
     */
    @NotNull
    public static Builder builder(@NotNull String name) {
        return new Builder(name);
    }

    /**
     * Builds a {@link CommandNodeDefinition}; see {@link #builder(String)}.
     */
    public static final class Builder {

        private final String name;
        private final List<String> aliases = new ArrayList<>();
        private final List<CommandArgumentDefinition> arguments = new ArrayList<>();
        private final List<CommandFlagDefinition> flags = new ArrayList<>();
        private final List<CommandNodeDefinition> subCommands = new ArrayList<>();
        private String description;
        private String permission;
        private String denyMessage;
        private CommandSenderType sender = CommandSenderType.ANY;
        private CommandExecution executes;
        private String usage;

        private Builder(@NotNull String name) {
            this.name = Objects.requireNonNull(name, "name");
        }

        /**
         * Adds aliases.
         *
         * @param aliases other literals for the node
         * @return this builder
         */
        @NotNull
        public Builder alias(@NotNull String... aliases) {
            this.aliases.addAll(List.of(aliases));
            return this;
        }

        /**
         * Sets the description of a root command.
         *
         * @param description the description, or {@code null}
         * @return this builder
         */
        @NotNull
        public Builder description(@Nullable String description) {
            this.description = description;
            return this;
        }

        /**
         * Sets the permission, hiding the node from senders without it.
         *
         * @param permission the permission; a sender without it does not see the node
         * @return this builder
         */
        @NotNull
        public Builder permission(@Nullable String permission) {
            this.permission = permission;
            this.denyMessage = null;
            return this;
        }

        /**
         * Sets the permission and the message sent to senders without it.
         *
         * @param permission  the permission
         * @param denyMessage the message sent to a sender without it; the node stays visible
         * @return this builder
         */
        @NotNull
        public Builder permission(@NotNull String permission, @NotNull String denyMessage) {
            this.permission = permission;
            this.denyMessage = denyMessage;
            return this;
        }

        /**
         * Sets who may run the node; {@link CommandSenderType#ANY} by default.
         *
         * @param sender the sender type
         * @return this builder
         */
        @NotNull
        public Builder sender(@NotNull CommandSenderType sender) {
            this.sender = sender;
            return this;
        }

        /**
         * Adds a positional argument.
         *
         * @param argument the argument
         * @return this builder
         */
        @NotNull
        public Builder argument(@NotNull CommandArgumentDefinition argument) {
            this.arguments.add(argument);
            return this;
        }

        /**
         * Adds a required argument without options.
         *
         * @param name the argument name, also its placeholder
         * @param type the argument type
         * @return this builder
         */
        @NotNull
        public Builder argument(@NotNull String name, @NotNull CommandArgumentType type) {
            return this.argument(new CommandArgumentDefinition(name, type, new MemoryConfiguration(), false, null, Map.of()));
        }

        /**
         * Adds an optional argument without options.
         *
         * @param name         the argument name, also its placeholder
         * @param type         the argument type
         * @param defaultValue the placeholder value when it is left out, or {@code null}
         * @return this builder
         */
        @NotNull
        public Builder optionalArgument(@NotNull String name, @NotNull CommandArgumentType type, @Nullable String defaultValue) {
            return this.argument(new CommandArgumentDefinition(name, type, new MemoryConfiguration(), true, defaultValue, Map.of()));
        }

        /**
         * Adds a flag.
         *
         * @param flag the flag
         * @return this builder
         */
        @NotNull
        public Builder flag(@NotNull CommandFlagDefinition flag) {
            this.flags.add(flag);
            return this;
        }

        /**
         * Adds a switch flag: {@code true} when given, {@code false} otherwise.
         *
         * @param name    the flag name, also its placeholder
         * @param aliases other names of the flag
         * @return this builder
         */
        @NotNull
        public Builder switchFlag(@NotNull String name, @NotNull String... aliases) {
            return this.flag(new CommandFlagDefinition(name, List.of(aliases), null, new MemoryConfiguration(), null));
        }

        /**
         * Adds a flag taking a value of a type, without options.
         *
         * @param name         the flag name, also its placeholder
         * @param type         the type of its value
         * @param defaultValue the placeholder value when it is not given, or {@code null}
         * @return this builder
         */
        @NotNull
        public Builder valueFlag(@NotNull String name, @NotNull CommandArgumentType type, @Nullable String defaultValue) {
            return this.flag(new CommandFlagDefinition(name, List.of(), type, new MemoryConfiguration(), defaultValue));
        }

        /**
         * Sets what the node does, replacing any inventory set with {@link #opens}.
         *
         * @param executes the execution, or {@code null} for a node that only groups sub-commands
         * @return this builder
         */
        @NotNull
        public Builder executes(@Nullable CommandExecution executes) {
            this.executes = executes;
            return this;
        }

        /**
         * Opens an inventory when the node runs, keeping the actions and requirements already set.
         *
         * @param inventory the inventory name
         * @return this builder
         */
        @NotNull
        public Builder opens(@NotNull String inventory) {
            this.executes = this.executes == null
                    ? new CommandExecution(inventory, List.of(), List.of())
                    : new CommandExecution(inventory, this.executes.actions(), this.executes.requirements());
            return this;
        }

        /**
         * Sets the usage message replacing the generated one.
         *
         * @param usage the usage message, or {@code null}
         * @return this builder
         */
        @NotNull
        public Builder usage(@Nullable String usage) {
            this.usage = usage;
            return this;
        }

        /**
         * Adds a sub-command.
         *
         * @param subCommand the sub-command node
         * @return this builder
         */
        @NotNull
        public Builder subCommand(@NotNull CommandNodeDefinition subCommand) {
            this.subCommands.add(subCommand);
            return this;
        }

        /**
         * Builds the node.
         *
         * @return the node
         * @throws IllegalArgumentException if a required argument comes after an optional one
         */
        @NotNull
        public CommandNodeDefinition build() {
            return new CommandNodeDefinition(this.name, this.aliases, this.description, this.permission, this.denyMessage, this.sender,
                    this.arguments, this.flags, this.executes, this.usage, this.subCommands);
        }
    }
}
