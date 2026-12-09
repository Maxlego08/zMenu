package fr.maxlego08.menu.api.item.meta;

import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.block.banner.Pattern;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BannerMeta;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * A banner: its base color, which gives the banner material, and its pattern layers.
 */
@SuppressWarnings("unused")
public class Banner {
    private DyeColor baseColor;

    private List<Pattern> patterns;

    /**
     * Creates a banner without patterns.
     *
     * @param baseColor the base color
     */
    public Banner(@NotNull DyeColor baseColor) {
        this.baseColor = baseColor;
    }

    /**
     * Creates a banner.
     *
     * @param baseColor the base color
     * @param patterns  the pattern layers, bottom first
     */
    public Banner(@NotNull DyeColor baseColor,@NotNull List<Pattern> patterns) {
        this.baseColor = baseColor;
        this.patterns = patterns;
    }

    /**
     * Returns the base color.
     *
     * @return the base color
     */
    @Contract(pure = true)
    @NotNull
    public DyeColor getBaseColor() {
        return this.baseColor;
    }

    /**
     * Returns the pattern layers.
     *
     * @return the patterns, bottom first
     */
    @Contract(pure = true)
    @NotNull
    public List<Pattern> getPatterns() {
        return this.patterns;
    }

    /**
     * Sets the base color.
     *
     * @param baseColor the base color
     */
    public void setBaseColor(@NotNull DyeColor baseColor) {
        this.baseColor = baseColor;
    }

    /**
     * Sets the pattern layers.
     *
     * @param patterns the patterns, bottom first
     */
    public void setPatterns(@NotNull List<Pattern> patterns) {
        this.patterns = patterns;
    }

    /**
     * Creates the banner item ({@code <COLOR>_BANNER}).
     *
     * @param amount the stack size
     * @return the item
     */
    @Contract(pure = true)
    @NotNull
    public ItemStack toItemStack(int amount){
        Material material = Material.getMaterial(this.baseColor.toString()+"_BANNER");
        assert material != null;
        ItemStack itemStack = new ItemStack(material, amount);
        BannerMeta bannerMeta = (BannerMeta) itemStack.getItemMeta();
        bannerMeta.setPatterns(this.patterns);
        itemStack.setItemMeta(bannerMeta);
        return itemStack;
    }
}
