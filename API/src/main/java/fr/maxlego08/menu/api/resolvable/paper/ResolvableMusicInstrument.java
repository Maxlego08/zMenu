package fr.maxlego08.menu.api.resolvable.paper;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.meta.ZMusicInstrument;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableNamespacedKey;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableRegistryEntry;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableSound;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableFloat;
import net.kyori.adventure.text.Component;
import org.bukkit.MusicInstrument;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A goat horn instrument: either a registered instrument, or a custom one built from its parts (all required to
 * resolve).
 */
public final class ResolvableMusicInstrument implements Resolvable<MusicInstrument> {
    private final ResolvableNamespacedKey key;
    private final ResolvableFloat duration;
    private final ResolvableFloat range;
    private final ResolvableComponent description;
    private final ResolvableSound soundEvent;

    private final ResolvableRegistryEntry<MusicInstrument> instrumentEntry;

    /**
     * Creates a custom instrument; it resolves to null unless every part resolves.
     *
     * @param key         the instrument key
     * @param duration    the use duration, in seconds
     * @param range       the range the sound is heard from, in blocks
     * @param description the description shown in the tooltip
     * @param soundEvent  the sound played
     */
    public ResolvableMusicInstrument(@Nullable ResolvableNamespacedKey key, @Nullable ResolvableFloat duration, @Nullable ResolvableFloat range, @Nullable ResolvableComponent description, @Nullable ResolvableSound soundEvent) {
        this.key = key;
        this.duration = duration;
        this.range = range;
        this.description = description;
        this.soundEvent = soundEvent;
        this.instrumentEntry = null;
    }

    /**
     * Creates a registered instrument.
     *
     * @param instrumentEntry the instrument registry entry
     */
    public ResolvableMusicInstrument(@NotNull ResolvableRegistryEntry<MusicInstrument> instrumentEntry) {
        this.key = null;
        this.duration = null;
        this.range = null;
        this.description = null;
        this.soundEvent = null;
        this.instrumentEntry = instrumentEntry;
    }

    @Override
    public @Nullable MusicInstrument resolve(@NotNull BuildContext context) {
        if (this.instrumentEntry != null) {
            return this.instrumentEntry.resolve(context);
        }
        NamespacedKey namespacedKey = Resolvable.resolve(context, this.key);
        Float resolvedDuration = Resolvable.resolve(context, this.duration);
        Float resolvedRange = Resolvable.resolve(context, this.range);
        Component resolvedDescription = Resolvable.resolve(context, this.description);
        Sound resolvedSoundEvent = Resolvable.resolve(context, this.soundEvent);

        if (namespacedKey == null || resolvedDuration == null || resolvedRange == null || resolvedDescription == null || resolvedSoundEvent == null) {
            return null;
        }

        return new ZMusicInstrument(namespacedKey, resolvedDuration, resolvedRange, resolvedDescription, resolvedSoundEvent);
    }

    @Override
    public @Nullable Object serialize() {
        if (this.instrumentEntry != null) {
            return this.instrumentEntry.serialize();
        }
        Map<String, Object> map = new LinkedHashMap<>();
        if (this.description != null) map.put("description", this.description.serialize());
        if (this.duration != null) map.put("use-duration", this.duration.serialize());
        if (this.range != null) map.put("range", this.range.serialize());
        if (this.soundEvent != null) {
            map.put("sound-event", this.soundEvent.serialize());
        } else if (this.key != null) {
            map.put("sound-event", this.key.serialize());
        }
        return map;
    }
}
