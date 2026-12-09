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

    /** A value that is not a boolean. */
    public static final String TRUE_OR_FALSE = key("true-or-false", "must be true or false");
    /** A value that is not a whole number. */
    public static final String WHOLE_NUMBER = key("whole-number", "must be a whole number");
    /** A value that is not a number. */
    public static final String NUMBER = key("number", "must be a number");
    /** A number out of the range of its type. */
    public static final String TOO_LARGE = key("too-large", "is too large");
    /** A value that is not a text. */
    public static final String TEXT = key("text", "must be a text");
    /** A value that is not one of the choices; arguments {@code value} and {@code choices}. */
    public static final String UNKNOWN_CHOICE = key("unknown-choice", "unknown value '%value%', expected one of: %choices%");
    /** A value that is not a duration. */
    public static final String DURATION = key("duration", "must be a duration such as 500ms, 10s or 5m");
    /** A duration out of the range of its type. */
    public static final String TOO_LONG = key("too-long", "is too long");
    /** An empty entry of a list. */
    public static final String EMPTY_ENTRY = key("empty-entry", "is empty");
    /** The problem of one entry of a list; arguments {@code index}, {@code value}, {@code problem}. */
    public static final String ENTRY = key("entry", "entry %index% (%value%) %problem%");
    /** The problem of one line of a list typed by a player; arguments {@code index}, {@code value}, {@code problem}. */
    public static final String LINE = key("line", "line %index% (%value%) %problem%");
    /** A section found where a single value was expected. */
    public static final String SECTION = key("section", "is a section, expected a single value");
    /** A value out of a range; arguments {@code min} and {@code max}. */
    public static final String BETWEEN = key("between", "must be between %min% and %max%");
    /** A value under a minimum; argument {@code min}. */
    public static final String AT_LEAST = key("at-least", "must be at least %min%");
    /** A value over a maximum; argument {@code max}. */
    public static final String AT_MOST = key("at-most", "must be at most %max%");
    /** A text over a maximum length; argument {@code max}. */
    public static final String MAX_LENGTH = key("max-length", "must have at most %max% characters");
    /** An empty text. */
    public static final String NOT_EMPTY = key("not-empty", "must not be empty");
    /** A text not matching a pattern; argument {@code description}, what the pattern expects. */
    public static final String PATTERN = key("pattern", "must be %description%");
    /** A list size out of a range; arguments {@code min} and {@code max}. */
    public static final String ENTRIES_BETWEEN = key("entries-between", "must have between %min% and %max% entries");
    /** A list with too few entries; argument {@code min}. */
    public static final String ENTRIES_AT_LEAST = key("entries-at-least", "must have at least %min% entries");
    /** A list with too many entries; argument {@code max}. */
    public static final String ENTRIES_AT_MOST = key("entries-at-most", "must have at most %max% entries");
    /** A value not among the allowed ones; argument {@code values}. */
    public static final String ONE_OF = key("one-of", "must be one of %values%");
    /** An editor change that sent no value. */
    public static final String NO_VALUE = key("no-value", "no value was sent");
    /** A change refused for lack of permission. */
    public static final String NOT_ALLOWED = key("not-allowed", "you may not change this setting");
    /** A settings file that cannot be read; argument {@code reason}. */
    public static final String UNREADABLE_FILE = key("unreadable-file", "the file cannot be read: %reason%");
    /** Editor hint of a list input. */
    public static final String LIST_HINT = key("list-hint", "One per line.");
    /** Editor hint of a list input with fixed choices; argument {@code choices}. */
    public static final String LIST_HINT_CHOICES = key("list-hint-choices", "One per line, among: %choices%");
    /** Commit outcome: some values are invalid. */
    public static final String COMMIT_INVALID = key("commit-invalid", "Some values are invalid.");
    /** Commit outcome: some settings may not be changed by the actor. */
    public static final String COMMIT_DENIED = key("commit-denied", "You may not change some of these settings.");
    /** Commit outcome: the settings changed since the editor read them. */
    public static final String COMMIT_CHANGED = key("commit-changed", "The settings changed since you opened them.");
    /** Commit outcome: the file changed on disk since it was loaded; argument {@code file}. */
    public static final String COMMIT_FILE_CHANGED = key("commit-file-changed", "%file% changed on disk: reload it before changing the settings");
    /** Commit outcome: the file could not be read; argument {@code file}. */
    public static final String COMMIT_FILE_UNREADABLE = key("commit-file-unreadable", "%file% could not be read: fix it and reload before changing the settings");
    /** Commit outcome: a listener cancelled the change. */
    public static final String COMMIT_CANCELLED = key("commit-cancelled", "The change was cancelled.");
    /** Commit outcome: the change failed; argument {@code reason}. */
    public static final String COMMIT_FAILED = key("commit-failed", "The change failed: %reason%");
    /** Commit outcome: the file could not be written; argument {@code reason}. */
    public static final String COMMIT_WRITE_FAILED = key("commit-write-failed", "The file could not be written: %reason%");

    private SettingMessages() {
    }

    private static String key(String key, String fallback) {
        DEFAULTS.put(key, fallback);
        return key;
    }

    /**
     * Creates a built-in message.
     *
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
     * Returns the built-in messages.
     *
     * @return every built-in key with its English text, in a stable order
     */
    @NotNull
    public static Map<String, String> defaults() {
        return Collections.unmodifiableMap(DEFAULTS);
    }
}
