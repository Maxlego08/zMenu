package fr.maxlego08.menu;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.item.MenuItemBuilder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * {@link MenuItemBuilder}: items built from code, and copies of an item changed without changing it.
 */
public class MenuItemBuilderTest {

    private static final NamespacedKey MARK = new NamespacedKey("zmenu", "builder_test");

    private static ServerMock server;
    private static ZMenuPlugin plugin;

    @BeforeAll
    public static void init() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(ZMenuPlugin.class, true);
    }

    @AfterAll
    public static void tearDown() {
        MockBukkit.unmock();
    }

    private static ItemComponent component() {
        return new ItemComponent() {
            @Override
            public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
                itemStack.editMeta(meta -> meta.getPersistentDataContainer().set(MARK, PersistentDataType.STRING, "marked"));
            }
        };
    }

    @Test
    public void buildsAnItemFromCode() {
        PlayerMock player = server.addPlayer();
        MenuItem item = plugin.getItemStackService().newItem().material("DIAMOND").displayName("Shop").build();

        ItemStack built = item.build(player);
        assertEquals(Material.DIAMOND, built.getType());
        assertEquals("Shop", PlainTextComponentSerializer.plainText().serialize(built.getItemMeta().displayName()));
    }

    @Test
    public void withAddsAComponentToACopy() {
        PlayerMock player = server.addPlayer();
        MenuItem item = plugin.getItemStackService().newItem().material("STONE").build();
        MenuItem changed = item.with(component());

        assertEquals(0, item.getItemComponents().size(), "the original keeps its components");
        assertEquals(1, changed.getItemComponents().size());
        assertTrue(changed.build(player).getItemMeta().getPersistentDataContainer().has(MARK));
        assertFalse(item.build(player).getItemMeta().getPersistentDataContainer().has(MARK));
    }

    @Test
    public void aBuilderBuildsOnce() {
        MenuItemBuilder builder = plugin.getItemStackService().newItem().material("STONE");
        builder.build();
        assertThrows(IllegalStateException.class, () -> builder.material("DIRT"));
    }
}
