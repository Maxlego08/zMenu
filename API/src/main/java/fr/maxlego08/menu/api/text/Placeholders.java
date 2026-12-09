package fr.maxlego08.menu.api.text;

import com.google.common.base.Preconditions;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.PlaceholderModifiers;
import fr.robie.minimessageflow.Values;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.DoubleFunction;
import java.util.function.Function;

/**
 * Placeholder container and parser, with parent/child scopes.
 *
 * <h2>Scopes</h2>
 * <ul>
 *   <li>{@link #child()} creates a child scope. The child reads its own placeholders first, then its
 *       parent's, then the grandparent's, and so on (a child can shadow a parent key).</li>
 *   <li>{@link #register(String, String)} writes to the current scope only. The parent never sees it.</li>
 *   <li>{@link #register(String, String, Scope)} can write up to the parent or to the root of the chain.</li>
 *   <li>Dropping a child is the cleanup: its placeholders disappear with it.</li>
 * </ul>
 */
public final class Placeholders {
    /**
     * The scope {@link #register(String, String, Scope)} writes to.
     */
    public enum Scope {
        /**
         * The current scope.
         */
        LOCAL,
        /**
         * The parent scope, or the current one when there is no parent.
         */
        PARENT,
        /**
         * The root of the chain.
         */
        ROOT
    }

    /**
     * A modifier written after a placeholder name, such as {@code %price.comma%} or {@code %name.max:16%}.
     */
    @FunctionalInterface
    public interface Modifier {
        /**
         * Applies the modifier to a value.
         *
         * @param value the value of the placeholder
         * @param args  the arguments written after {@code :}, empty when there are none
         * @return the modified value, or null when it cannot be applied (such as a number modifier on text)
         */
        @Nullable String apply(@NotNull String value, @NotNull String[] args);
    }

    private static final String[] NO_ARGS = new String[0];
    private static final Map<String, Modifier> MODIFIERS = new ConcurrentHashMap<>();
    private static final Map<String, Modifier> LEGACY_PREFIXES = new LinkedHashMap<>();

    static {
        registerModifier("upper", (v, a) -> v.toUpperCase(Locale.ROOT));
        registerModifier("lower", (v, a) -> v.toLowerCase(Locale.ROOT));
        registerModifier("capitalize", (v, a) -> v.isEmpty() ? v
                : v.substring(0, 1).toUpperCase(Locale.ROOT) + v.substring(1).toLowerCase(Locale.ROOT));
        registerModifier("trim", (v, a) -> v.trim());
        registerModifier("length", (v, a) -> String.valueOf(v.length()));
        registerModifier("empty", (v, a) -> String.valueOf(v.isBlank()));
        registerModifier("isnumber", (v, a) -> String.valueOf(parseNumber(v) != null));
        registerModifier("safe", (v, a) -> v.replaceAll("[;&§\\r\\n]", ""));
        registerModifier("default", (v, a) -> v.isBlank() && a.length > 0 ? a[0] : v);
        registerModifier("max", (v, a) -> {
            int n = Integer.parseInt(a[0]);
            return v.length() <= n ? v : v.substring(0, n);
        });
        registerModifier("pad", (v, a) -> {
            int width = Integer.parseInt(a[0]);
            StringBuilder sb = new StringBuilder();
            sb.repeat("0", Math.max(0, width - v.length()));
            return sb.append(v).toString();
        });

        registerModifier("int", numeric(d -> String.valueOf((long) d)));
        registerModifier("round", numeric(d -> String.valueOf(Math.round(d))));
        registerModifier("floor", numeric(d -> String.valueOf((long) Math.floor(d))));
        registerModifier("ceil", numeric(d -> String.valueOf((long) Math.ceil(d))));
        registerModifier("abs", numeric(d -> formatNumber(Math.abs(d))));
        registerModifier("negative", numeric(d -> String.valueOf(d < 0)));
        registerModifier("even", numeric(d -> String.valueOf(((long) d) % 2 == 0)));
        registerModifier("0f", numeric(d -> String.format(Locale.US, "%.0f", d)));
        registerModifier("1f", numeric(d -> String.format(Locale.US, "%.1f", d)));
        registerModifier("2f", numeric(d -> String.format(Locale.US, "%.2f", d)));
        registerModifier("3f", numeric(d -> String.format(Locale.US, "%.3f", d)));
        registerModifier("comma", numeric(d -> d == Math.rint(d)
                ? String.format(Locale.US, "%,d", (long) d)
                : String.format(Locale.US, "%,.2f", d)));
        registerModifier("add_one", numeric(d -> formatNumber(d + 1)));
        registerModifier("remove_one", numeric(d -> formatNumber(d - 1)));
        registerModifier("add", (v, a) -> {
            Double d = parseNumber(v), n = parseNumber(a[0]);
            return d == null || n == null ? null : formatNumber(d + n);
        });
        registerModifier("sub", (v, a) -> {
            Double d = parseNumber(v), n = parseNumber(a[0]);
            return d == null || n == null ? null : formatNumber(d - n);
        });

        LEGACY_PREFIXES.put("upper_", MODIFIERS.get("upper"));
        LEGACY_PREFIXES.put("lower_", MODIFIERS.get("lower"));
        LEGACY_PREFIXES.put("capitalize_", (v, a) -> v.isEmpty() ? v : v.substring(0, 1).toUpperCase(Locale.ROOT) + v.substring(1));
        LEGACY_PREFIXES.put("add_one_", MODIFIERS.get("add_one"));
        LEGACY_PREFIXES.put("remove_one_", MODIFIERS.get("remove_one"));
        builtInsRegistered = true;
    }

