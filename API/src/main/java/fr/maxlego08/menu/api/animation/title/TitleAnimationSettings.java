package fr.maxlego08.menu.api.animation.title;

import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.TemplateList;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * Immutable settings of a title animation: its frames, compiled once, its timing and its behaviour.
 */
public final class TitleAnimationSettings {

    private final TemplateList frames;
    private final int cycles;
    private final int initialDelay;
    private final int interval;
    private final TimeUnit timeUnit;
    private final boolean showItemsAfterAnimation;
    private final int itemUpdateInterval;

    /**
     * Creates the settings.
     *
     * @param titles                 the frames as written, compiled once
     * @param cycles                  how many times the animation runs; -1 for no end
     * @param initialDelay            the delay before the first frame, in {@code timeUnit}
     * @param interval                the time between two frames, in {@code timeUnit}
     * @param timeUnit                the unit of the delay and the interval
     * @param showItemsAfterAnimation whether the items are shown once the animation ends
     * @param itemUpdateInterval      every how many frames the items are sent again
     */
    public TitleAnimationSettings(@NotNull List<@NotNull String> titles, int cycles, int initialDelay, int interval, @NotNull TimeUnit timeUnit,
                                  boolean showItemsAfterAnimation, int itemUpdateInterval) {
        this.frames = TextService.get().flow().compileList(Objects.requireNonNull(titles, "titles cannot be null"));
        this.cycles = cycles;
        this.initialDelay = initialDelay;
        this.interval = interval;
        this.timeUnit = Objects.requireNonNull(timeUnit, "timeUnit cannot be null");
        this.showItemsAfterAnimation = showItemsAfterAnimation;
        this.itemUpdateInterval = itemUpdateInterval;
    }

    /**
     * Returns the frames.
     *
     * @return the frames, compiled once, rendered for the player at each frame
     */
    public @NotNull TemplateList frames() {
        return this.frames;
    }

    /**
     * Returns how many times the animation runs.
     *
     * @return the cycles; -1 for no end
     */
    public int cycles() {
        return this.cycles;
    }

    /**
     * Returns the delay before the first frame.
     *
     * @return the delay, in {@link #timeUnit()}
     */
    public int initialDelay() {
        return this.initialDelay;
    }

    /**
     * Returns the time between two frames.
     *
     * @return the interval, in {@link #timeUnit()}
     */
    public int interval() {
        return this.interval;
    }

    /**
     * Returns the unit of the delay and the interval.
     *
     * @return the time unit
     */
    public @NotNull TimeUnit timeUnit() {
        return this.timeUnit;
    }

    /**
     * Returns whether the items are shown only once the animation ends.
     *
     * @return true to show the items at the end
     */
    public boolean showItemsAfterAnimation() {
        return this.showItemsAfterAnimation;
    }

    /**
     * Returns every how many frames the items are sent again; 0 or less never sends them during the animation.
     *
     * @return the item update interval, in frames
     */
    public int itemUpdateInterval() {
        return this.itemUpdateInterval;
    }

    /**
     * Writes these settings in the format {@link TitleAnimationLoader} reads, leaving out values at their default.
     *
     * @param section the section to write into
     */
    public void serialize(@NotNull ConfigurationSection section) {
        section.set("titles", TextService.sources(this.frames));
        if (this.cycles != -1) section.set("cycles", this.cycles);
        if (this.initialDelay != 20) section.set("initial-delay", this.initialDelay);
        if (this.interval != 20) section.set("interval", this.interval);
        if (this.timeUnit != TimeUnit.SECONDS) section.set("time-unit", this.timeUnit.name());
        if (this.showItemsAfterAnimation) section.set("show-items-after-animation", true);
        if (this.itemUpdateInterval != 1) section.set("item-update-interval", this.itemUpdateInterval);
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof TitleAnimationSettings settings && this.cycles == settings.cycles
                && this.initialDelay == settings.initialDelay && this.interval == settings.interval && this.timeUnit == settings.timeUnit
                && this.showItemsAfterAnimation == settings.showItemsAfterAnimation && this.itemUpdateInterval == settings.itemUpdateInterval
                && TextService.sources(this.frames).equals(TextService.sources(settings.frames));
    }

    @Override
    public int hashCode() {
        return Objects.hash(TextService.sources(this.frames), this.cycles, this.initialDelay, this.interval, this.timeUnit, this.showItemsAfterAnimation, this.itemUpdateInterval);
    }

    @Override
    public String toString() {
        return "TitleAnimationSettings[titles=" + TextService.sources(this.frames) + ", cycles=" + this.cycles + ", initialDelay=" + this.initialDelay + ", interval="
                + this.interval + ", timeUnit=" + this.timeUnit + ", showItemsAfterAnimation=" + this.showItemsAfterAnimation
                + ", itemUpdateInterval=" + this.itemUpdateInterval + "]";
    }
}
