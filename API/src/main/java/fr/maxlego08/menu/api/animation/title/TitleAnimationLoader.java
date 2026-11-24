package fr.maxlego08.menu.api.animation.title;

import fr.maxlego08.menu.api.config.Loader;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Loader for title animation configurations, reading settings for how animated titles should display in inventories.
 * Handles delays, intervals, cycles, item updates, and more.
 * Registered in {@link fr.maxlego08.menu.api.registry.Registries#TITLE_ANIMATION} by its {@link #key()}, which the
 * {@code title-animation.plugin} of a menu names as {@link fr.maxlego08.menu.api.ZMenuKeys#parse(String)} reads it.
 */
public abstract class TitleAnimationLoader implements Loader<TitleAnimation>, Keyed {

    private final Key key;

    protected List<String> titles = new ArrayList<>();
    protected TimeUnit timeUnit = TimeUnit.SECONDS;
    protected int initialDelay = 20;
    protected int interval = 20;
    protected int cycles = -1;
    protected boolean showItemsAfterAnimation = false;
    protected int itemUpdateInterval = 1;

    /**
     * @param key the key menus name this loader by, such as {@code zmenu:packet_events} for {@code packet-events}
     */
    protected TitleAnimationLoader(@NotNull Key key) {
        this.key = key;
    }

    @Override
    public @NotNull Key key() {
        return this.key;
    }

    @NotNull
    protected TitleAnimationSettings loadSettings(@NotNull YamlConfiguration configuration, @NotNull String path) {
        this.titles = configuration.getStringList(path + "titles");
        this.cycles = configuration.getInt(path + "cycles", -1);
        this.initialDelay = configuration.getInt(path + "initial-delay", 20);
        this.interval = configuration.getInt(path + "interval", 20);
        this.showItemsAfterAnimation = configuration.getBoolean(path + "show-items-after-animation", false);
        this.itemUpdateInterval = configuration.getInt(path + "item-update-interval", 1);
        try {
            this.timeUnit = TimeUnit.valueOf(configuration.getString(path + "time-unit", "SECONDS").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            this.timeUnit = TimeUnit.SECONDS;
        }
        return new TitleAnimationSettings(this.titles, this.cycles, this.initialDelay, this.interval, this.timeUnit, this.showItemsAfterAnimation, this.itemUpdateInterval);
    }
}
