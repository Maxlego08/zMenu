package fr.maxlego08.menu.runtime;

import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.inventory.ChestInventoryMock;
import org.mockbukkit.mockbukkit.inventory.InventoryMock;

/**
 * A server whose plugin inventories have no location, as on Paper: MockBukkit gives them the spawn of the world, as if
 * they were a chest placed there.
 */
public class MenuServerMock extends ServerMock {

    @Override
    public @NotNull InventoryMock createInventory(@Nullable InventoryHolder owner, int size, @NotNull Component title) {
        InventoryMock created = super.createInventory(owner, size, title);
        InventoryMock inventory = new ChestInventoryMock(owner, size) {
            @Override
            public @Nullable Location getLocation() {
                return null;
            }
        };
        inventory.setCustomTitle(created.getCustomTitle());
        return inventory;
    }
}
