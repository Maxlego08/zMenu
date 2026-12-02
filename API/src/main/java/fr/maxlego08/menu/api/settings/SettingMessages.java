package fr.maxlego08.menu.api.settings;

import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The built-in {@link SettingMessage}s: problems of the built-in types and validators, hints of the editor and outcomes
 * of a commit. Their keys are the ones a translation file overrides; {@link #defaults()} lists every key with its
 * English text.
 */
public final class SettingMessages {

    private static final Map<String, String> DEFAULTS = new LinkedHashMap<>();

    public static final String TRUE_OR_FALSE = key("true-or-false", "must be true or false");
    public static final String WHOLE_NUMBER = key("whole-number", "must be a whole number");
    public static final String NUMBER = key("number", "must be a number");
    public static final String TOO_LARGE = key("too-large", "is too large");
    public static final String TEXT = key("text", "must be a text");
    public static final String UNKNOWN_CHOICE = key("unknown-choice", "unknown value '%value%', expected one of: %choices%");
    public static final String DURATION = key("duration", "must be a duration such as 500ms, 10s or 5m");
    public static final String TOO_LONG = key("too-long", "is too long");
    public static final String EMPTY_ENTRY = key("empty-entry", "is empty");
    public static final String ENTRY = key("entry", "entry %index% (%value%) %problem%");
    public static final String LINE = key("line", "line %index% (%value%) %problem%");
    public static final String SECTION = key("section", "is a section, expected a single value");
    public static final String BETWEEN = key("between", "must be between %min% and %max%");
    public static final String AT_LEAST = key("at-least", "must be at least %min%");
    public static final String AT_MOST = key("at-most", "must be at most %max%");
    public static final String MAX_LENGTH = key("max-length", "must have at most %max% characters");
    public static final String NOT_EMPTY = key("not-empty", "must not be empty");
    public static final String PATTERN = key("pattern", "must be %description%");
    public static final String ENTRIES_BETWEEN = key("entries-between", "must have between %min% and %max% entries");
    public static final String ENTRIES_AT_LEAST = key("entries-at-least", "must have at least %min% entries");
    public static final String ENTRIES_AT_MOST = key("entries-at-most", "must have at most %max% entries");
    public static final String ONE_OF = key("one-of", "must be one of %values%");
    public static final String NO_VALUE = key("no-value", "no value was sent");
    public static final String NOT_ALLOWED = key("not-allowed", "you may not change this setting");
    public static final String UNREADABLE_FILE = key("unreadable-file", "the file cannot be read: %reason%");
    public static final String LIST_HINT = key("list-hint", "One per line.");
    public static final String LIST_HINT_CHOICES = key("list-hint-choices", "One per line, among: %choices%");
    public static final String COMMIT_INVALID = key("commit-invalid", "Some values are invalid.");
    public static final String COMMIT_DENIED = key("commit-denied", "You may not change some of these settings.");
    public static final String COMMIT_CHANGED = key("commit-changed", "The settings changed since you opened them.");
    public static final String COMMIT_FILE_CHANGED = key("commit-file-changed", "%file% changed on disk: reload it before changing the settings");
    public static final String COMMIT_FILE_UNREADABLE = key("commit-file-unreadable", "%file% could not be read: fix it and reload before changing the settings");
    public static final String COMMIT_CANCELLED = key("commit-cancelled", "The change was cancelled.");
    public static final String COMMIT_FAILED = key("commit-failed", "The change failed: %reason%");
    public static final String COMMIT_WRITE_FAILED = key("commit-write-failed", "The file could not be written: %reason%");

    private SettingMessages() {
    }

    private static String key(String key, String fallback) {
        DEFAULTS.put(key, fallback);
        return key;
    }

    /**
     * @param key       a built-in key
     * @param arguments name, value, name, value…
     * @return the message of this key with its English text
     */
    @NotNull
    public static SettingMessage message(@NotNull String key, @NotNull Object... arguments) {
        String fallback = DEFAULTS.get(key);
        if (fallback == null) {
            throw new IllegalArgumentException("Unknown built-in setting message " + key);
        }
        return SettingMessage.of(key, fallback, arguments);
    }

    /**
     * @return every built-in key with its English text, in a stable order
     */
    @NotNull
    public static Map<String, String> defaults() {
        return Collections.unmodifiableMap(DEFAULTS);
    }
}
