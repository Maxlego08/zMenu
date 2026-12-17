package fr.maxlego08.menu.api.menu.pattern;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.config.SectionSerializable;
import fr.maxlego08.menu.api.menu.option.MenuSettings;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;

/**
 * <p>The Pattern interface represents a list of buttons that can be consistently used in multiple inventories.</p>
 * <p>For example, patterns can be used for decoration, allowing you to reuse the same set of buttons without duplicating code.</p>
 */
public interface Pattern extends SectionSerializable, Keyed {

    /**
     * The key of this pattern in its registry, read from {@link #name()} like a name written in a menu file.
     *
     * @return the key
     */
    @Override
    default @NotNull Key key() {
        return ZMenuKeys.parse(this.name());
    }


    /**
     * Gets the name of this pattern.
     *
     * <p>This is the name that will be used to identify the pattern in the configuration.</p>
     *
     * @return The name of this pattern.
     */
    @NotNull
    String name();

    /**
     * Gets the size of the inventory that this pattern is intended for.
     *
     * <p>If the pattern does not support multi-page inventories (i.e. {@link #enableMultiPage()} returns false), this method must return the size of the inventory that the pattern is intended for.</p>
     *
     * <p>If the pattern does support multi-page inventories, this method can return any positive number, and the pattern will be distributed across as many pages as necessary.</p>
     *
     * @return The size of the inventory that this pattern is intended for.
     */
    int inventorySize();

    /**
     * Gets the buttons that are a part of this pattern.
     *
     * <p>This method should return all the buttons that make up this pattern.</p>
     *
     * @return The buttons that make up this pattern.
     */
    @NotNull
    Collection<Button> buttons();

    /**
     * Indicates whether the pattern supports multi-page inventories.
     * <p>
     * If this method returns true, the pattern will be able to be used in inventories of any size, and the buttons will be distributed across as many pages as necessary.
     * <p>
     * Otherwise, the pattern can only be used in inventories of the size returned by {@link #inventorySize()}.
     *
     * @return Whether the pattern supports multi-page inventories.
     */
    boolean enableMultiPage();

    /**
     * Returns the settings of the pattern.
     *
     * @return the settings written in the {@code settings} section of the pattern, given to the menus using it; a
     * menu's own settings win
     */
    @NotNull
    default MenuSettings settings() {
        return MenuSettings.EMPTY;
    }

    /**
     * Writes this pattern in the format the pattern loader reads.
     *
     * @param section The section to write into, usually the root of the file.
     * @throws UnsupportedOperationException If one of its buttons cannot be serialized.
     */
    @Override
    default void serialize(@NotNull ConfigurationSection section) {
        section.set("name", this.name());
        section.set("size", this.inventorySize());
        if (this.enableMultiPage()) section.set("enable-multi-page", true);

        ConfigurationSection itemsSection = section.createSection("items");
        int index = 0;
        for (Button button : this.buttons()) {
            String key = button.getName() == null || itemsSection.contains(button.getName()) ? "button-" + index : button.getName();
            button.serialize(itemsSection.createSection(key), this.inventorySize());
            index++;
        }
    }

}
