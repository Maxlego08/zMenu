package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItem;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.UseRemainder;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code use_remainder} data component: the item left in the hand once this one is used up.
 */
@SuppressWarnings("unused")
public class UseRemainderComponent extends ItemComponent {

    private final @NotNull MenuItem menuItemStack;

    /**
     * Creates the component.
     *
     * @param menuItemStack the remaining item
     */
    public UseRemainderComponent(@NotNull MenuItem menuItemStack) {
        this.menuItemStack = menuItemStack;
    }

    /**
     * Returns the remaining item.
     *
     * @return the item
     */
    public @NotNull MenuItem getMenuItemStack() {
        return this.menuItemStack;
    }

    @Override
    public @Nullable Object serialize() {
        return this.menuItemStack.serializeToMap();
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        itemStack.setData(DataComponentTypes.USE_REMAINDER, UseRemainder.useRemainder(this.menuItemStack.build(player)));
    }

}
