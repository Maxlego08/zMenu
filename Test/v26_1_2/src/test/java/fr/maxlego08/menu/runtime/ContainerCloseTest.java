package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.view.ShownMenus;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.plugin.RegisteredListener;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Closing a container never reads its block, which Folia refuses from another region's thread.
 */
public class ContainerCloseTest extends MenuRuntimeTestBase {

    @Test
    public void aContainerIsNotAskedForItsHolder() {
        assertNull(ShownMenus.of(this.container(this.player())));
        assertNull(ShownMenus.of((Inventory) null));
    }

    @Test
    public void closingAContainerFromAnotherRegionDoesNotThrow() {
        PlayerMock player = this.player();
        InventoryView view = answer(InventoryView.class, Map.of("getTopInventory", this.container(player), "getPlayer", player));
        InventoryCloseEvent event = new InventoryCloseEvent(view);

        int called = 0;
        for (RegisteredListener listener : InventoryCloseEvent.getHandlerList().getRegisteredListeners()) {
            if (listener.getPlugin() != plugin) continue;
            called++;
            assertDoesNotThrow(() -> listener.callEvent(event));
        }
        assertTrue(called > 0);
    }

    @Test
    public void anOpenMenuIsFound() throws IOException {
        PlayerMock player = this.player();
        assertNull(ShownMenus.of(player));

        Menu menu = this.load("shown", "size: 9\nname: \"Shown\"\nitems:\n  one:\n    slot: 0\n" + item("STONE"));
        this.open(player, menu);

        assertSame(view(player), ShownMenus.of(player));
    }

    private Inventory container(PlayerMock player) {
        return answer(Inventory.class, Map.of("getLocation", player.getLocation()));
    }

    /**
     * An object that answers the given methods, and throws as Folia does for the others.
     */
    private static <T> T answer(Class<T> type, Map<String, Object> answers) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, arguments) -> {
            Object answer = answers.get(method.getName());
            if (answer == null) throw new IllegalStateException("Cannot read world asynchronously: " + method.getName());
            return answer;
        }));
    }
}
