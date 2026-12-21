package fr.maxlego08.menu.command.yaml;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Rewrites a command file written before zMenu 1.2.0.0 into the current format, so that server owners keep their
 * commands without editing them. A file is converted only when one of its commands uses a key of the old format; a file
 * already in the current format is left as it is.
 * <p>
 * What changes:
 * <ul>
 *     <li>{@code command} becomes {@code name} (left out when it is the section name);</li>
 *     <li>{@code console-can-use: false} (the old default) becomes {@code sender: player};</li>
 *     <li>{@code inventory}, {@code actions} and {@code actions-requirements} move under {@code executes};</li>
 *     <li>arguments become sections: {@code is-required: false} becomes {@code optional: true}, {@code default-value}
 *     {@code default}, {@code auto-completion} {@code suggestions}, an argument's {@code inventory} and {@code actions}
 *     its {@code executes}, {@code perform-main-action: false} {@code main-executes: false};</li>
 *     <li>argument types are renamed ({@code online-player} → {@code player}, {@code player} → {@code offline-player}...);
 *     an argument without type, or of a type that only checked text, becomes {@code word}, or {@code greedy} when it is
 *     the last argument;</li>
 *     <li>an optional argument followed by a required one becomes required, as it always had to be typed.</li>
 * </ul>
 */
public final class LegacyCommandConverter {

    private static final Set<String> OLD_NODE_KEYS = Set.of("command", "console-can-use", "inventory", "actions", "actions-requirements");
    private static final Set<String> OLD_ARGUMENT_KEYS = Set.of("is-required", "isRequired", "default-value", "defaultValue", "auto-completion",
            "perform-main-action", "performMainAction", "inventory", "actions");

    private LegacyCommandConverter() {
    }

    /**
     * The outcome of a conversion.
     *
     * @param converted whether the file was in the old format and has been rewritten
     * @param notes     what could not be kept exactly, to tell the server owner
     */
    public record Result(boolean converted, @NotNull List<String> notes) {
    }

    /**
     * Converts the commands of a command file in place, when it is in the old format.
     *
     * @param configuration the command file
     * @return the outcome
     */
    @NotNull
    public static Result convert(@NotNull YamlConfiguration configuration) {
        ConfigurationSection commands = configuration.getConfigurationSection("commands");
        if (commands == null || !isLegacy(commands)) return new Result(false, List.of());

        List<String> notes = new ArrayList<>();
        for (String key : commands.getKeys(false)) {
            ConfigurationSection node = commands.getConfigurationSection(key);
            if (node != null) convertNode(node, key, "commands." + key, notes);
        }
        return new Result(true, notes);
    }

    private static boolean isLegacy(ConfigurationSection commands) {
        for (String key : commands.getKeys(false)) {
            ConfigurationSection node = commands.getConfigurationSection(key);
            if (node != null && isLegacyNode(node)) return true;
        }
        return false;
    }

    private static boolean isLegacyNode(ConfigurationSection node) {
        for (String key : node.getKeys(false)) {
            if (OLD_NODE_KEYS.contains(key)) return true;
        }
        List<?> arguments = node.getList("arguments");
        if (arguments != null) {
            for (Object argument : arguments) {
                if (!(argument instanceof Map<?, ?> map)) return true;
                for (Object key : map.keySet()) {
                    if (OLD_ARGUMENT_KEYS.contains(String.valueOf(key))) return true;
                }
            }
        }
        ConfigurationSection subCommands = node.getConfigurationSection("sub-commands");
        return subCommands != null && isLegacy(subCommands);
    }

    private static void convertNode(ConfigurationSection node, String key, String path, List<String> notes) {
        Map<String, Object> converted = new LinkedHashMap<>();

        String name = node.getString("command", key);
        if (!name.equals(key)) converted.put("name", name);
        copy(node, converted, "aliases");
        copy(node, converted, "description");
        copy(node, converted, "permission");
        if (node.contains("permission")) copy(node, converted, "deny-message");
        if (node.contains("sender")) {
            copy(node, converted, "sender");
        } else if (!node.getBoolean("console-can-use", false)) {
            converted.put("sender", "player");
        }

        List<?> arguments = node.getList("arguments");
        if (arguments != null && !arguments.isEmpty()) {
            converted.put("arguments", convertArguments(arguments, path, notes));
        }
        copy(node, converted, "flags");

        Map<String, Object> executes = new LinkedHashMap<>();
        if (node.isConfigurationSection("executes")) executes.putAll(YamlCommandLoader.toMap(node.getConfigurationSection("executes")));
        if (node.contains("inventory")) executes.put("inventory", node.getString("inventory"));
        if (node.contains("actions")) executes.put("actions", node.getList("actions"));
        if (node.isConfigurationSection("actions-requirements")) {
            executes.put("requirements", YamlCommandLoader.toMap(node.getConfigurationSection("actions-requirements")));
        }

        Map<String, Object> subCommands = new LinkedHashMap<>();
        ConfigurationSection subSection = node.getConfigurationSection("sub-commands");
        if (subSection != null) {
            for (String subKey : subSection.getKeys(false)) {
                ConfigurationSection sub = subSection.getConfigurationSection(subKey);
                if (sub == null) continue;
                convertNode(sub, subKey, path + ".sub-commands." + subKey, notes);
                subCommands.put(subKey, YamlCommandLoader.toMap(sub));
            }
        }

        if (executes.isEmpty() && subCommands.isEmpty()) executes.put("actions", List.of());
        if (!executes.isEmpty()) converted.put("executes", executes);
        copy(node, converted, "usage");
        if (!subCommands.isEmpty()) converted.put("sub-commands", subCommands);

        for (String old : node.getKeys(false)) node.set(old, null);
        converted.forEach((convertedKey, value) -> {
            if (value instanceof Map<?, ?> map) {
                node.createSection(convertedKey, map);
            } else {
                node.set(convertedKey, value);
            }
        });
    }

