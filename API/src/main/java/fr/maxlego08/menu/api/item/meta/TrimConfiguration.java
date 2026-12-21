package fr.maxlego08.menu.api.item.meta;

import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * The armor trim of a menu item.
 */
public class TrimConfiguration {
    private boolean enable;
    private TrimMaterial material;
    private TrimPattern pattern;

    // Constructeur
    /**
     * Creates the trim configuration.
     *
     * @param enable   whether the trim is applied
     * @param material the trim material
     * @param pattern  the trim pattern
     */
    public TrimConfiguration(boolean enable, @NotNull TrimMaterial material,@NotNull TrimPattern pattern) {
        this.enable = enable;
        this.material = material;
        this.pattern = pattern;
    }

    // Getters
    /**
     * Returns whether the trim is applied.
     *
     * @return the flag
     */
    @Contract(pure = true)
    public boolean isEnable() {
        return this.enable;
    }

    /**
     * Returns the trim material.
     *
     * @return the material
     */
    @Contract(pure = true)
    @NotNull
    public TrimMaterial getMaterial() {
        return this.material;
    }

    /**
     * Returns the trim pattern.
     *
     * @return the pattern
     */
    @Contract(pure = true)
    @NotNull
    public TrimPattern getPattern() {
        return this.pattern;
    }

    // Setters
    /**
     * Sets whether the trim is applied.
     *
     * @param enable the flag
     */
    public void setEnable(boolean enable) {
        this.enable = enable;
    }

    /**
     * Sets the trim material.
     *
     * @param material the material
     */
    public void setMaterial(@NotNull TrimMaterial material) {
        this.material = material;
    }

    /**
     * Sets the trim pattern.
     *
     * @param pattern the pattern
     */
    public void setPattern(@NotNull TrimPattern pattern) {
        this.pattern = pattern;
    }

    // toString method
    @Override
    public String toString() {
        return "TrimConfiguration{" +
                "enable=" + this.enable +
                ", material=" + this.material +
                ", pattern=" + this.pattern +
                '}';
    }
}