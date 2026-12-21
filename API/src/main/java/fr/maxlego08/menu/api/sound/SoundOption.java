package fr.maxlego08.menu.api.sound;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Allows you to manage a sound
 */
public interface SoundOption {

    /**
     * Returns the pitch of the sound.
     *
     * @return pitch
     */
	float getPitch();

    /**
     * Returns the volume of the sound.
     *
     * @return volume
     */
	float getVolume();

    /**
     * Plays the sound for an entity.
     *
     * @param entity to play the sound
     */
    void play(@NotNull Entity entity);

    /**
     * Tells whether the sound is a custom sound of a resource pack rather than a vanilla sound.
     *
     * @return true for a custom sound
     */
    boolean isCustom();

    /**
     * Returns the sound's name.
     *
     * @return the sound as written in the configuration: the custom sound key for a custom sound,
     * otherwise the name of the sound; null when there is no sound
     */
    @Nullable
    String getSoundName();

    /**
     * Returns the sound category.
     *
     * @return the name of the category the sound plays in, {@code MASTER} by default
     */
    @NotNull
    String getCategoryName();

    /**
     * Writes this sound with the keys the sound loaders read: {@code sound}, {@code pitch},
     * {@code volume} and {@code sound-category}. Values equal to their default are left out.
     *
     * @param map The map to write into.
     */
    default void serialize(@NotNull Map<String, Object> map) {
        String soundName = this.getSoundName();
        if (soundName != null) map.put("sound", soundName);
        if (this.getPitch() != 1f) map.put("pitch", this.getPitch());
        if (this.getVolume() != 1f) map.put("volume", this.getVolume());
        if (!"MASTER".equals(this.getCategoryName())) map.put("sound-category", this.getCategoryName());
    }

    /**
     * Writes this sound into a section of its own, with the keys of {@link #serialize(Map)}.
     *
     * @param section The section to write into.
     */
    default void serialize(@NotNull ConfigurationSection section) {
        Map<String, Object> map = new LinkedHashMap<>();
        this.serialize(map);
        map.forEach(section::set);
    }

}
