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

    /**
     * The frames last read by {@link #loadSettings(YamlConfiguration, String)}.
     */
    protected List<String> titles = new ArrayList<>();
    /**
     * The unit of the delay and interval last read; {@link TimeUnit#SECONDS} by default.
     */
    protected TimeUnit timeUnit = TimeUnit.SECONDS;
    /**
     * The delay before the first frame last read, in {@link #timeUnit}.
     */
    protected int initialDelay = 20;
    /**
     * The time between two frames last read, in {@link #timeUnit}.
     */
    protected int interval = 20;
    /**
     * How many times the animation runs, as last read; -1 for no end.
     */
    protected int cycles = -1;
    /**
     * Whether the items are shown only once the animation ends, as last read.
     */
    protected boolean showItemsAfterAnimation = false;
    /**
     * Every how many frames the items are sent again, as last read.
     */
    protected int itemUpdateInterval = 1;

    /**
     * Creates the loader.
     *
     * @param key the key menus name this loader by, such as {@code zmenu:packet_events} for {@code packet-events}
     */
    protected TitleAnimationLoader(@NotNull Key key) {
        this.key = key;
    }

    @Override
    public @NotNull Key key() {
        return this.key;
    }

    /**
     * Reads the common keys of a {@code title-animation} section ({@code titles}, {@code cycles}, {@code initial-delay},
     * {@code interval}, {@code time-unit}, {@code show-items-after-animation}, {@code item-update-interval}) and stores
     * them in the fields too. An unknown {@code time-unit} falls back to seconds.
     *
     * @param configuration the menu file
     * @param path          the path of the section, ending with a dot
     * @return the settings read
     */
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