    /**
     * False while the built-in modifiers are registered: MiniMessageFlow has its own versions of them, which follow
     * the configured {@code number-style}.
     */
    private static boolean builtInsRegistered;

    private final Placeholders parent;
    /**
     * This scope's values, a MiniMessageFlow layer over the parent's: what a template renders from.
     */
    private final Values values;
    /**
     * Values under names no template placeholder can have ({@code my key}, {@code a#b}): kept for
     * {@link #parse(String)}, which reads any name between two {@code %}.
     */
    private final Map<String, String> extra = new ConcurrentHashMap<>();
    private final Set<String> rawExtra = ConcurrentHashMap.newKeySet();
    private volatile boolean any;

    /**
     * Creates an empty root scope.
     */
    public Placeholders() {
        this((Placeholders) null);
    }

    /**
     * Creates a root scope holding formatted values, as {@link #register(String, String)} registers them.
     *
     * @param placeholders values copied into the new scope; later changes to the map are not seen
     */
    public Placeholders(@NotNull Map<String, String> placeholders) {
        this((Placeholders) null);
        Preconditions.checkNotNull(placeholders, "placeholders cannot be null");
        placeholders.forEach((key, value) -> this.register(key, value));
    }

    private Placeholders(@Nullable Placeholders parent) {
        this.parent = parent;
        this.values = parent == null ? TextService.get().flow().newValues() : parent.values.child();
    }

    private Placeholders(@NotNull Values base) {
        this.parent = null;
        this.values = base.child();
        this.any = true;
    }

    /**
     * A scope over values an addon already holds: it reads them (and their parents) after its own, and what is
     * registered in it stays in it, the given values are not changed. They must be made on {@link TextService#KEYS}
     * ({@code TextService.get().flow().newValues()}, or {@link #values()} of another scope).
     *
     * @param values the values to read
     * @return the scope
     * @throws IllegalArgumentException when the values were made on other keys
     */
    @NotNull
    public static Placeholders of(@NotNull Values values) {
        Preconditions.checkNotNull(values, "values cannot be null");
        Preconditions.checkArgument(values.keys() == TextService.KEYS, "the values must be made on TextService.KEYS");
        return new Placeholders(values);
    }

    /**
     * This scope's values as MiniMessageFlow {@link Values}, its parents' read after its own: a template renders
     * from it directly ({@code template.render(placeholders.values(), player)}). A value registered with
     * {@link #register} is formatted text, one registered with {@link #registerRaw} plain text; lookups are there too.
     * Read it on the thread that owns this scope.
     *
     * @return the values
     */
    @NotNull
    public Values values() {
        return this.values;
    }

