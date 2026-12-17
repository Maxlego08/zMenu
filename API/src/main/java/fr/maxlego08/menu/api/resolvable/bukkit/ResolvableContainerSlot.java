package fr.maxlego08.menu.api.resolvable.bukkit;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;

/**
 * An item placed in a slot of a container's inventory, such as a shulker box or a chest item.
 */
public final class ResolvableContainerSlot {

    private final MenuItem itemStack;
    private final ResolvableInt slot;

    /**
     * Creates a container slot.
     *
     * @param itemStack the item to place
     * @param slot      the slot index in the container's inventory
     */
    public ResolvableContainerSlot(@NotNull MenuItem itemStack, @NotNull ResolvableInt slot) {
        this.itemStack = itemStack;
        this.slot = slot;
    }

    /**
     * Returns the item placed in the slot.
     *
     * @return the item
     */
    public @NotNull MenuItem getItemStack() {
        return this.itemStack;
    }

    /**
     * Returns the slot index.
     *
     * @return the slot
     */
    public @NotNull ResolvableInt getSlot() {
        return this.slot;
    }

    /**
     * Builds the item and sets it in the inventory; does nothing when the slot does not resolve.
     *
     * @param inventory the container's inventory
     * @param context   the build context
     */
    public void applyTo(@NotNull Inventory inventory, @NotNull BuildContext context) {
        Integer resolvedSlot = this.slot.resolve(context);
        if (resolvedSlot != null) {
            inventory.setItem(resolvedSlot, this.itemStack.build(context));
        }
    }
}
