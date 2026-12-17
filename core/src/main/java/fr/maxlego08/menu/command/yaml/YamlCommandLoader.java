package fr.maxlego08.menu.command.yaml;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.button.ButtonService;
import fr.maxlego08.menu.api.command.argument.CommandArgumentType;
import fr.maxlego08.menu.api.command.node.CommandArgumentDefinition;
import fr.maxlego08.menu.api.command.node.CommandExecution;
import fr.maxlego08.menu.api.command.node.CommandFlagDefinition;
import fr.maxlego08.menu.api.command.node.CommandNodeDefinition;
import fr.maxlego08.menu.api.command.node.CommandSenderType;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.registry.KeyedRegistry;
import fr.maxlego08.menu.api.requirement.Requirement;
import io.papermc.paper.command.brigadier.argument.CustomArgumentType;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Reads a command node of a command file into a {@link CommandNodeDefinition}. A key of the format used before zMenu
 * 1.2.0.0 fails the command with the key replacing it, and an unknown key fails it too, so a mistyped key is never
 * silently ignored.
 */
public final class YamlCommandLoader {

    private static final Set<String> NODE_KEYS = Set.of("name", "aliases", "description", "permission", "deny-message", "sender",
            "arguments", "flags", "executes", "usage", "sub-commands");
    private static final Set<String> EXECUTES_KEYS = Set.of("inventory", "actions", "requirements");

    private static final Map<String, String> OLD_NODE_KEYS = Map.of(
            "command", "name",
            "console-can-use", "sender: any (or player, console)",
            "inventory", "executes.inventory",
            "actions", "executes.actions",
            "actions-requirements", "executes.requirements"
    );
    private static final Map<String, String> OLD_ARGUMENT_KEYS = Map.of(
            "is-required", "optional (the opposite: arguments are now required by default)",
            "isRequired", "optional (the opposite: arguments are now required by default)",
            "default-value", "default",
            "defaultValue", "default",
            "auto-completion", "suggestions",
            "perform-main-action", "main-executes",
            "performMainAction", "main-executes",
            "inventory", "executes.inventory",
            "actions", "executes.actions"
    );
    private static final Map<String, String> OLD_ARGUMENT_TYPES = Map.of(
            "online-player", "player",
            "int", "integer",
            "boolean", "bool",
            "entity-type", "resource with registry: entity-type",
            "material", "item",
            "block", "resource with registry: block"
    );

    private final KeyedRegistry<CommandArgumentType> argumentTypes;
    private final ButtonService buttonService;

    public YamlCommandLoader(@NotNull KeyedRegistry<CommandArgumentType> argumentTypes, @NotNull ButtonService buttonService) {
        this.argumentTypes = argumentTypes;
        this.buttonService = buttonService;
    }

