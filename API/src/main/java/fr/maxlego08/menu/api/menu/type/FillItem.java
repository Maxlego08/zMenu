package fr.maxlego08.menu.api.menu.type;

import fr.maxlego08.menu.api.item.MenuItem;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * The item put in every slot of a chest menu before its buttons.
 *
 * @param item     the item
 * @param useCache whether the built item may come from its cache, the {@code use-cache} key
 * @since 1.2.0.0
 */
public record FillItem(@NotNull MenuItem item, boolean useCache) {

    /**
     * Checks the item.
     *
     * @param item     the item
     * @param useCache whether the built item may come from its cache
     * @throws NullPointerException when the item is null
     */
    public FillItem {
        Objects.requireNonNull(item, "item");
    }

    /**
     * Writes the item and its {@code use-cache} key when it is not the default.
     *
     * @param section the {@code fill-item} section
     */
    public void serialize(@NotNull ConfigurationSection section) {
        this.item.serialize(section);
        if (!this.useCache) section.set("use-cache", false);
    }
}