    /**
     * Registers a modifier for {@link #parse(String)}, and in MiniMessageFlow for compiled templates. A template
     * reads the modifiers known when it is compiled: register at load, before menus are loaded.
     *
     * @param name     the modifier name, case ignored
     * @param modifier the modifier
     */
    public static void registerModifier(@NotNull String name, @NotNull Modifier modifier) {
        Preconditions.checkNotNull(name, "name cannot be null");
        Preconditions.checkArgument(!name.isBlank(), "name cannot be blank");
        Preconditions.checkNotNull(modifier, "modifier cannot be null");
        MODIFIERS.put(name.toLowerCase(Locale.ROOT), modifier);
        if (builtInsRegistered) {
            try {
                PlaceholderModifiers.register(name, modifier::apply);
            } catch (IllegalArgumentException reservedByMiniMessageFlow) {
                return;
            }
        }
    }

    /**
     * Creates a child scope. The child sees everything this scope sees, but what the child registers
     * stays in the child (unless registered with {@link Scope#PARENT} or {@link Scope#ROOT}).
     *
     * @return the child scope
     */
    @NotNull
    public Placeholders child() {
        return new Placeholders(this);
    }

    /**
     * Returns the parent scope, or null when this scope is the root.
     * @return the parent scope, or null when this scope is the root.
     */
    @Nullable
    public Placeholders getParent() {
        return this.parent;
    }

    /**
     * Returns the root scope (the top of the chain). This instance when it has no parent.
     * @return the root scope (the top of the chain). This instance when it has no parent.
     */
    @NotNull
    public Placeholders getRoot() {
        Placeholders current = this;
        while (current.parent != null) current = current.parent;
        return current;
    }

    /**
     * Finds a value in this scope, then in each parent. Returns null when the key is unknown everywhere.
     * @param key the key to look up
     * @return the value associated with the key, or null if not found
     */
    @Nullable
    public String get(@NotNull String key) {
        Preconditions.checkNotNull(key, "key cannot be null");
        String value = this.values.get(key);
        if (value != null) return value;
        for (Placeholders scope = this; scope != null; scope = scope.parent) {
            value = scope.extra.get(key);
            if (value != null) return value;
        }
        return null;
    }

    /**
     * Tells whether a value is plain text, shown as written.
     *
     * @param key the key to look up
     * @return whether the value of a key, as {@link #get(String)} finds it, was registered with
     * {@link #registerRaw} (or set as plain text in {@link #values()})
     */
    public boolean isRaw(@NotNull String key) {
        Preconditions.checkNotNull(key, "key cannot be null");
        int index = TextService.KEYS.indexOf(key);
        if (index >= 0) {
            Values layer = this.values.holder(index);
            if (layer != null) {
                return layer.raw(index) instanceof String && !layer.isFormatted(index);
            }
        }
        for (Placeholders scope = this; scope != null; scope = scope.parent) {
            if (scope.extra.containsKey(key)) return scope.rawExtra.contains(key);
        }
        for (Values layer = this.values; layer != null; layer = layer.parent()) {
            for (int i = 0; i < layer.lookupCount(); i++) {
                if (key.startsWith(layer.lookupPrefix(i))) return !layer.isLookupFormatted(i);
            }
        }
        return false;
    }

    /**
     * Resolves every key that starts with a prefix through a function, when no value is registered for the
     * key itself. The function is called each time the key is read, so its values are always current.
     *
     * @param prefix The prefix, such as {@code canvas_}.
     * @param lookup Gives the value of the rest of the key, or null to leave the placeholder as written.
     */
    public void registerLookup(@NotNull String prefix, @NotNull Function<String, String> lookup) {
        Preconditions.checkNotNull(prefix, "prefix cannot be null");
        Preconditions.checkNotNull(lookup, "lookup cannot be null");
        synchronized (this) {
            this.values.lookupFormatted(prefix, lookup);
            this.any = true;
        }
    }