    /**
     * @param configuration the command file
     * @param path          the path of the node, without trailing dot
     * @param file          the file, for error messages and action loading
     * @return the node
     * @throws InventoryException if the node is invalid; the message says where and why
     */
    @NotNull
    public CommandNodeDefinition load(@NotNull YamlConfiguration configuration, @NotNull String path, @NotNull File file) throws InventoryException {
        ConfigurationSection section = configuration.getConfigurationSection(path);
        if (section == null) throw this.error(file, path, "is not a section");
        String key = path.substring(path.lastIndexOf('.') + 1);

        this.checkKeys(file, path, section.getKeys(false), NODE_KEYS, OLD_NODE_KEYS);

        String name = this.literal(file, path, section.getString("name", key));
        List<String> aliases = new ArrayList<>();
        for (String alias : section.getStringList("aliases")) aliases.add(this.literal(file, path, alias));

        CommandSenderType sender;
        try {
            sender = CommandSenderType.valueOf(section.getString("sender", "any").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw this.error(file, path, "sender must be any, player or console, not '" + section.getString("sender") + "'");
        }

        List<CommandArgumentDefinition> arguments = this.loadArguments(configuration, path, file, section);
        List<CommandFlagDefinition> flags = this.loadFlags(file, path, section);
        CommandExecution executes = this.loadExecution(configuration, path, path, file, section);

        if (section.contains("deny-message") && !section.contains("permission")) {
            throw this.error(file, path, "has a deny-message but no permission, so the message would never be sent");
        }
        Set<String> names = new HashSet<>();
        List<String> allNames = new ArrayList<>();
        arguments.forEach(argument -> allNames.add(argument.name()));
        flags.forEach(flag -> allNames.add(flag.name()));
        for (String placeholder : allNames) {
            if (placeholder.startsWith(YamlCommandFactory.FLAG_PREFIX)) {
                throw this.error(file, path, "'" + placeholder + "' cannot start with " + YamlCommandFactory.FLAG_PREFIX + ", which zMenu uses for flag values");
            }
            if (!names.add(placeholder)) {
                throw this.error(file, path, "two arguments or flags are named '" + placeholder + "', so they would share one placeholder");
            }
        }

        List<CommandNodeDefinition> subCommands = new ArrayList<>();
        ConfigurationSection subSection = section.getConfigurationSection("sub-commands");
        if (subSection != null) {
            for (String subKey : subSection.getKeys(false)) {
                subCommands.add(this.load(configuration, path + ".sub-commands." + subKey, file));
            }
        }

        if (executes == null && subCommands.isEmpty()) {
            throw this.error(file, path, "has neither executes nor sub-commands, so it does nothing");
        }

        try {
            return new CommandNodeDefinition(name, aliases, section.getString("description"), section.getString("permission"),
                    section.getString("deny-message"), sender, arguments, flags, executes, section.getString("usage"), subCommands);
        } catch (IllegalArgumentException exception) {
            throw this.error(file, path, exception.getMessage());
        }
    }

    @NotNull
    private List<CommandArgumentDefinition> loadArguments(YamlConfiguration configuration, String path, File file, ConfigurationSection section) throws InventoryException {
        if (!section.contains("arguments")) return List.of();
        List<?> list = section.getList("arguments");
        if (list == null) throw this.error(file, path, "arguments must be a list");

        List<CommandArgumentDefinition> arguments = new ArrayList<>(list.size());
        for (int index = 0; index < list.size(); index++) {
            String argumentPath = path + ".arguments[" + index + "]";
            if (!(list.get(index) instanceof Map<?, ?> map)) {
                throw this.error(file, argumentPath, "is a text; arguments are now sections such as '- name: target' with a type, "
                        + "the old 'name,required,inventory' form was removed");
            }
            ConfigurationSection options = toSection(map);
            this.checkOldKeys(file, argumentPath, options.getKeys(false), OLD_ARGUMENT_KEYS);

            String name = options.getString("name");
            if (name == null || name.isBlank()) throw this.error(file, argumentPath, "has no name");
            CommandArgumentType type = this.type(file, argumentPath, options.getString("type", "word"));
            ArgumentType<?> brigadierType = this.createType(file, argumentPath, type, options);
            if (isGreedy(brigadierType) && index != list.size() - 1) {
                throw this.error(file, argumentPath, "is a " + type.getType() + " argument, which takes the rest of the line, so it must be the last argument");
            }

            CommandExecution executes = null;
            if (options.isConfigurationSection("executes")) {
                YamlConfiguration argumentConfiguration = new YamlConfiguration();
                ConfigurationSection argumentSection = argumentConfiguration.createSection("argument", toMap(options));
                executes = this.loadExecution(argumentConfiguration, "argument", argumentPath, file, argumentSection);
            }

            arguments.add(new CommandArgumentDefinition(name, type, options, options.getBoolean("optional", false),
                    options.getString("default"), this.suggestions(file, argumentPath, options), executes,
                    options.getBoolean("main-executes", true)));
        }
        return arguments;
    }

    @NotNull
    private List<CommandFlagDefinition> loadFlags(File file, String path, ConfigurationSection section) throws InventoryException {
        if (!section.contains("flags")) return List.of();
        List<?> list = section.getList("flags");
        if (list == null) throw this.error(file, path, "flags must be a list");

        List<CommandFlagDefinition> flags = new ArrayList<>(list.size());
        for (int index = 0; index < list.size(); index++) {
            String flagPath = path + ".flags[" + index + "]";
            if (!(list.get(index) instanceof Map<?, ?> map)) throw this.error(file, flagPath, "must be a section with a name");
            ConfigurationSection options = toSection(map);

            String name = options.getString("name");
            if (name == null || name.isBlank()) throw this.error(file, flagPath, "has no name");
            String typeName = options.getString("type", "bool");
            CommandArgumentType type = null;
            if (!typeName.equalsIgnoreCase("bool")) {
                type = this.type(file, flagPath, typeName);
                this.createType(file, flagPath, type, options);
            }
            try {
                flags.add(new CommandFlagDefinition(name, options.getStringList("aliases"), type, options, options.getString("default"),
                        this.suggestions(file, flagPath, options)));
            } catch (IllegalArgumentException exception) {
                throw this.error(file, flagPath, exception.getMessage());
            }
        }
        return flags;
    }

    @Nullable
    private CommandExecution loadExecution(YamlConfiguration configuration, String path, String displayPath, File file, ConfigurationSection section) throws InventoryException {
        ConfigurationSection executes = section.getConfigurationSection("executes");
        if (executes == null) return null;
        this.checkKeys(file, displayPath + ".executes", executes.getKeys(false), EXECUTES_KEYS, Map.of());

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> elements = (List<Map<String, Object>>) (List<?>) executes.getMapList("actions");
        List<Action> actions = this.buttonService.loadActions(elements, displayPath + ".executes.actions", file);
        List<Requirement> requirements = executes.contains("requirements")
                ? this.buttonService.loadRequirements(configuration, path + ".executes.requirements", file)
                : List.of();
        return new CommandExecution(executes.getString("inventory"), actions, requirements);
    }

    @NotNull
    private Map<String, String> suggestions(File file, String path, ConfigurationSection options) throws InventoryException {
        Map<String, String> suggestions = new LinkedHashMap<>();
        if (options.isList("suggestions")) {
            for (String value : options.getStringList("suggestions")) suggestions.put(value, "");
        } else if (options.isConfigurationSection("suggestions")) {
            ConfigurationSection section = options.getConfigurationSection("suggestions");
            for (String value : section.getKeys(false)) suggestions.put(value, section.getString(value, ""));
        } else if (options.contains("suggestions")) {
            throw this.error(file, path, "suggestions must be a list of values or a section of value: tooltip");
        }
        return suggestions;
    }

    @NotNull
    private CommandArgumentType type(File file, String path, String typeName) throws InventoryException {
        String replacement = OLD_ARGUMENT_TYPES.get(typeName.toLowerCase(Locale.ROOT));
        if (replacement != null) throw this.error(file, path, "type '" + typeName + "' was renamed: use " + replacement);
        try {
            return this.argumentTypes.get(ZMenuKeys.parse(typeName)).orElseThrow(() -> this.error(file, path, "unknown argument type '" + typeName + "'"));
        } catch (IllegalArgumentException exception) {
            throw this.error(file, path, "invalid argument type '" + typeName + "'");
        }
    }

    @NotNull
    private ArgumentType<?> createType(File file, String path, CommandArgumentType type, ConfigurationSection options) throws InventoryException {
        try {
            return type.createArgumentType(options);
        } catch (IllegalArgumentException exception) {
            throw this.error(file, path, exception.getMessage());
        }
    }

    @NotNull
    private String literal(File file, String path, String value) throws InventoryException {
        if (value == null || value.isEmpty() || value.chars().anyMatch(Character::isWhitespace)) {
            throw this.error(file, path, "'" + value + "' cannot be a command name: it must be one word");
        }
        return value.toLowerCase(Locale.ROOT);
    }

    private void checkKeys(File file, String path, Set<String> keys, Set<String> allowed, Map<String, String> old) throws InventoryException {
        this.checkOldKeys(file, path, keys, old);
        for (String key : keys) {
            if (!allowed.contains(key)) throw this.error(file, path, "unknown key '" + key + "', expected one of " + allowed);
        }
    }

    private void checkOldKeys(File file, String path, Set<String> keys, Map<String, String> old) throws InventoryException {
        for (String key : keys) {
            String replacement = old.get(key);
            if (replacement != null) {
                throw this.error(file, path, "'" + key + "' is from the command format before zMenu 1.2.0.0, use " + replacement + " (see MIGRATION.md)");
            }
        }
    }

    private InventoryException error(File file, String path, String message) {
        return new InventoryException("Command " + path + " in " + file.getPath() + ": " + message);
    }

    @NotNull
    private static ConfigurationSection toSection(Map<?, ?> map) {
        MemoryConfiguration root = new MemoryConfiguration();
        Map<String, Object> values = new LinkedHashMap<>();
        map.forEach((key, value) -> values.put(String.valueOf(key), value));
        return root.createSection("argument", values);
    }

    @NotNull
    static Map<String, Object> toMap(@NotNull ConfigurationSection section) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) {
            Object value = section.get(key);
            values.put(key, value instanceof ConfigurationSection child ? toMap(child) : value);
        }
        return values;
    }

    private static boolean isGreedy(ArgumentType<?> type) {
        ArgumentType<?> resolved = type;
        while (resolved instanceof CustomArgumentType<?, ?> custom) resolved = custom.getNativeType();
        return resolved instanceof StringArgumentType string && string.getType() == StringArgumentType.StringType.GREEDY_PHRASE;
    }
}
