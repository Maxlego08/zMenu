package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * A message about a setting (a problem, a hint, the outcome of a change) that can be translated: a key, the English
 * text, and the values put in it. The built-in keys are in {@link SettingMessages}.
 * <p>
 * The text has {@code %name%} where an argument goes. An argument can itself be a {@code SettingMessage} (the problem
 * of one entry of a list), formatted with the same translations. A message of an addon can have no key
 * ({@link #of(String)}): it is shown as written.
 */
public final class SettingMessage {

    private final String key;
    private final String fallback;
    private final Map<String, Object> arguments;

    private SettingMessage(@Nullable String key, @NotNull String fallback, @NotNull Map<String, Object> arguments) {
        this.key = key;
        this.fallback = Objects.requireNonNull(fallback, "fallback");
        this.arguments = Collections.unmodifiableMap(new LinkedHashMap<>(arguments));
    }

    /**
     * Creates a message shown as written.
     *
     * @param text the text, shown as written
     * @return a message without key, never translated
     */
    @NotNull
    public static SettingMessage of(@NotNull String text) {
        return new SettingMessage(null, text, Map.of());
    }

    /**
     * Creates a translatable message.
     *
     * @param key       the key translations are looked up by
     * @param fallback  the English text, with {@code %name%} for each argument
     * @param arguments name, value, name, value…; a value is a {@code SettingMessage} or anything else, shown with
     *                  {@link String#valueOf}
     * @return the message
     */
    @NotNull
    public static SettingMessage of(@NotNull String key, @NotNull String fallback, @NotNull Object... arguments) {
        if (arguments.length % 2 != 0) {
            throw new IllegalArgumentException("Arguments go by name and value");
        }
        Map<String, Object> map = new LinkedHashMap<>();
        for (int index = 0; index < arguments.length; index += 2) {
            map.put(String.valueOf(arguments[index]), Objects.requireNonNull(arguments[index + 1], "argument " + arguments[index]));
        }
        return new SettingMessage(Objects.requireNonNull(key, "key"), fallback, map);
    }

    /**
     * Returns the key.
     *
     * @return the key, or null for a message shown as written
     */
    @Nullable
    public String key() {
        return this.key;
    }

    /**
     * Returns the English text.
     *
     * @return the English text, with {@code %name%} for each argument
     */
    @NotNull
    public String fallback() {
        return this.fallback;
    }

    /**
     * Returns the arguments by name.
     *
     * @return the arguments, in order
     */
    @NotNull
    public Map<String, Object> arguments() {
        return this.arguments;
    }

    /**
     * Formats the message in English.
     *
     * @return the message in English
     */
    @NotNull
    public String format() {
        return this.format(key -> null);
    }

    /**
     * Formats the message with translations.
     *
     * @param translations the text of a key, or null to keep the English one
     * @return the message, its arguments formatted with the same translations
     */
    @NotNull
    public String format(@NotNull Function<String, String> translations) {
        String template = this.key == null ? null : translations.apply(this.key);
        String text = template == null ? this.fallback : template;
        for (Map.Entry<String, Object> argument : this.arguments.entrySet()) {
            Object value = argument.getValue();
            String formatted = value instanceof SettingMessage message ? message.format(translations) : String.valueOf(value);
            text = text.replace("%" + argument.getKey() + "%", formatted);
        }
        return text;
    }

    /**
     * Copies this message with its arguments transformed.
     *
     * @param transform changes each argument that is not a message (to escape it, for example)
     * @return a copy of this message with the arguments changed, the nested messages too
     */
    @NotNull
    public SettingMessage mapArguments(@NotNull Function<String, String> transform) {
        Map<String, Object> mapped = new LinkedHashMap<>();
        for (Map.Entry<String, Object> argument : this.arguments.entrySet()) {
            Object value = argument.getValue();
            mapped.put(argument.getKey(), value instanceof SettingMessage message ? message.mapArguments(transform) : transform.apply(String.valueOf(value)));
        }
        return new SettingMessage(this.key, this.fallback, mapped);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof SettingMessage message && Objects.equals(this.key, message.key) && this.fallback.equals(message.fallback)
                && this.arguments.equals(message.arguments);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.key, this.fallback, this.arguments);
    }

    /**
     * Formats the message in English.
     *
     * @return the message in English
     */
    @Override
    public String toString() {
        return this.format();
    }
}