    /**
     * As {@link #registerLookup}, for values that may hold text a player typed: they are placed as written, as with
     * {@link #registerRaw}.
     *
     * @param prefix The prefix, such as {@code canvas_}.
     * @param lookup Gives the value of the rest of the key, or null to leave the placeholder as written.
     */
    public void registerRawLookup(@NotNull String prefix, @NotNull Function<String, String> lookup) {
        Preconditions.checkNotNull(prefix, "prefix cannot be null");
        Preconditions.checkNotNull(lookup, "lookup cannot be null");
        synchronized (this) {
            this.values.lookup(prefix, lookup);
            this.any = true;
        }
    }

    /**
     * Checks if a key is present in this scope or any of its parent scopes.
     *
     * @param key the key to check for
     * @return true if the key is present, false otherwise
     */
    public boolean has(@NotNull String key) {
        return this.get(key) != null;
    }

    /**
     * Snapshot of everything visible from this scope (parents first, children override).
     * The returned map is a copy: changing it does not change any scope.
     *
     * @return the visible values, by key
     */
    @NotNull
    public Map<String, String> flatten() {
        List<Placeholders> chain = new ArrayList<>();
        for (Placeholders scope = this; scope != null; scope = scope.parent) chain.add(scope);

        Map<String, String> result = new LinkedHashMap<>();
        for (int i = chain.size() - 1; i >= 0; i--) {
            result.putAll(chain.get(i).extra);
        }
        result.putAll(this.values.flatten());
        return result;
    }

    // ------------------------------------------------------------------ public API (unchanged signatures)

    /**
     * Registers a placeholder in the current scope. A null key is ignored and a null value is stored
     * as an empty string.
     *
     * @param key   the name of the placeholder
     * @param value formatted text written by the server owner or a developer
     */
    public void register(@Nullable String key, @Nullable String value) {
        this.register(key, value, Scope.LOCAL);
    }

    /**
     * Registers a placeholder in the given scope.
     * {@link Scope#PARENT} and {@link Scope#ROOT} fall back to the current scope when there is no parent.
     * A null key is ignored and a null value is stored as an empty string.
     *
     * @param key   the name of the placeholder
     * @param value formatted text written by the server owner or a developer
     * @param scope the scope to write to
     */
    public void register(@Nullable String key, @Nullable String value, @NotNull Scope scope) {
        if (key == null) return;
        Placeholders target = switch (scope) {
            case LOCAL -> this;
            case PARENT -> this.parent != null ? this.parent : this;
            case ROOT -> this.getRoot();
        };
        target.put(key, value == null ? "" : value, true);
    }

    /**
     * Registers text a player typed (an anvil, a dialog input, a command argument) in the current scope: shown
     * exactly as written in a compiled template, never read as colour codes, MiniMessage tags or placeholders, so a
     * player cannot colour a menu or add a click to it. Modifiers still apply ({@code %new_text.max:16%}).
     * {@link #parse(String)} writes it with its {@code %} hidden from PlaceholderAPI (as {@code U+F000}, which
     * zMenu's PlaceholderAPI pass and {@code MenuPlugin#parse} turn back into {@code %}), so a command or a message
     * built as text cannot run a placeholder the player typed. A null key is ignored and a null value is stored as an
     * empty string.
     *
     * @param key   the name of the placeholder
     * @param value text shown as written
     */
    public void registerRaw(@Nullable String key, @Nullable String value) {
        if (key == null) return;
        this.put(key, value == null ? "" : value, false);
    }

    /**
     * Registers a text already rendered (a message rendered before, a translated label) in the current scope: a
     * compiled template inserts it as it is. {@link #parse(String)} reads it as its plain text. A null key is ignored.
     *
     * @param key   the name of the placeholder
     * @param value the component
     */
    public synchronized void registerComponent(@Nullable String key, @NotNull ComponentLike value) {
        if (key == null) return;
        Preconditions.checkNotNull(value, "value cannot be null");
        try {
            this.values.set(key, value);
        } catch (IllegalArgumentException notAPlaceholderName) {
            this.extra.put(key, PlainTextComponentSerializer.plainText().serialize(value.asComponent()));
            this.rawExtra.add(key);
        }
        this.any = true;
    }

