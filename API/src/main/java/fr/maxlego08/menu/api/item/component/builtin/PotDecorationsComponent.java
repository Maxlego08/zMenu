package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableRegistryEntry;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.PotDecorations;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ItemType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * Sets the {@code pot_decorations} data component: the sherds (or bricks) on the four sides of a decorated pot.
 */
public class PotDecorationsComponent extends ItemComponent {
    /**
     * The number of sides of a decorated pot.
     */
    protected static final int SIDES = 4;

    private final ResolvableRegistryEntry<ItemType> @NotNull [] sides;

    /**
     * Creates the component.
     *
     * @param sides the item of each side, in the order back, left, right, front
     */
    public PotDecorationsComponent(@NotNull ResolvableRegistryEntry<ItemType> @NotNull [] sides) {
        this.sides = sides;
    }

    /**
     * Returns the item of each side.
     *
     * @return the sides in the order back, left, right, front
     */
    public ResolvableRegistryEntry<ItemType> @NotNull [] getSides() {
        return this.sides;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        ItemType[] types = this.resolveSides(context);
        if (types == null) return;
        itemStack.setData(DataComponentTypes.POT_DECORATIONS, PotDecorations.potDecorations(types[0], types[1], types[2], types[3]));
    }

    /**
     * Resolves the four sides for a build.
     *
     * @param context the build context
     * @return the items in the order back, left, right, front, or {@code null} if any side does not resolve
     */
    protected ItemType @Nullable [] resolveSides(@NotNull BuildContext context) {
        ItemType[] types = new ItemType[SIDES];
        for (int i = 0; i < SIDES; i++) {
            if (this.sides[i] == null) return null;
            ItemType resolved = this.sides[i].resolve(context);
            if (resolved == null) return null;
            types[i] = resolved;
        }
        return types;
    }

    @Override
    public @Nullable Object serialize() {
        return Resolvable.serializeList(Arrays.asList(this.sides));
    }
}
