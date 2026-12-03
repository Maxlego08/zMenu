package fr.maxlego08.menu.api.text.placeholder;

import fr.maxlego08.menu.api.MenuPlugin;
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
    private volatile boolean hasPending;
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
        this.hasPending = true;
        this.flush();
    }

    /**
     * @return the placeholder service, once zMenu has created it
     */
    private @Nullable PlaceholderService service() {
        if (this.plugin == null || this.plugin.getInventoryManager() == null) return null;
        return this.plugin.getInventoryManager().getPlaceholderService();
    }

    private void flush() {
        if (!this.hasPending) return;
        synchronized (this) {
            if (this.pending.isEmpty() || this.service() == null) return;
            WritableRegistry<ZMenuPlaceholder> writable = this.plugin.getInventoryManager().getRegistries().writable(Registries.PLACEHOLDER);
            for (AutoPlaceholder placeholder : this.pending) {
                if (!writable.contains(placeholder.key())) {
                    writable.register(this.plugin.getName(), placeholder);
                }
            }
            this.pending.clear();
            this.hasPending = false;
        }
    }

    /**
     * Replaces the {@code %zmenu_…%} placeholders of a text, through {@link PlaceholderService#parse} once zMenu is
     * enabled.
     *
     * @param offlinePlayer the player, or null
     * @param placeholder   the text
     * @return the text with the values
     */
    public String setPlaceholders(OfflinePlayer offlinePlayer, String placeholder) {

        if (placeholder == null || !placeholder.contains("%")) {
            return placeholder;
        }

        this.flush();
        PlaceholderService service = this.service();
        if (service != null) return service.parse(placeholder, offlinePlayer);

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
        PlaceholderService service = this.service();
        if (service != null) return service.resolve(string, offlinePlayer).asText();

        List<AutoPlaceholder> placeholders;
        synchronized (this) {
            placeholders = List.copyOf(this.pending);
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
