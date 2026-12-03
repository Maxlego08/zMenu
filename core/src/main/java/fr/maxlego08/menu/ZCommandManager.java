package fr.maxlego08.menu;

import fr.maxlego08.menu.api.command.CommandManager;
import fr.maxlego08.menu.api.command.RegisteredCommand;
import fr.maxlego08.menu.api.command.node.CommandNodeDefinition;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.command.yaml.LegacyCommandConverter;
import fr.maxlego08.menu.command.yaml.YamlCommandFactory;
import fr.maxlego08.menu.command.yaml.YamlCommandLoader;
import fr.maxlego08.menu.zcore.logger.Logger;
import fr.maxlego08.menu.zcore.logger.Logger.LogType;
import fr.robie.paperdispatch.command.BaseCommand;
import fr.robie.paperdispatch.manager.ICommandManager;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registers the commands of the {@code commands} folder, and the ones addons register, as reloadable paper-dispatch
 * commands in the manager of {@code /zm}.
 */
public class ZCommandManager implements CommandManager {

    private final Map<RegisteredCommand, BaseCommand<ZMenuPlugin>> commands = new LinkedHashMap<>();
    private final Map<UUID, Map<String, String>> playerArguments = new ConcurrentHashMap<>();
    private final ZMenuPlugin plugin;
    private final YamlCommandFactory factory;

    public ZCommandManager(ZMenuPlugin plugin) {
        this.plugin = plugin;
        this.factory = new YamlCommandFactory(plugin);
    }

    @Override
    public @NotNull RegisteredCommand register(@NotNull Plugin plugin, @NotNull CommandNodeDefinition definition) {
        RegisteredCommand command = new RegisteredCommand(plugin, definition, null);
        this.track(command);
        this.dispatchManager().flushRegistrations();
        return command;
    }

    /**
     * Builds the paper-dispatch command and tracks it, replacing a zMenu command of the same name; nothing reaches the
     * server until {@link ICommandManager#flushRegistrations()}.
     *
     * @return whether the command was tracked
     */
    private boolean track(RegisteredCommand command) {
        ICommandManager<ZMenuPlugin> manager = this.dispatchManager();
        BaseCommand<ZMenuPlugin> built;
        try {
            built = this.factory.create(command);
        } catch (RuntimeException exception) {
            Logger.info("Unable to add the command /" + command.name() + ": " + exception.getMessage(), LogType.ERROR);
            return false;
        }

        List<String> labels = new ArrayList<>(built.getAliases());
        labels.addFirst(built.getName());
        for (String label : labels) {
            BaseCommand<?> existing = manager.getCommand(this.plugin, label);
            if (existing == null) continue;
            Optional<RegisteredCommand> owner = this.owner(existing);
            if (owner.isEmpty()) {
                Logger.info("Unable to add the command /" + command.name() + ": /" + label + " is already a command of zMenu", LogType.ERROR);
                return false;
            }
            if (!owner.get().name().equals(command.name())) {
                Logger.info("Unable to add the command /" + command.name() + ": /" + label + " is already taken by the command /" + owner.get().name(), LogType.ERROR);
                return false;
            }
        }
        this.commands.keySet().removeIf(other -> other.name().equals(command.name()));

        manager.trackCommand(built);
        this.commands.put(command, built);

        if (Configuration.enableInformationMessage) {
            Logger.info("Command /" + command.name() + " successfully register.", LogType.SUCCESS);
        }
        return true;
    }

    private Optional<RegisteredCommand> owner(BaseCommand<?> built) {
        for (Map.Entry<RegisteredCommand, BaseCommand<ZMenuPlugin>> entry : this.commands.entrySet()) {
            if (entry.getValue() == built) return Optional.of(entry.getKey());
        }
        return Optional.empty();
    }

    private ICommandManager<ZMenuPlugin> dispatchManager() {
        return this.plugin.getCommandDispatchManager();
    }

    @Override
    public @NotNull Collection<RegisteredCommand> getCommands(@NotNull Plugin plugin) {
        return this.commands.keySet().stream().filter(command -> command.plugin().getName().equals(plugin.getName())).toList();
    }

    @Override
    public @NotNull Collection<RegisteredCommand> getCommands() {
        return List.copyOf(this.commands.keySet());
    }

    @Override
    public @NotNull Optional<RegisteredCommand> getCommand(@NotNull String name) {
        for (RegisteredCommand command : this.commands.keySet()) {
            if (command.name().equalsIgnoreCase(name) || command.definition().aliases().stream().anyMatch(name::equalsIgnoreCase)) {
                return Optional.of(command);
            }
        }
        return Optional.empty();
    }

    /**
     * @param command a registered command
     * @return its paper-dispatch command
     */
    public Optional<BaseCommand<ZMenuPlugin>> getBuiltCommand(@NotNull RegisteredCommand command) {
        return Optional.ofNullable(this.commands.get(command));
    }

    @Override
    public void unregisterCommands(@NotNull Plugin plugin) {
        List<BaseCommand<ZMenuPlugin>> toRemove = new ArrayList<>();
        this.commands.entrySet().removeIf(entry -> {
            if (!entry.getKey().plugin().getName().equals(plugin.getName())) return false;
            toRemove.add(entry.getValue());
            return true;
        });
        if (!toRemove.isEmpty()) this.dispatchManager().unregisterCommands(toRemove);
    }

