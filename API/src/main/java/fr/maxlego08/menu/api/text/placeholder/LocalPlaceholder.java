package fr.maxlego08.menu.api.text.placeholder;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.registry.KeyedRegistry;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.registry.WritableRegistry;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LocalPlaceholder {

    /**
     * static Singleton instance.
     */
    private static volatile LocalPlaceholder instance;
    private final String prefix = "zmenu";
    private final Pattern pattern = Pattern.compile("[%]"+this.prefix+"_([^%]+)[%]");
    /**
     * Placeholders registered before zMenu's registries exist; moved into {@link Registries#PLACEHOLDER} once they do.
     */
    private final List<AutoPlaceholder> pending = new ArrayList<>();
    private MenuPlugin plugin;

    /**
     * Private constructor for singleton.
     */
    private LocalPlaceholder() {
    }

    /**
     * Return a singleton instance of ZPlaceholderApi.
     */
    public static LocalPlaceholder getInstance() {
        // Double lock for thread safety.
        if (instance == null) {
            synchronized (LocalPlaceholder.class) {
                if (instance == null) {
                    instance = new LocalPlaceholder();
                }
            }
        }
        return instance;
    }

    /**
     * Registers a {@code %zmenu_<startWith>...%} placeholder for zMenu, in {@link Registries#PLACEHOLDER}. An addon should
     * register in that registry itself (through {@link fr.maxlego08.menu.api.MenuPlugin#registerAddon}) so its
     * placeholders are removed when it disables. A prefix already registered keeps its first placeholder, as before.
     */
    public synchronized void register(String startWith, BiFunction<OfflinePlayer, String, String> biConsumer) {
        this.pending.add(new AutoPlaceholder(startWith, biConsumer));
        this.flush();
    }

    /**
     * @return the placeholder registry, once zMenu has created it
     */
    private @Nullable KeyedRegistry<AutoPlaceholder> registry() {
        if (this.plugin == null || this.plugin.getInventoryManager() == null) return null;
        try {
            return this.plugin.getInventoryManager().getRegistries().registry(Registries.PLACEHOLDER);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private synchronized void flush() {
        if (this.pending.isEmpty() || this.registry() == null) return;
        WritableRegistry<AutoPlaceholder> writable = this.plugin.getInventoryManager().getRegistries().writable(Registries.PLACEHOLDER);
        for (AutoPlaceholder placeholder : this.pending) {
            if (!writable.contains(placeholder.key())) {
                writable.register(this.plugin.getName(), placeholder);
            }
        }
        this.pending.clear();
    }

    /**
     * @param offlinePlayer
     * @param placeholder
     * @return replaced string
     */
    public String setPlaceholders(OfflinePlayer offlinePlayer, String placeholder) {

        if (placeholder == null || !placeholder.contains("%")) {
            return placeholder;
        }

        Matcher matcher = this.pattern.matcher(placeholder);
        while (matcher.find()) {
            String stringPlaceholder = matcher.group(0);

            String regex = matcher.group(1);
            String replace = this.onRequest(offlinePlayer, regex);

            if (replace != null) {
                placeholder = placeholder.replace(stringPlaceholder, replace);
            }
        }

        return placeholder;
    }

    public List<String> setPlaceholders(OfflinePlayer offlinePlayer, List<String> lore) {
        if (lore == null) {
            return null;
        }
        List<String> parsed = new ArrayList<>(lore.size());
        for (String entry : lore) {
            parsed.add(this.setPlaceholders(offlinePlayer, entry));
        }
        return parsed;
    }

    /**
     * Resolves {@code %zmenu_<string>%} with the placeholder of the longest prefix {@code string} starts with, so
     * {@code pagination_page_one_indexed_} wins over {@code pagination_page_}; the rest of {@code string} is its argument.
     *
     * @return the value, or {@code null} when no placeholder matches
     */
    public String onRequest(OfflinePlayer offlinePlayer, String string) {

        this.flush();
        KeyedRegistry<AutoPlaceholder> registry = this.registry();
        List<AutoPlaceholder> placeholders;
        synchronized (this) {
            placeholders = registry == null ? List.copyOf(this.pending) : registry.values();
        }
        AutoPlaceholder best = null;
        for (AutoPlaceholder autoPlaceholder : placeholders) {
            String startWith = autoPlaceholder.startWith();
            if (string.startsWith(startWith) && (best == null || startWith.length() > best.startWith().length())) {
                best = autoPlaceholder;
            }
        }

        return best == null ? null : best.accept(offlinePlayer, string.substring(best.startWith().length()));
    }

    public String getPrefix() {
        return this.prefix;
    }

    public MenuPlugin getPlugin() {
        return this.plugin;
    }

    /**
     * Set plugin instance
     *
     * @param plugin
     */
    public void setPlugin(MenuPlugin plugin) {
        this.plugin = plugin;
    }

}