    /**
     * Registers a number in the current scope, so number modifiers work on it in a template
     * ({@code %count.comma%}). A null key is ignored.
     *
     * @param key   the name of the placeholder
     * @param value the number
     */
    public synchronized void registerNumber(@Nullable String key, long value) {
        if (key == null) return;
        try {
            this.values.set(key, value);
        } catch (IllegalArgumentException notAPlaceholderName) {
            this.extra.put(key, Long.toString(value));
            this.rawExtra.add(key);
        }
        this.any = true;
    }

    /**
     * Creates a root scope holding one plain text value.
     *
     * @param key   the name of the placeholder
     * @param value text shown as written
     * @return placeholders holding this one value, registered with {@link #registerRaw}
     */
    @NotNull
    public static Placeholders raw(@NotNull String key, @Nullable String value) {
        return new Placeholders().withRaw(key, value);
    }

    /**
     * {@link #registerRaw}, for building values in one expression.
     *
     * @param key   the name of the placeholder
     * @param value text shown as written
     * @return this scope
     */
    @NotNull
    public Placeholders withRaw(@NotNull String key, @Nullable String value) {
        this.registerRaw(key, value);
        return this;
    }

    /**
     * {@link #register}, for building values in one expression: the value is formatted text written by the server
     * owner or a developer.
     *
     * @param key   the name of the placeholder
     * @param value the formatted text
     * @return this scope
     */
    @NotNull
    public Placeholders withFormatted(@NotNull String key, @Nullable String value) {
        this.register(key, value);
        return this;
    }

    /**
     * {@link #registerNumber}, for building values in one expression.
     *
     * @param key   the name of the placeholder
     * @param value the number
     * @return this scope
     */
    @NotNull
    public Placeholders withNumber(@NotNull String key, long value) {
        this.registerNumber(key, value);
        return this;
    }

    /**
     * {@link #registerComponent}, for building values in one expression.
     *
     * @param key   the name of the placeholder
     * @param value the component
     * @return this scope
     */
    @NotNull
    public Placeholders withComponent(@NotNull String key, @NotNull ComponentLike value) {
        this.registerComponent(key, value);
        return this;
    }

    /**
     * Sets a value in this scope: in {@link #values} when a template can name the key (formatted text, or plain text
     * for player input), else in the side map {@link #parse(String)} also reads.
     */
    private synchronized void put(@NotNull String key, @NotNull String value, boolean formatted) {
        try {
            if (formatted) {
                this.values.setFormatted(key, value);
            } else {
                this.values.set(key, value);
            }
        } catch (IllegalArgumentException notAPlaceholderName) {
            this.extra.put(key, value);
            if (formatted) {
                this.rawExtra.remove(key);
            } else {
                this.rawExtra.add(key);
            }
        }
        this.any = true;
    }

    /**
     * Replaces the {@code %key%} placeholders of each line with the values visible from this scope, as
     * {@link #parse(String)} does.
     *
     * @param strings the lines
     * @return a new list with the replaced lines
     */
    @NotNull
    public List<String> parse(@NotNull List<String> strings) {
        Preconditions.checkNotNull(strings, "strings cannot be null");
        List<String> parsed = new ArrayList<>(strings.size());
        for (String string : strings) {
            parsed.add(this.parse(string));
        }
        return parsed;
    }

    /**
     * Replaces the {@code %key%} placeholders of a text with the values visible from this scope, applying their
     * modifiers. Unknown keys are left as written, and the {@code %} of raw values are hidden from PlaceholderAPI.
     * For configured text, prefer a template compiled once and rendered from {@link #values()}.
     *
     * @param string the text
     * @return the text with its placeholders replaced
     */
    @NotNull
    public String parse(@NotNull String string) {
        Preconditions.checkNotNull(string, "string cannot be null");
        if (string.indexOf('%') < 0 || !this.hasAny()) return string;
        return parseInternal(string, this::textValue);
    }

    /**
     * A value as {@link #parse(String)} writes it: a raw value's {@code %} hidden from PlaceholderAPI.
     */
    private @Nullable String textValue(@NotNull String key) {
        String value = this.get(key);
        return value != null && value.indexOf('%') >= 0 && this.isRaw(key) ? value.replace('%', '\uF000') : value;
    }

