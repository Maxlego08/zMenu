package fr.maxlego08.menu.placeholder;

import fr.maxlego08.menu.api.registry.RegistryListener;
import fr.maxlego08.menu.api.registry.reload.ReloadReport;
import fr.maxlego08.menu.api.text.placeholder.PlaceholderContext;
import fr.maxlego08.menu.api.text.placeholder.PlaceholderService;
import fr.maxlego08.menu.api.text.placeholder.PlaceholderValue;
import fr.maxlego08.menu.api.text.placeholder.ZMenuPlaceholder;
import net.kyori.adventure.key.Key;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Finds placeholders through an index of the registry, built again on each change: a map of the exact names, a map of
 * the prefixes and their lengths from the longest, so a key is found with one lookup per length instead of a scan of
 * every placeholder. Reads take no lock.
 */
public final class ZPlaceholderService implements PlaceholderService, RegistryListener<ZMenuPlaceholder> {

    private static final String PREFIX = "%zmenu_";

    private final Supplier<Collection<ZMenuPlaceholder>> placeholders;
    private final Logger logger;
    private final Set<Key> failed = ConcurrentHashMap.newKeySet();
    private volatile Index index = Index.EMPTY;

    /**
     * @param placeholders reads the placeholders of the registry
     * @param logger       where the error of a placeholder is logged, once per placeholder
     */
    public ZPlaceholderService(@NotNull Supplier<Collection<ZMenuPlaceholder>> placeholders, @NotNull Logger logger) {
        this.placeholders = placeholders;
        this.logger = logger;
        this.rebuild();
    }

    /**
     * Builds the index again from the registry.
     */
    public synchronized void rebuild() {
        Map<String, ZMenuPlaceholder> exact = new HashMap<>();
        Map<String, ZMenuPlaceholder> prefixes = new HashMap<>();
        TreeSet<Integer> lengths = new TreeSet<>();
        for (ZMenuPlaceholder placeholder : this.placeholders.get()) {
            String name = placeholder.name();
            if (placeholder.match() == ZMenuPlaceholder.Match.EXACT) {
                exact.putIfAbsent(name, placeholder);
            } else if (prefixes.putIfAbsent(name, placeholder) == null) {
                lengths.add(name.length());
            }
        }
        int[] descending = lengths.descendingSet().stream().mapToInt(Integer::intValue).toArray();
        this.index = new Index(Map.copyOf(exact), Map.copyOf(prefixes), descending);
    }

    @Override
    public @Nullable ZMenuPlaceholder find(@NotNull String key) {
        return this.index.find(key);
    }

    @Override
    public @NotNull PlaceholderValue resolve(@NotNull String key, @Nullable OfflinePlayer player) {
        ZMenuPlaceholder placeholder = this.index.find(key);
        if (placeholder == null) return PlaceholderValue.none();
        if (player == null && placeholder.needsPlayer()) return PlaceholderValue.text(placeholder.withoutPlayer());
        String argument = placeholder.match() == ZMenuPlaceholder.Match.PREFIX ? key.substring(placeholder.name().length()) : "";
        try {
            return placeholder.resolve(new PlaceholderContext(player, argument));
        } catch (RuntimeException | LinkageError exception) {
            if (this.failed.add(placeholder.key())) {
                this.logger.log(Level.WARNING, "The placeholder %zmenu_" + key + "% failed; it is left as written (logged once for " + placeholder.key().asString() + ")", exception);
            }
            return PlaceholderValue.none();
        }
    }

    /**
     * Reads the text once: each {@code %zmenu_<key>%} with a value is replaced, the others are copied as written and
     * the reading goes on after them. A {@code %zmenu_} not followed by a key and a closing {@code %} is copied as
     * written.
     */
    @Override
    public @Nullable String parse(@Nullable String text, @Nullable OfflinePlayer player) {
        if (text == null) return null;
        int start = text.indexOf(PREFIX);
        if (start < 0) return text;

        StringBuilder builder = new StringBuilder(text.length() + 16);
        int copied = 0;
        while (start >= 0) {
            int keyStart = start + PREFIX.length();
            int end = text.indexOf('%', keyStart);
            if (end < 0) break;
            if (end == keyStart) {
                start = text.indexOf(PREFIX, start + 1);
                continue;
            }
            String value = this.resolve(text.substring(keyStart, end), player).asText();
            if (value != null) {
                builder.append(text, copied, start).append(value);
                copied = end + 1;
            }
            start = text.indexOf(PREFIX, end + 1);
        }
        if (copied == 0) return text;
        return builder.append(text, copied, text.length()).toString();
    }

    @Override
    public void onRegister(@NotNull Key key, @NotNull ZMenuPlaceholder value, @NotNull String owner) {
        this.rebuild();
    }

    @Override
    public void onReplace(@NotNull Key key, @NotNull ZMenuPlaceholder previous, @NotNull ZMenuPlaceholder value, @NotNull String owner) {
        this.rebuild();
    }

    @Override
    public void onUnregister(@NotNull Key key, @NotNull ZMenuPlaceholder value) {
        this.rebuild();
    }

    @Override
    public void onReload(@NotNull ReloadReport report) {
        this.rebuild();
    }

    /**
     * @param exact          the exact placeholders, by name
     * @param prefixes       the prefix placeholders, by name
     * @param prefixLengths  the lengths of the prefixes, from the longest
     */
    private record Index(Map<String, ZMenuPlaceholder> exact, Map<String, ZMenuPlaceholder> prefixes, int[] prefixLengths) {

        private static final Index EMPTY = new Index(Map.of(), Map.of(), new int[0]);

        private @Nullable ZMenuPlaceholder find(String key) {
            ZMenuPlaceholder placeholder = this.exact.get(key);
            if (placeholder != null) return placeholder;
            int length = key.length();
            for (int prefixLength : this.prefixLengths) {
                if (prefixLength > length) continue;
                placeholder = this.prefixes.get(prefixLength == length ? key : key.substring(0, prefixLength));
                if (placeholder != null) return placeholder;
            }
            return null;
        }
    }
}
