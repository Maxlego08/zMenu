package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableNamespacedKey;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code tooltip_style} data component: the resource pack sprites used for the tooltip background and frame.
 */
@SuppressWarnings("unused")
public class TooltipStyleComponent extends ItemComponent {
    private final @Nullable ResolvableNamespacedKey tooltipStyle;

    /**
     * Creates the component.
     *
     * @param tooltipStyle the style key, or {@code null} to leave the item unchanged
     */
    public TooltipStyleComponent(@Nullable ResolvableNamespacedKey tooltipStyle) {
        this.tooltipStyle = tooltipStyle;
    }

    /**
     * Returns the style key.
     *
     * @return the style key, or {@code null}
     */
    public @Nullable ResolvableNamespacedKey getTooltipStyle() {
        return this.tooltipStyle;
    }

    @Override
    public @Nullable Object serialize() {
        return this.tooltipStyle == null ? null : this.tooltipStyle.serialize();
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        this.applyResolvable(context, tooltipStyle -> itemStack.setData(DataComponentTypes.TOOLTIP_STYLE, tooltipStyle), this.tooltipStyle);
    }
}
