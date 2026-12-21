package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableColor;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.DyedItemColor;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.bukkit.Color;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code dyed_color} data component: the color of dyeable items (leather armor, wolf armor...).
 * Nothing is applied when the color does not resolve.
 */
@SuppressWarnings("unused")
public class DyeColorComponent extends ItemComponent {

    private static final ComponentLogger LOGGER = ComponentLogger.logger("zMenu");
    private final @NotNull ResolvableColor color;

    /**
     * Creates the component with a fixed color.
     *
     * @param color the color
     */
    public DyeColorComponent(@NotNull Color color) {
        this.color = ResolvableColor.of(color);
    }

    /**
     * Creates the component.
     *
     * @param color the color, resolved when the item is built
     */
    public DyeColorComponent(@NotNull ResolvableColor color) {
        this.color = color;
    }

    /**
     * Returns the color.
     *
     * @return the color
     */
    public @NotNull ResolvableColor getColor() {
        return this.color;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Color resolved = this.resolveColor(context, itemStack);
        if (resolved == null) return;

        itemStack.setData(DataComponentTypes.DYED_COLOR, DyedItemColor.dyedItemColor().color(resolved).build());
    }

    /**
     * Resolves the color for a build, logging (in debug mode) a dynamic color that cannot be resolved.
     *
     * @param context   the build context
     * @param itemStack the item being built, used in the log message
     * @return the color, or {@code null} if it does not resolve
     */
    protected @Nullable Color resolveColor(@NotNull BuildContext context, @NotNull ItemStack itemStack) {
        Color resolved = this.color.resolve(context);
        if (resolved == null && Configuration.enableDebug && this.color.isDynamic()) {
            LOGGER.info("Could not resolve dynamic color '" + this.color.getExpression() + "' for item: " + itemStack.getType().name());
        }
        return resolved;
    }

    @Override
    public @Nullable Object serialize() {
        return this.color.serialize();
    }
}
