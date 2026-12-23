package fr.maxlego08.menu.common.utils.yaml;

import fr.maxlego08.menu.zcore.logger.Logger;

import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.common.utils.cache.YamlFileCache;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.*;

public class YamlParser {

    /**
     * Parse a YamlConfiguration with placeholders replacements.
     * Iterates through the configuration structure recursively.
     *
     * @param configuration the configuration to parse
     * @param placeholders  the placeholders map (key -> value)
     * @return the parsed YamlConfiguration
     */
    @Contract("null, _ -> null")
    public static YamlConfiguration parseConfiguration(@Nullable YamlConfiguration configuration, @NotNull Map<String, Object> placeholders) {
        if (configuration == null) return null;

        try {
            YamlConfiguration parsedConfig = new YamlConfiguration();
            parseSection(configuration, parsedConfig, "", placeholders);
            return parsedConfig;
        } catch (Exception e) {
            if (Configuration.enableDebug)
                Logger.error(e);
            return configuration;
        }
    }

    /**
     * Load a YAML file and parse it with placeholders replacements.
     *
     * @param file         the file to load
     * @param placeholders the placeholders map (key -> value)
     * @return the parsed YamlConfiguration
     */
    @NotNull
    public static YamlConfiguration loadAndParseFile(@NotNull File file, @NotNull Map<String, Object> placeholders) {
        try {
            Optional<YamlConfiguration> yamlConfiguration = YamlFileCache.getYamlConfiguration(file.toPath());
            if (yamlConfiguration.isEmpty()) {
                return new YamlConfiguration();
            }
            return parseConfiguration(yamlConfiguration.get(), placeholders);
        } catch (Exception exception) {
            if (Configuration.enableDebug)
                Logger.error(exception);
            return new YamlConfiguration();
        }
    }

    private static void parseSection(@NotNull ConfigurationSection source, @NotNull ConfigurationSection destination,
                              @NotNull String currentPath, @NotNull Map<String, Object> placeholders) {
        for (String key : source.getKeys(false)) {
            String fullPath = currentPath.isEmpty() ? key : currentPath + "." + key;
            Object value = source.get(key);

            switch (value) {
                case ConfigurationSection section -> parseSection(section, destination.createSection(key), fullPath, placeholders);
                case List<?> list -> destination.set(key, parseList(list, placeholders));
                case String string -> destination.set(key, parseScalarValue(string, placeholders));
                case null, default -> destination.set(key, value);
            }
        }
    }

