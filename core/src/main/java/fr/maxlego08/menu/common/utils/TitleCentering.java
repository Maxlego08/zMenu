package fr.maxlego08.menu.common.utils;

import net.kyori.adventure.text.Component;
import org.bukkit.event.inventory.InventoryType;
import org.jetbrains.annotations.NotNull;

/**
 * Centers the title of a menu with spaces before it. The client draws the title of a chest or a hopper from the left
 * of the window; the other windows have their own title position, a furnace or a dispenser is already centered. Widths
 * come from {@link TooltipCentering#width}, so another font or a resource pack can make the result approximate.
 */
public final class TitleCentering {

    /**
     * The width a title is centered in: the window is 176 pixels wide, and its title starts 8 pixels from the left.
     */
    static final int TITLE_WIDTH = 160;

    private static final int SPACE_WIDTH = DefaultFontInfo.SPACE.getLength() + 1;

    private TitleCentering() {
    }

    /**
     * Tells whether the client draws the title of a window from its left side, where spaces can center it.
     *
     * @param type the type of the inventory
     * @return true when {@link #center} makes sense for this window
     */
    public static boolean supports(@NotNull InventoryType type) {
        return switch (type) {
            case CHEST, ENDER_CHEST, BARREL, SHULKER_BOX, HOPPER -> true;
            default -> false;
        };
    }

    /**
     * The title with the spaces that put it in the middle of the window, at most half a space (2 pixels) off.
     *
     * @param title the title, already rendered
     * @return the centered title, or the title itself when it is empty or as wide as the window
     */
    public static @NotNull Component center(@NotNull Component title) {
        int width = TooltipCentering.width(title);
        if (width == 0) return title;
        int spaces = Math.round((TITLE_WIDTH - width) / 2f / SPACE_WIDTH);
        if (spaces <= 0) return title;
        return Component.text().append(Component.text(" ".repeat(spaces))).append(title).build();
    }
}
