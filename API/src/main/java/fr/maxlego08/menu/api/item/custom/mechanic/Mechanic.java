package fr.maxlego08.menu.api.item.custom.mechanic;

import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * A mechanic attached to one custom item, created by its {@link MechanicFactory} from the item's mechanic section.
 *
 * @param <T> the factory type
 */
@SuppressWarnings("unused")
public abstract class Mechanic<T extends MechanicFactory<?>> {
    private final ConfigurationSection mechanicSection;
    private final T mechanicFactory;
    private final String itemId;

    /**
     * Creates the mechanic.
     *
     * @param itemId          the id of the custom item
     * @param mechanicFactory the factory that created it
     * @param mechanicSection the configuration of the mechanic in the item file
     */
    public Mechanic(@NotNull final String itemId, @NotNull final T mechanicFactory,@NotNull final ConfigurationSection mechanicSection) {
        this.mechanicFactory = mechanicFactory;
        this.mechanicSection = mechanicSection;
        this.itemId = itemId;
    }

    /**
     * Returns the configuration of the mechanic in the item file.
     *
     * @return the section
     */
    @Contract(pure = true)
    @NotNull
    public ConfigurationSection getMechanicSection() {
        return this.mechanicSection;
    }

    /**
     * Returns the factory that created the mechanic.
     *
     * @return the factory
     */
    @Contract(pure = true)
    @NotNull
    public T getMechanicFactory() {
        return this.mechanicFactory;
    }

    /**
     * Returns the id of the custom item.
     *
     * @return the item id
     */
    @Contract(pure = true)
    @NotNull
    public String getItemId() {
        return this.itemId;
    }
}