    private static void parseMap(@NotNull Map<String, Object> map, @NotNull Map<String, Object> destination,
                                 @NotNull Map<String, Object> placeholders) {
        Map<String, List<?>> listPlaceholders = extractListPlaceholders(placeholders);
        
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();

            switch (value) {
                case ConfigurationSection section -> destination.put(key, configurationSectionToMap(section, placeholders));
                case List<?> list -> destination.put(key, parseList(list, placeholders));
                case String string -> {
                    String listPlaceholderKey = findListPlaceholderInString(string, listPlaceholders);

                    if (listPlaceholderKey != null) {
                        List<?> listValue = listPlaceholders.get(listPlaceholderKey);
                        List<String> expandedStrings = expandStringWithListPlaceholder(string, listPlaceholderKey, listValue, placeholders);
                        
                        if (expandedStrings.size() == 1) {
                            destination.put(key, expandedStrings.getFirst());
                        } else {
                            destination.put(key, expandedStrings);
                        }
                    } else {
                        destination.put(key, parseScalarValue(string, placeholders));
                    }
                }
                case Map<?,?> nestedMap -> {
                    Map<String, Object> parsedMap = new HashMap<>();
                    Map<String, Object> convertedMap = convertMapKeys(nestedMap);
                    parseMap(convertedMap, parsedMap, placeholders);
                    destination.put(key, parsedMap);
                }
                case Integer i -> destination.put(key, i);
                case Double d -> destination.put(key, d);
                case Float f -> destination.put(key, f);
                case Long l -> destination.put(key, l);
                case Boolean b -> destination.put(key, b);
                case null, default -> destination.put(key, value);
            }
        }
    }

    @NotNull
    private static List<Object> parseList(@NotNull List<?> list, @NotNull Map<String, Object> placeholders) {
        List<Object> result = new ArrayList<>();
        Map<String, List<?>> listPlaceholders = extractListPlaceholders(placeholders);

        for (Object item : list) {
            switch (item) {
                case ConfigurationSection section -> result.add(configurationSectionToMap(section, placeholders));
                case List<?> nestedList -> result.add(parseList(nestedList, placeholders));
                case String string -> processStringValue(string, listPlaceholders, placeholders, result::add);
                case Map<?,?> map -> {
                    Map<String, Object> parsedMap = new HashMap<>();
                    Map<String, Object> convertedMap = convertMapKeys(map);
                    parseMap(convertedMap, parsedMap, placeholders);
                    result.add(parsedMap);
                }
                case Integer i -> result.add(i);
                case Double d -> result.add(d);
                case Float f -> result.add(f);
                case Long l -> result.add(l);
                case Boolean b -> result.add(b);
                case null, default -> result.add(item);
            }
        }

        return result;
    }


    /**
     * The value of a key: a text that is only a placeholder of a boolean gives the boolean itself, which
     * {@code getBoolean} reads (it ignores the text {@code "true"}). Entries of a list stay texts.
     */
    @Nullable
    private static Object parseScalarValue(@NotNull String value, @NotNull Map<String, Object> placeholders) {
        if (value.length() > 2 && value.startsWith("%") && value.endsWith("%")
                && placeholders.get(value.substring(1, value.length() - 1)) instanceof Boolean bool) {
            return bool;
        }
        return parseStringValue(value, placeholders);
    }

    @Nullable
    private static Object parseStringValue(@NotNull String value, @NotNull Map<String, Object> placeholders) {
        String result = value;

        for (Map.Entry<String, Object> entry : placeholders.entrySet()) {
            String key = entry.getKey();
            Object placeholderValue = entry.getValue();

            if (placeholderValue instanceof List<?> list && list.isEmpty() && result.equalsIgnoreCase("%" + key + "%")) {
                return null;
            }

            String replacementValue = placeholderValue != null ? placeholderValue.toString() : "";
            
            Placeholders single = new Placeholders();
            single.register(key, replacementValue);
            result = single.parse(result);
        }

        return result;
    }

    /**
     * Converts a ConfigurationSection to a Map by parsing it.
     *
     * @param section the ConfigurationSection to convert
     * @param placeholders the placeholders map
     * @return the parsed Map
     */
    @NotNull
    private static Map<String, Object> configurationSectionToMap(@NotNull ConfigurationSection section, @NotNull Map<String, Object> placeholders) {
        YamlConfiguration temp = new YamlConfiguration();
        parseSection(section, temp, "", placeholders);
        return temp.getValues(true);
    }

    /**
     * Expands a string that contains list placeholders by creating multiple entries.
     * Returns a list containing the expanded strings.
     *
     * @param string the string to expand
     * @param listPlaceholderKey the key of the list placeholder
     * @param listValue the list of values to expand
     * @param placeholders the base placeholders map
     * @return list of expanded strings
     */
    @NotNull
    private static List<String> expandStringWithListPlaceholder(@NotNull String string, @NotNull String listPlaceholderKey,
                                                                  @NotNull List<?> listValue, @NotNull Map<String, Object> placeholders) {
        List<String> expandedStrings = new ArrayList<>();
        for (Object listElement : listValue) {
            Map<String, Object> tempPlaceholders = new HashMap<>(placeholders);
            tempPlaceholders.put(listPlaceholderKey, listElement);
            Object parsedValue = parseStringValue(string, tempPlaceholders);
            if (parsedValue instanceof String parsedString) {
                expandedStrings.add(parsedString);
            }
        }
        return expandedStrings;
    }

    /**
     * Processes a string value, either expanding it if it contains list placeholders
     * or just parsing it with regular placeholders.
     *
     * @param string the string to process
     * @param listPlaceholders the pre-filtered list placeholders
     * @param placeholders the full placeholders map
     * @param addToResult consumer to add results (allows flexibility for list vs single value)
     */
    private static void processStringValue(@NotNull String string, @NotNull Map<String, List<?>> listPlaceholders,
                                           @NotNull Map<String, Object> placeholders, @NotNull java.util.function.Consumer<Object> addToResult) {
        String listPlaceholderKey = findListPlaceholderInString(string, listPlaceholders);

        if (listPlaceholderKey != null) {
            List<?> listValue = listPlaceholders.get(listPlaceholderKey);
            List<String> expandedStrings = expandStringWithListPlaceholder(string, listPlaceholderKey, listValue, placeholders);
            expandedStrings.forEach(addToResult);
        } else {
            addToResult.accept(parseStringValue(string, placeholders));
        }
    }

    @NotNull
    private static Map<String, List<?>> extractListPlaceholders(@NotNull Map<String, Object> placeholders) {
        Map<String, List<?>> listPlaceholders = new HashMap<>();
        for (Map.Entry<String, Object> entry : placeholders.entrySet()) {
            if (entry.getValue() instanceof List<?> list) {
                listPlaceholders.put(entry.getKey(), list);
            }
        }
        return listPlaceholders;
    }

    @Nullable
    private static String findListPlaceholderInString(@NotNull String string, @NotNull Map<String, List<?>> listPlaceholders) {
        for (String key : listPlaceholders.keySet()) {
            String placeholderPattern = "%" + key + "%";
            if (string.contains(placeholderPattern)) {
                return key;
            }
        }
        return null;
    }

    /**
     * Converts a Map with potentially non-String keys to a Map with String keys.
     * This is necessary because YAML can have integer keys or other types.
     *
     * @param map the map to convert
     * @return a new map with String keys
     */
    @NotNull
    private static Map<String, Object> convertMapKeys(@NotNull Map<?, ?> map) {
        Map<String, Object> result = new HashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            String key = entry.getKey() != null ? entry.getKey().toString() : "null";
            result.put(key, entry.getValue());
        }
        return result;
    }
}