package fr.maxlego08.menu;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.command.Command;
import fr.maxlego08.menu.api.command.CommandArgumentValidator;
import fr.maxlego08.menu.api.command.CommandManager;
import fr.maxlego08.menu.api.config.Loader;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.command.yaml.YamlCommand;
import fr.maxlego08.menu.loader.CommandLoader;
import fr.maxlego08.menu.registry.ZRegistryManager;
import fr.maxlego08.menu.common.utils.ZUtils;
import fr.maxlego08.menu.zcore.logger.Logger;
import fr.maxlego08.menu.zcore.logger.Logger.LogType;
import fr.maxlego08.menu.zcore.utils.storage.Persist;
import fr.robie.paperdispatch.command.BaseCommand;
import fr.robie.paperdispatch.manager.ICommandManager;
import net.kyori.adventure.key.Key;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ZCommandManager extends ZUtils implements CommandManager {

    private final Map<String, List<Command>> commands = new HashMap<>();
    private final Map<Command, YamlCommand> registeredCommands = new HashMap<>();
    private final Map<UUID, Map<String, String>> playerArguments = new ConcurrentHashMap<>();
    private final ZMenuPlugin plugin;

    public ZCommandManager(ZMenuPlugin plugin) {
        super();
        this.plugin = plugin;
    }

    @Override
    public void registerCommand(Command command) {
        this.track(command);
        this.dispatchManager().flushRegistrations();
    }

    /**
     * Builds the Brigadier command of a YAML command and tracks it in paper-dispatch; nothing reaches the server until
     * {@link ICommandManager#flushRegistrations()}.
     */
    private void track(Command command) {

        List<Command> commands = this.commands.getOrDefault(command.plugin().getName(), new ArrayList<>());
        commands.add(command);
        this.commands.put(command.plugin().getName(), commands);

        ICommandManager<ZMenuPlugin> manager = this.dispatchManager();
        YamlCommand yamlCommand;
        try {
            yamlCommand = new YamlCommand(this.plugin, command);
        } catch (RuntimeException exception) {
            Logger.info("Unable to add the command /" + command.command() + ": " + exception.getMessage(), LogType.ERROR);
            return;
        }

        List<String> labels = new ArrayList<>(yamlCommand.getAliases());
        labels.addFirst(yamlCommand.getName());
        for (String label : labels) {
            BaseCommand<?> existing = manager.getCommand(command.plugin(), label);
            if (existing != null && !(existing instanceof YamlCommand)) {
                Logger.info("Unable to add the command /" + command.command() + ": /" + label + " is already a command of " + command.plugin().getName(), LogType.ERROR);
                return;
            }
        }

        manager.trackCommand(yamlCommand);
        this.registeredCommands.put(command, yamlCommand);

        if (Configuration.enableInformationMessage) {
            Logger.info("Command /" + command.command() + " successfully register.", LogType.SUCCESS);
        }
    }

    private ICommandManager<ZMenuPlugin> dispatchManager() {
        return this.plugin.getCommandDispatchManager();
    }

    @Override
    public Collection<Command> getCommands(Plugin plugin) {
        List<Command> commands = this.commands.getOrDefault(plugin.getName(), new ArrayList<>());
        return Collections.unmodifiableCollection(commands);
    }

    @Override
    public Collection<Command> getCommands() {
        List<Command> allCommands = new ArrayList<>();
        for (List<Command> commandList : this.commands.values()) {
            allCommands.addAll(commandList);
        }
        return allCommands;
    }

    @Override
    public void unregisterCommands(Plugin plugin) {

        List<Command> commands = this.commands.getOrDefault(plugin.getName(), new ArrayList<>());
        List<YamlCommand> toRemove = new ArrayList<>();
        for (Command command : commands) {
            YamlCommand yamlCommand = this.registeredCommands.remove(command);
            if (yamlCommand != null) toRemove.add(yamlCommand);
        }
        if (!toRemove.isEmpty()) {
            this.dispatchManager().unregisterCommands(toRemove);
        }

        this.commands.remove(plugin.getName());
    }

    @Override
    public void unregisterCommands(Command command) {
        Plugin plugin = command.plugin();
        List<Command> commands = this.commands.getOrDefault(plugin.getName(), new ArrayList<>());
        commands.remove(command);
        this.commands.put(plugin.getName(), commands);

        YamlCommand yamlCommand = this.registeredCommands.remove(command);
        if (yamlCommand != null) {
            this.dispatchManager().unregisterCommand(yamlCommand);
        }
    }

    /**
     * The Brigadier command registered for a YAML command.
     *
     * @param command the command
     * @return the Brigadier command, if the command is registered
     */
    public Optional<YamlCommand> getRegisteredCommand(Command command) {
        return Optional.ofNullable(this.registeredCommands.get(command));
    }

    @Override
    public void loadCommands() {

        this.unregisterCommands(this.plugin);
        this.playerArguments.clear();

        // Check if file exist
        File folder = new File(this.plugin.getDataFolder(), "commands");
        if (!folder.exists()) {
            folder.mkdir();
        }

        try (var files = Files.walk(Paths.get(folder.getPath()))) {
            files.skip(1).map(Path::toFile)
                    .filter(File::isFile)
                    .filter(e -> e.getName().endsWith(".yml"))
                    .forEach(file -> this.loadFile(this.plugin, file));
        } catch (IOException e) {
            Logger.error(e);
        }

        this.dispatchManager().flushRegistrations();
    }

    @Override
    public void loadCommand(Plugin plugin, File file) {
        this.loadFile(plugin, file);
        this.dispatchManager().flushRegistrations();
    }

    private void loadFile(Plugin plugin, File file) {

        Loader<Command> loader = new CommandLoader(plugin, this.plugin);
        YamlConfiguration configuration = YamlConfiguration.loadConfiguration(file);
        if (!configuration.contains("commands") || !configuration.isConfigurationSection("commands.")) {
            return;
        }

        for (String key : configuration.getConfigurationSection("commands.").getKeys(false)) {
            try {
                Command command = loader.load(configuration, "commands." + key + ".", file);
                this.track(command);
            } catch (InventoryException e) {
                Logger.error(e);
            }
        }
    }

    public void save(Persist persist) {

    }

    public void load(Persist persist) {
        this.loadCommands();
    }

    @Override
    public Optional<Command> getCommand(Menu inventory) {
        for (Command command : this.getCommands(inventory.getPlugin())) {
            if (command.inventory().equals(inventory)) {
                return Optional.of(command);
            }
        }
        return Optional.empty();
    }

    @Override
    public void setPlayerArgument(Player player, String key, String value) {

        this.playerArguments.computeIfAbsent(player.getUniqueId(), uuid -> new HashMap<>()).put(key, value);
    }

    public void removePlayerArguments(UUID uuid) {
        this.playerArguments.remove(uuid);
    }

    @Override
    public Optional<String> getPlayerArgument(UUID uuid, String key) {
        Map<String, String> arguments = this.playerArguments.getOrDefault(uuid, new HashMap<>());
        return Optional.ofNullable(arguments.getOrDefault(key, null));
    }

    @Override
    public Optional<String> getPlayerArgument(Player player, String key) {
        return this.getPlayerArgument(player.getUniqueId(), key);
    }

    @Override
    public Optional<Command> getCommand(String commandName) {
        for (Command command : this.getCommands()) {
            if (command.command().equalsIgnoreCase(commandName)) {
                return Optional.of(command);
            }
        }
        return Optional.empty();
    }

    @Override
    public boolean reload(Command command) {


        File file = command.file();

        if (!file.exists()) {
            return false;
        }

        this.unregisterCommands(command);
        String path = command.path();
        YamlConfiguration configuration = YamlConfiguration.loadConfiguration(file);

        Loader<Command> loader = new CommandLoader(this.plugin, this.plugin);
        try {
            Command newCommand = loader.load(configuration, path, file);
            this.registerCommand(newCommand);
        } catch (InventoryException e) {
            return false;
        }

        return true;
    }

    @Override
    public Optional<CommandArgumentValidator> getArgumentValidator(String argumentTypeName) {
        Key key = ZMenuKeys.tryParse(argumentTypeName);
        return key == null ? Optional.empty() : this.validators().registry(Registries.COMMAND_ARGUMENT_VALIDATOR).get(key);
    }

    private ZRegistryManager validators() {
        return this.plugin.getInventoryManager().getRegistries();
    }
}
