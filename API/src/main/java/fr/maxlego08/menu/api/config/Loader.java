package fr.maxlego08.menu.api.config;

import fr.maxlego08.menu.api.config.load.LoadContext;
import fr.maxlego08.menu.api.exception.InventoryException;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/**
 * Generic loader interface for loading/saving plugin objects out of YAML configuration files.
 *
 * @param <T> Type of object handled by this loader.
 */
public interface Loader<T> {

    /**
     * Loads an object from one section of a file.
     *
     * @param context the section, with the file, its owner, the menu being loaded and its button defaults
     * @return The loaded object.
     * @throws InventoryException If there is an error while loading the object.
     */
    T load(@NotNull LoadContext context) throws InventoryException;

    /**
     * Writes an object into a configuration section, in the same format {@link #load} reads.
     * <p>
     * By default the object serializes itself through {@link SectionSerializable}; prefer calling
     * that directly. A loader overrides this only when serializing needs something the object does
     * not know, or for types it cannot change.
     * <p>
     * This method never writes to disk, so serializers can call each other freely; the caller saves the file once.
     *
     * @param object The object to serialize.
     * @param section The section to write the object's keys into.
     * @param objects Additional parameters that might be needed for serializing.
     * @throws UnsupportedOperationException If the object cannot be serialized.
     */
    default void serialize(@NotNull T object, @NotNull ConfigurationSection section, Object... objects) {
        if (object instanceof SectionSerializable serializable) {
            serializable.serialize(section);
            return;
        }
        throw new UnsupportedOperationException(object.getClass().getName() + " cannot be serialized");
    }

}
