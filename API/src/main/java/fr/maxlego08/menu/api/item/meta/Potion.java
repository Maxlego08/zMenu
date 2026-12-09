package fr.maxlego08.menu.api.item.meta;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionData;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionType;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;

/**
 * Potion Adapter for pre-1.9 data values see @PotionMeta for 1.9+
 */

public class Potion {
    private boolean extended = false;
    private boolean splash = false;
    private boolean arrow = false;
    private int level = 1;
    private PotionType type;
    private Color color;

    /**
     * Construct a new potion of the given type. Unless the type is
     * {@link PotionType#WATER}, it will be level one, without extended
     * duration. Don't use this constructor to create a no-effect potion other
     * than water bottle.
     *
     * @param type The potion type
     */
    public Potion(@NotNull PotionType type) {
        this.type = type;
    }

    /**
     * Create a new potion of the given type and level.
     *
     * @param type  The type of potion.
     * @param level The potion's level.
     */
    public Potion(@NotNull PotionType type, int level) {
        this(type);
        this.level = level;
    }

    /**
     * Create a new potion of the given type and level.
     *
     * @param type   The type of potion.
     * @param level  The potion's level.
     * @param splash Whether it is a splash potion. In favour of using
     *               {@link #Potion(PotionType)} with {@link #splash()}.
     */

    public Potion(@NotNull PotionType type, int level, boolean splash) {
        this(type, level);
        this.splash = splash;
    }

    /**
     * Create a new potion of the given type and level.
     *
     * @param type     The type of potion.
     * @param level    The potion's level.
     * @param splash   Whether it is a splash potion.
     * @param extended Whether it has an extended duration.
     *                 In favor of using {@link #Potion(PotionType)} with {@link #extend()} and
     *                 possibly {@link #splash()}.
     * @param isArrow  Whether it is an arrow potion.
     */

    public Potion(@NotNull PotionType type, int level, boolean splash, boolean extended, boolean isArrow) {
        this(type, level, splash);
        this.extended = extended;
        this.arrow = isArrow;
    }

    /**
     * Chain this to the constructor to make the potion a splash potion.
     *
     * @return The potion.
     */

    @Contract("-> this")
    public Potion splash() {
        this.setSplash(true);
        return this;
    }

    /**
     * Chain this to the constructor to extend the potion's duration.
     *
     * @return The potion.
     */
    @Contract("-> this")
    public Potion extend() {
        this.setHasExtendedDuration(true);
        return this;
    }

    /**
     * Chain this to the constructor to make the potion an arrow potion.
     * Arrow potions are used in tipped arrows.
     *
     * @return The potion.
     */
    @Contract("-> this")
    public Potion arrow() {
        this.setArrow(true);
        return this;
    }

    /**
     * Applies the effects of this potion to the given {@link ItemStack}. The
     * ItemStack must be a potion.
     *
     * @param to The itemstack to apply to
     */
    public void apply(@NotNull ItemStack to) {
        PotionMeta meta = (PotionMeta) to.getItemMeta();
        meta.setBasePotionData(new PotionData(this.type, this.extended, this.level == 2));
        to.setItemMeta(meta);
    }

    /**
     * Applies the effects that would be applied by this potion to the given
     * {@link LivingEntity}.
     *
     * @param to The entity to apply the effects to
     * @see LivingEntity#addPotionEffects(Collection)
     */
    public void apply(@NotNull LivingEntity to) {
        to.addPotionEffects(this.getEffects());
    }

    @Override
    public boolean equals(@Nullable Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || this.getClass() != obj.getClass()) {
            return false;
        }
        Potion other = (Potion) obj;
        return this.extended == other.extended && this.splash == other.splash && this.level == other.level && this.type == other.type;
    }

    /**
     * Returns a collection of {@link PotionEffect}s that this {@link Potion}
     * would confer upon a {@link LivingEntity}.
     *
     * @return The effects that this potion applies
     */
    @NotNull
    public Collection<PotionEffect> getEffects() {
        return this.type.getPotionEffects();
    }

    /**
     * Returns the level of this potion.
     *
     * @return The level of this potion
     */
    @Contract(pure = true)
    public int getLevel() {
        return this.level;
    }

    /**
     * Sets the level of this potion.
     *
     * @param level The new level of this potion
     */
    public void setLevel(int level) {
        this.level = level;
    }

    /**
     * Returns the {@link PotionType} of this potion.
     *
     * @return The type of this potion
     */
    @NotNull
    public PotionType getType() {
        return this.type;
    }

    /**
     * Sets the {@link PotionType} of this potion.
     *
     * @param type The new type of this potion
     */
    public void setType(@NotNull PotionType type) {
        this.type = type;
    }

    /**
     * Returns the {@link Color} of this potion.
     *
     * @return The color of this potion
     */
    @Nullable
    public Color getColor() {
        return this.color;
    }

    /**
     * Set the {@link Color} of this potion
     *
     * @param color The new color of this potion.
     */
    public void setColor(@Nullable Color color) {
        this.color = color;
    }

    /**
     * Returns whether this potion has an extended duration.
     *
     * @return Whether this potion has extended duration
     */
    @Contract(pure = true)
    public boolean hasExtendedDuration() {
        return this.extended;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = prime + this.level;
        result = prime * result + (this.extended ? 1231 : 1237);
        result = prime * result + (this.splash ? 1231 : 1237);
        result = prime * result + ((this.type == null) ? 0 : this.type.hashCode());
        return result;
    }

    /**
     * Returns whether this potion is a splash potion.
     *
     * @return Whether this is a splash potion
     */
    @Contract(pure = true)
    public boolean isSplash() {
        return this.splash;
    }

    /**
     * Sets whether this potion is a splash potion. Splash potions can be thrown
     * for a radius effect.
     *
     * @param isSplash Whether this is a splash potion
     */
    public void setSplash(boolean isSplash) {
        this.splash = isSplash;
    }

    /**
     * Set whether this potion has extended duration. This will cause the potion
     * to have roughly 8/3 more duration than a regular potion.
     *
     * @param isExtended Whether the potion should have extended duration
     */
    public void setHasExtendedDuration(boolean isExtended) {
        this.extended = isExtended;
    }

    /**
     * Returns whether this potion is an arrow potion.
     *
     * @return Whether this is an arrow potion
     */
    @Contract(pure = true)
    public boolean isArrow() {
        return this.arrow;
    }

    /**
     * Sets whether this potion is an arrow potion.
     * Arrow potions are tipped arrows.
     *
     * @param isArrow Whether this is an arrow potion
     */
    public void setArrow(boolean isArrow) {
        this.arrow = isArrow;
    }

    /**
     * Converts this potion to an {@link ItemStack} with the specified amount
     * and a correct damage value.
     *
     * @param amount The amount of the ItemStack
     * @return The created ItemStack
     */
    @NotNull
    public ItemStack toItemStack(int amount) {
        Material material;
        if (this.isArrow())
            material = Material.TIPPED_ARROW;
        else if (this.isSplash())
            material = Material.SPLASH_POTION;
        else
            material = Material.POTION;
        ItemStack itemStack = new ItemStack(material, amount);
        PotionMeta meta = (PotionMeta) itemStack.getItemMeta();
        meta.setBasePotionData(new PotionData(this.type, this.extended, this.level == 2));
        if (this.color != null) meta.setColor(this.color);
        itemStack.setItemMeta(meta);
        return itemStack;
    }
}
