package fr.maxlego08.menu.api.resolvable.bukkit;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;

public final class ResolvableContainerSlot {

    private final MenuItem itemStack;
    private final ResolvableInt slot;

    public ResolvableContainerSlot(@NotNull MenuItem itemStack, @NotNull ResolvableInt slot) {
        this.itemStack = itemStack;
        this.slot = slot;
    }

    public @NotNull MenuItem getItemStack() {
        return this.itemStack;
    }

    public @NotNull ResolvableInt getSlot() {
        return this.slot;
    }

    public void applyTo(@NotNull Inventory inventory, @NotNull BuildContext context) {
        Integer resolvedSlot = this.slot.resolve(context);
        if (resolvedSlot != null) {
            inventory.setItem(resolvedSlot, this.itemStack.build(context));
        }
    }
}
