package fr.maxlego08.menu.api.menu.option;

import com.google.common.base.Preconditions;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.menu.Menu;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * Another menu opened instead of a menu for Bedrock players, read from the {@code inventory-replacement} section.
 *
 * @param inventoryName the name of the menu that replaces it
 * @param plugin        the plugin that owns that menu, {@value #DEFAULT_PLUGIN} when null or empty
 * @param pages         the pages the replacement applies to, empty for every page
 * @param mode          the kind of menu that replaces it
 */
public record InventoryReplacement(String inventoryName, String plugin, List<Integer> pages, InventoryReplacementMode mode) {
    /**
     * The plugin used when none is given.
     */
    public static final String DEFAULT_PLUGIN = "zMenu";
    /**
     * The mode used when none is given.
     */
    public static final InventoryReplacementMode DEFAULT_MODE = InventoryReplacementMode.CUMULUS;


    /**
     * A replacement by a Bedrock form ({@link #DEFAULT_MODE}).
     *
     * @param inventoryName the name of the menu that replaces it
     * @param plugin        the plugin that owns that menu
     * @param pages         the pages the replacement applies to, empty for every page
     */
    public InventoryReplacement(String inventoryName, String plugin, List<Integer> pages) {
        this(inventoryName, plugin, pages, DEFAULT_MODE);
    }

    /**
     * Creates a replacement.
     *
     * @param inventoryName the name of the menu that replaces it
     * @param plugin        the plugin that owns that menu, {@value #DEFAULT_PLUGIN} when null or empty
     * @param pages         the pages the replacement applies to, empty for every page
     * @param mode          the kind of menu that replaces it
     */
    public InventoryReplacement(String inventoryName, String plugin, List<Integer> pages, InventoryReplacementMode mode) {
        this.inventoryName = inventoryName;
        this.plugin = plugin == null || plugin.equalsIgnoreCase("") ? DEFAULT_PLUGIN : plugin;
        this.pages = pages;
        this.mode = mode;
    }

    /**
     * Tells whether this replacement names a menu and applies to one of its pages.
     *
     * @param inventory the menu being opened
     * @param page      the page being opened
     * @return true when the menu has the key of {@link #plugin()} and {@link #inventoryName()}, and the page is one of
     * {@link #pages()} (or there are none)
     */
    public boolean shouldTrigger(Menu inventory, int page) {

        if (this.inventoryName == null || !inventory.key().equals(ZMenuKeys.fileKey(this.plugin, this.inventoryName))) {
            return false;
        }

        // Page
        return this.pages.isEmpty() || this.pages.contains(page);
    }

    /**
     * Writes this replacement to a section, leaving out the default values.
     *
     * @param section the {@code inventory-replacement} section
     */
    public void serialize(@NotNull ConfigurationSection section) {
        section.set("name", this.inventoryName);
        if (!DEFAULT_PLUGIN.equals(this.plugin)) section.set("plugin", this.plugin);
        if (!this.pages.isEmpty()) section.set("pages", this.pages);
        if (!DEFAULT_MODE.equals(this.mode)) section.set("mode", this.mode.name());
    }

    /**
     * Reads a replacement from a section.
     *
     * @param section the {@code inventory-replacement} section
     * @return the replacement, or null when the section has no {@code name}
     * @throws IllegalArgumentException when the {@code mode} is unknown
     */
    @Nullable
    public static InventoryReplacement deserialize(@NotNull ConfigurationSection section) {
        Preconditions.checkNotNull(section, "ConfigurationSection cannot be null");
        String name = section.getString("name");
        if (name == null || name.isEmpty()) {
            return null;
        }
        String plugin = section.getString("plugin", DEFAULT_PLUGIN);
        List<Integer> pages = section.getIntegerList("pages");
        InventoryReplacementMode mode = InventoryReplacementMode.valueOf(section.getString("mode", DEFAULT_MODE.name()).trim().toUpperCase(Locale.ROOT));
        return new InventoryReplacement(name, plugin, pages, mode);
    }

    /**
     * The kind of menu a replacement opens.
     */
    public enum InventoryReplacementMode {
        /**
         * A Bedrock form (Cumulus).
         */
        CUMULUS,
        /**
         * A chest menu.
         */
        CHEST
    }
}