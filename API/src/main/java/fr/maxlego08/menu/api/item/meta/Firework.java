package fr.maxlego08.menu.api.item.meta;

import org.bukkit.FireworkEffect;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkEffectMeta;
import org.bukkit.inventory.meta.FireworkMeta;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * A firework rocket or firework star with one effect.
 */
public class Firework {
    private boolean isStar;
    private FireworkEffect effect;

    /**
     * Create a firework
     *
     * @param isStar use {@link Material#FIREWORK_STAR} or not
     * @param effect the firework effect
     */
    public Firework(boolean isStar,@NotNull FireworkEffect effect) {
        this.isStar = isStar;
        this.effect = effect;
    }

    /**
     * Returns whether the item is a firework star rather than a rocket.
     *
     * @return {@code true} for a star
     */
    @Contract(pure = true)
    public boolean isStar() {
        return this.isStar;
    }

    /**
     * Sets whether the item is a firework star rather than a rocket.
     *
     * @param star {@code true} for a star
     */
    public void setStar(boolean star) {
        this.isStar = star;
    }

    /**
     * Returns the firework effect.
     *
     * @return the effect
     */
    @Contract(pure = true)
    @NotNull
    public FireworkEffect getEffect() {
        return this.effect;
    }

    /**
     * Sets the firework effect.
     *
     * @param effect the effect
     */
    public void setEffect(@NotNull FireworkEffect effect) {
        this.effect = effect;
    }

    /**
     * Creates the firework star or rocket item carrying the effect.
     *
     * @param amount the stack size
     * @return the item
     */
    @NotNull
    public ItemStack toItemStack(int amount) {
        Material material = this.isStar ? Material.FIREWORK_STAR : Material.FIREWORK_ROCKET;
        ItemStack itemStack = new ItemStack(material, amount);
        if (this.isStar) {
            FireworkEffectMeta fireworkEffectMeta = (FireworkEffectMeta) itemStack.getItemMeta();
            if (fireworkEffectMeta != null) {
                fireworkEffectMeta.setEffect(this.effect);
            }
            itemStack.setItemMeta(fireworkEffectMeta);
        } else {
            FireworkMeta fireworkMeta = (FireworkMeta) itemStack.getItemMeta();
            if (fireworkMeta != null) {
                fireworkMeta.addEffect(this.effect);
            }
            itemStack.setItemMeta(fireworkMeta);
        }
        return itemStack;
    }
}
