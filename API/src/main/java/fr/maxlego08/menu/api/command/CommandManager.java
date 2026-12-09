package fr.maxlego08.menu.api.command;

import fr.maxlego08.menu.api.command.node.CommandNodeDefinition;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

/**
 * The commands of the {@code commands} folder and the ones addons register: each is a Brigadier command built from a
 * {@link CommandNodeDefinition}, reloaded with zMenu.
 */
public interface CommandManager {

    /**
     * Registers a command from code. It replaces a command of the same name, and is removed when its plugin's commands are.
     *
     * @param plugin     the plugin owning the command
     * @param definition the command
     * @return the registered command
     */
    @NotNull
    RegisteredCommand register(@NotNull Plugin plugin, @NotNull CommandNodeDefinition definition);

    /**
     * Returns the commands a plugin owns.
     *
     * @param plugin a plugin
     * @return the commands it owns
     */
    @NotNull
    Collection<RegisteredCommand> getCommands(@NotNull Plugin plugin);

    /**
     * Returns every registered command, of zMenu and of addons.
     *
     * @return every registered command
     */
    @NotNull
    Collection<RegisteredCommand> getCommands();

    /**
     * Finds a command by its name or one of its aliases.
     *
     * @param name a command name or alias
     * @return the command, if one has this name
     */
    @NotNull
    Optional<RegisteredCommand> getCommand(@NotNull String name);

    /**
     * Unregisters every command of a plugin.
     *
     * @param plugin the plugin
     */
    void unregisterCommands(@NotNull Plugin plugin);

    /**
     * Unregisters a command.
     *
     * @param command the command
     */
    void unregister(@NotNull RegisteredCommand command);

    /**
     * Loads zMenu's {@code commands} folder again, replacing zMenu's commands.
     */
    void loadCommands();

    /**
     * Loads the commands of a command file for a plugin.
     *
     * @param plugin the plugin owning the commands
     * @param file   the command file
     * @return the commands registered; an invalid command is logged and skipped
     */
    @NotNull
    Collection<RegisteredCommand> loadCommand(@NotNull Plugin plugin, @NotNull File file);

    /**
     * Reads a command again from its file.
     *
     * @param command the command
     * @return {@code false} if it has no file or its file no longer holds a valid command of this name
     */
    boolean reload(@NotNull RegisteredCommand command);

    /**
     * Stores the value of a command argument for a player, read by menus with {@link #getPlayerArgument(Player, String)}.
     *
     * @param player the player
     * @param key    the argument name
     * @param value  the value
     */
    void setPlayerArgument(@NotNull Player player, @NotNull String key, @NotNull String value);

    /**
     * Returns the value a player last gave to a command argument, see {@link #setPlayerArgument}.
     *
     * @param uuid the player uuid
     * @param key  the argument name
     * @return the last value given to this argument by the player
     */
    @NotNull
    Optional<String> getPlayerArgument(@NotNull UUID uuid, @NotNull String key);

    /**
     * Returns the value a player last gave to a command argument, see {@link #setPlayerArgument}.
     *
     * @param player the player
     * @param key    the argument name
     * @return the last value given to this argument by the player
     */
    @NotNull
    Optional<String> getPlayerArgument(@NotNull Player player, @NotNull String key);
}