    /**
     * Copies the placeholders registered in {@code placeholders} (that scope only, not its parents) into this scope.
     *
     * @param placeholders the scope to copy from
     */
    public synchronized void merge(@NotNull Placeholders placeholders) {
        this.values.merge(placeholders.values);
        placeholders.extra.forEach((key, value) -> this.put(key, value, !placeholders.rawExtra.contains(key)));
        this.any |= placeholders.any;
    }

    private boolean hasAny() {
        for (Placeholders scope = this; scope != null; scope = scope.parent) {
            if (scope.any) return true;
        }
        return false;
    }

    /**
     * Parses a string, replacing placeholders with their values.
     *
     * @param input the string to parse
     * @param lookup a function to look up placeholder values
     * @return the parsed string
     */
    private static String parseInternal(String input, Function<String, String> lookup) {
        int length = input.length();
        StringBuilder out = new StringBuilder(length + 16);
        int i = 0;

        while (i < length) {
            char c = input.charAt(i);
            if (c != '%') {
                out.append(c);
                i++;
                continue;
            }

            int end = input.indexOf('%', i + 1);
            if (end < 0) {
                out.append(input, i, length);
                break;
            }

            String resolved = resolve(input.substring(i + 1, end), lookup);
            if (resolved == null) {
                out.append('%');
                i++;
            } else {
                out.append(resolved);
                i = end + 1;
            }
        }
        return out.toString();
    }

    /**
     * Resolves a placeholder token to its value.
     *
     * @param token the token to resolve
     * @param lookup a function to look up placeholder values
     * @return the resolved value, or null if the token is not recognized
     */
    @Nullable
    private static String resolve(String token, Function<String, String> lookup) {
        if (token.isEmpty()) return null;

        String direct = lookup.apply(token);
        if (direct != null) return direct;

        for (int dot = token.lastIndexOf('.'); dot > 0; dot = token.lastIndexOf('.', dot - 1)) {
            String base = lookup.apply(token.substring(0, dot));
            if (base != null) {
                return applyChain(base, token.substring(dot + 1));
            }
        }

        for (Map.Entry<String, Modifier> entry : LEGACY_PREFIXES.entrySet()) {
            String prefix = entry.getKey();
            if (token.startsWith(prefix)) {
                String base = lookup.apply(token.substring(prefix.length()));
                if (base != null) {
                    return applyOne(entry.getValue(), base, NO_ARGS);
                }
            }
        }
        return null;
    }

    @NotNull
    private static String applyChain(String value, String chain) {
        for (String segment : chain.split("\\.", -1)) {
            int colon = segment.indexOf(':');
            String name = (colon < 0 ? segment : segment.substring(0, colon)).toLowerCase(Locale.ROOT);
            String[] args = colon < 0 ? NO_ARGS : segment.substring(colon + 1).split(":", -1);

            Modifier modifier = MODIFIERS.get(name);
            if (modifier == null) return "";

            String result = tryApply(modifier, value, args);
            if (result == null) return "";
            value = result;
        }
        return value;
    }

    @NotNull
    private static String applyOne(Modifier modifier, String value, String[] args) {
        String result = tryApply(modifier, value, args);
        return result == null ? "" : result;
    }

    @Nullable
    private static String tryApply(Modifier modifier, String value, String[] args) {
        try {
            return modifier.apply(value, args);
        } catch (RuntimeException e) {   // bad argument, missing argument, ...
            return null;
        }
    }

    private static Modifier numeric(DoubleFunction<String> function) {
        return (value, args) -> {
            Double number = parseNumber(value);
            return number == null ? null : function.apply(number);
        };
    }

    @Nullable
    private static Double parseNumber(String value) {
        try {
            return Double.parseDouble(value.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Formats a number for display.
     *
     * @param d the number to format
     * @return the formatted string
     */
    private static String formatNumber(double d) {
        return d == Math.rint(d) && Math.abs(d) < 1e15 ? String.valueOf((long) d) : String.valueOf(d);
    }
}