    private static List<Map<String, Object>> convertArguments(List<?> arguments, String path, List<String> notes) {
        List<Map<String, Object>> converted = new ArrayList<>(arguments.size());
        int lastRequired = -1;
        List<Map<?, ?>> sources = new ArrayList<>();
        for (Object argument : arguments) {
            Map<?, ?> source = argument instanceof Map<?, ?> map ? map : fromText(String.valueOf(argument));
            sources.add(source);
            if (required(source)) lastRequired = sources.size() - 1;
        }

        for (int index = 0; index < sources.size(); index++) {
            Map<?, ?> source = sources.get(index);
            Map<String, Object> argument = new LinkedHashMap<>();
            String name = String.valueOf(source.get("name"));
            argument.put("name", name);
            convertType(source.get("type"), index == sources.size() - 1, argument, path, name, notes);

            if (!required(source) && index > lastRequired) argument.put("optional", true);
            Object defaultValue = first(source, "default-value", "defaultValue", "default");
            if (defaultValue != null) argument.put("default", String.valueOf(defaultValue));
            Object suggestions = first(source, "auto-completion", "suggestions");
            if (suggestions != null) argument.put("suggestions", suggestions);

            Map<String, Object> executes = new LinkedHashMap<>();
            if (source.get("inventory") != null) executes.put("inventory", String.valueOf(source.get("inventory")));
            if (source.get("actions") instanceof List<?> actions && !actions.isEmpty()) executes.put("actions", actions);
            if (!executes.isEmpty()) argument.put("executes", executes);
            Object performMain = first(source, "perform-main-action", "performMainAction");
            if (Boolean.FALSE.equals(performMain)) argument.put("main-executes", false);

            for (Map.Entry<?, ?> entry : source.entrySet()) {
                String key = String.valueOf(entry.getKey());
                if (!OLD_ARGUMENT_KEYS.contains(key) && !argument.containsKey(key) && !key.equals("type") && !key.equals("default")
                        && !key.equals("suggestions") && !key.equals("optional")) {
                    argument.put(key, entry.getValue());
                }
            }
            converted.add(argument);
        }
        return converted;
    }

    private static void convertType(Object oldType, boolean last, Map<String, Object> argument, String path, String name, List<String> notes) {
        String type = oldType == null ? "string" : String.valueOf(oldType).toLowerCase(Locale.ROOT).replace('_', '-');
        switch (type) {
            case "online-player" -> argument.put("type", "player");
            case "player" -> argument.put("type", "offline-player");
            case "integer", "int" -> argument.put("type", "integer");
            case "double" -> argument.put("type", "double");
            case "boolean", "bool" -> argument.put("type", "bool");
            case "world" -> argument.put("type", "world");
            case "material" -> argument.put("type", "item");
            case "entity-type" -> {
                argument.put("type", "resource");
                argument.put("registry", "entity-type");
            }
            case "block" -> {
                argument.put("type", "resource");
                argument.put("registry", "block");
            }
            case "location" -> {
                argument.put("type", "location");
                notes.add(path + " argument " + name + ": a location is now typed as three numbers (x y z) instead of x,y,z");
            }
            case "bedrock-player" -> argument.put("type", "bedrock-player");
            case "string" -> argument.put("type", last ? "greedy" : "word");
            default -> {
                argument.put("type", last ? "greedy" : "word");
                notes.add(path + " argument " + name + ": the type " + oldType + " no longer exists, the argument takes any text");
            }
        }
    }

    private static Map<String, Object> fromText(String text) {
        String[] values = text.split(",");
        Map<String, Object> argument = new LinkedHashMap<>();
        argument.put("name", values[0]);
        if (values.length >= 2) argument.put("is-required", Boolean.parseBoolean(values[1]));
        if (values.length >= 3) argument.put("inventory", values[2]);
        return argument;
    }

    private static boolean required(Map<?, ?> argument) {
        Object required = first(argument, "is-required", "isRequired");
        if (required != null) return !Boolean.FALSE.equals(required) && !"false".equalsIgnoreCase(String.valueOf(required));
        return !Boolean.TRUE.equals(argument.get("optional"));
    }

    private static Object first(Map<?, ?> map, String... keys) {
        for (String key : keys) {
            if (map.get(key) != null) return map.get(key);
        }
        return null;
    }

    private static void copy(ConfigurationSection node, Map<String, Object> converted, String key) {
        if (!node.contains(key)) return;
        Object value = node.get(key);
        converted.put(key, value instanceof ConfigurationSection section ? YamlCommandLoader.toMap(section) : value);
    }
}
