package fr.maxlego08.menu.api.command;

import fr.maxlego08.menu.api.command.node.CommandNodeDefinition;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.Objects;

/**
 * A command registered by the {@link CommandManager}: a command file's command, or one an addon registered from code.
 *
 * @param plugin     the plugin owning the command
 * @param definition the command
 * @param file       the command file it was read from, or {@code null} for a command registered from code
 */
public record RegisteredCommand(@NotNull Plugin plugin, @NotNull CommandNodeDefinition definition, @Nullable File file) {

    /**
     * Creates a registered command.
     *
     * @param plugin     the plugin owning the command
     * @param definition the command
     * @param file       the command file it was read from, or {@code null} for a command registered from code
     */
    public RegisteredCommand {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(definition, "definition");
    }

    /**
     * Returns the name of the command's root node.
     *
     * @return the command name
     */
    @NotNull
    public String name() {
        return this.definition.name();
    }
}