    @Override
    public void unregister(@NotNull RegisteredCommand command) {
        BaseCommand<ZMenuPlugin> built = this.commands.remove(command);
        if (built != null) this.dispatchManager().unregisterCommand(built);
    }

    @Override
    public void loadCommands() {
        this.dispatchManager().batch(() -> {
            this.unregisterCommands(this.plugin);
            this.playerArguments.clear();

            File folder = new File(this.plugin.getDataFolder(), "commands");
            if (!folder.exists()) {
                folder.mkdir();
            }

            try (var files = Files.walk(folder.toPath())) {
                files.skip(1).map(Path::toFile)
                        .filter(File::isFile)
                        .filter(file -> file.getName().endsWith(".yml"))
                        .sorted()
                        .forEach(file -> this.loadFile(this.plugin, file));
            } catch (IOException exception) {
                Logger.error(exception);
            }

            this.dispatchManager().flushRegistrations();
        });
    }

    @Override
    public @NotNull Collection<RegisteredCommand> loadCommand(@NotNull Plugin plugin, @NotNull File file) {
        List<RegisteredCommand> loaded = new ArrayList<>();
        this.dispatchManager().batch(() -> {
            loaded.addAll(this.loadFile(plugin, file));
            this.dispatchManager().flushRegistrations();
        });
        return loaded;
    }

    /**
     * Reads a command file, rewriting it first when it is in the format used before zMenu 1.2.0.0; the previous file is
     * kept next to it as {@code <name>.yml.old}.
     */
    private YamlConfiguration read(File file) {
        YamlConfiguration configuration = YamlConfiguration.loadConfiguration(file);
        LegacyCommandConverter.Result result = LegacyCommandConverter.convert(configuration);
        if (!result.converted()) return configuration;

        try {
            File backup = new File(file.getParentFile(), file.getName() + ".old");
            for (int index = 1; backup.exists(); index++) {
                backup = new File(file.getParentFile(), file.getName() + ".old." + index);
            }
            Files.copy(file.toPath(), backup.toPath());
            configuration.save(file);
            Logger.info("The command file " + file.getPath() + " was converted to the format of zMenu 1.2.0.0; the previous file is "
                    + backup.getName() + ".", LogType.WARNING);
        } catch (IOException exception) {
            Logger.info("The command file " + file.getPath() + " is in the format used before zMenu 1.2.0.0 and could not be rewritten ("
                    + exception.getMessage() + "); it is converted in memory only.", LogType.WARNING);
        }
        for (String note : result.notes()) {
            Logger.info(file.getPath() + ": " + note, LogType.WARNING);
        }
        return configuration;
    }

    private List<RegisteredCommand> loadFile(Plugin plugin, File file) {
        YamlConfiguration configuration = this.read(file);
        ConfigurationSection section = configuration.getConfigurationSection("commands");
        if (section == null) return List.of();

        List<RegisteredCommand> loaded = new ArrayList<>();
        YamlCommandLoader loader = this.loader();
        for (String key : section.getKeys(false)) {
            try {
                RegisteredCommand command = new RegisteredCommand(plugin, loader.load(configuration, "commands." + key, file), file);
                if (this.track(command)) loaded.add(command);
            } catch (InventoryException exception) {
                Logger.info(exception.getMessage(), LogType.ERROR);
            }
        }
        return loaded;
    }

    private YamlCommandLoader loader() {
        return new YamlCommandLoader(this.plugin.getInventoryManager().getRegistries().registry(Registries.COMMAND_ARGUMENT_TYPE), this.plugin.getButtonManager());
    }

    @Override
    public boolean reload(@NotNull RegisteredCommand command) {
        File file = command.file();
        if (file == null || !file.exists()) return false;

        RegisteredCommand reloaded = this.find(command.plugin(), file, command.name());
        if (reloaded == null) return false;

        boolean[] tracked = new boolean[1];
        this.dispatchManager().batch(() -> {
            this.unregister(command);
            tracked[0] = this.track(reloaded);
            this.dispatchManager().flushRegistrations();
        });
        return tracked[0];
    }

    @Nullable
    private RegisteredCommand find(Plugin plugin, File file, String name) {
        YamlConfiguration configuration = this.read(file);
        ConfigurationSection section = configuration.getConfigurationSection("commands");
        if (section == null) return null;
        YamlCommandLoader loader = this.loader();
        for (String key : section.getKeys(false)) {
            try {
                CommandNodeDefinition definition = loader.load(configuration, "commands." + key, file);
                if (definition.name().equals(name)) return new RegisteredCommand(plugin, definition, file);
            } catch (InventoryException exception) {
                if (key.equalsIgnoreCase(name)) {
                    Logger.info(exception.getMessage(), LogType.ERROR);
                    return null;
                }
            }
        }
        return null;
    }

    @Override
    public void setPlayerArgument(@NotNull Player player, @NotNull String key, @NotNull String value) {
        this.playerArguments.computeIfAbsent(player.getUniqueId(), uuid -> new ConcurrentHashMap<>()).put(key, value);
    }

    public void removePlayerArguments(UUID uuid) {
        this.playerArguments.remove(uuid);
    }

    @Override
    public @NotNull Optional<String> getPlayerArgument(@NotNull UUID uuid, @NotNull String key) {
        return Optional.ofNullable(this.playerArguments.getOrDefault(uuid, new HashMap<>()).get(key));
    }

    @Override
    public @NotNull Optional<String> getPlayerArgument(@NotNull Player player, @NotNull String key) {
        return this.getPlayerArgument(player.getUniqueId(), key);
    }
}
