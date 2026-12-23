package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.animation.title.PlayerTitleAnimation;
import fr.maxlego08.menu.api.animation.title.TitleAnimationSettings;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.common.utils.TitleCentering;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code center-name} on a menu.
 */
public class MenuCenterNameTest extends MenuRuntimeTestBase {

    private String title(Menu menu) {
        PlayerMock player = this.player();
        this.open(player, menu);
        return PlainTextComponentSerializer.plainText().serialize(view(player).getTitle());
    }

    private String console() {
        StringBuilder console = new StringBuilder();
        for (String line = server.getConsoleSender().nextMessage(); line != null; line = server.getConsoleSender().nextMessage()) console.append(line).append('\n');
        return console.toString();
    }

    @Test
    public void theTitleIsCenteredOnlyWhenAsked() throws IOException {
        assertEquals("Shop", this.title(this.load("title_left", "size: 9\nname: \"<gold>Shop\"\nitems: {}\n")));
        assertEquals(" ".repeat(17) + "Shop", this.title(this.load("title_center", "size: 9\nname: \"<gold>Shop\"\ncenter-name: true\nitems: {}\n")));
        assertEquals(" ".repeat(17) + "Shop", this.title(this.load("title_hopper", "type: HOPPER\nname: \"Shop\"\ncenter-name: true\nitems: {}\n")));
    }

    @Test
    public void theTitleIsMeasuredWithItsPlaceholders() throws IOException {
        String title = this.title(this.load("title_placeholder", "size: 9\nname: \"%page%/%max-page%\"\ncenter-name: true\nitems: {}\n"));
        assertEquals(" ".repeat(18) + "1/1", title);
    }

    @Test
    public void aWindowThatPlacesItsOwnTitleIsLeftAloneWithAWarning() throws IOException {
        this.console();
        Menu menu = this.load("title_dispenser", "type: DISPENSER\nname: \"Shop\"\ncenter-name: true\nitems: {}\n");
        String console = this.console();
        assertTrue(console.contains("center-name does nothing"), console);
        assertEquals("Shop", this.title(menu));

        this.load("title_no_warning", "size: 9\nname: \"Shop\"\ncenter-name: true\nitems: {}\n");
        assertFalse(this.console().contains("center-name does nothing"));
    }

    /**
     * The first two frames sent for a menu, with an animation started like the PacketEvents hook does. MockBukkit cannot
     * cancel a task, which skips the test, so the animation never ends and drops its task before it stops.
     */
    private List<String> frames(Menu menu) {
        List<String> sent = new ArrayList<>();
        TitleAnimationSettings settings = new TitleAnimationSettings(List.of("<gold>Shop", "<red>Welcome to my shop"), -1, 0, 50, TimeUnit.MILLISECONDS, false, 0);
        PlayerMock player = this.player();
        this.open(player, menu);
        PlayerTitleAnimation animation = new PlayerTitleAnimation(plugin, settings, 1, InventoryType.CHEST, 9) {
            @Override
            public void sendTitle(@NotNull Player viewer, @NotNull String title) {
                throw new AssertionError("the frames are sent as components");
            }

            @Override
            public void sendTitle(@NotNull Player viewer, @NotNull Component title) {
                sent.add(PlainTextComponentSerializer.plainText().serialize(title));
            }

            @Override
            public void sendInventoryContent(@NotNull Player viewer, @NotNull List<ItemStack> inventoryContents) {
            }

            @Override
            public void stop() {
                this.task = null;
                super.stop();
            }
        };
        animation.start(player, List.of());
        view(player).setPlayerTitleAnimation(animation);
        this.ticks(5);
        return List.copyOf(sent.subList(0, 2));
    }

    @Test
    public void everyFrameOfATitleAnimationIsCenteredOnItsOwn() throws IOException {
        List<String> centered = this.frames(this.load("title_frames", "size: 9\nname: \"Shop\"\ncenter-name: true\nitems: {}\n"));
        assertEquals(List.of(" ".repeat(17) + "Shop", " ".repeat(8) + "Welcome to my shop"), centered);
        assertEquals(List.of("Shop", "Welcome to my shop"), this.frames(this.load("title_frames_left", "size: 9\nname: \"Shop\"\nitems: {}\n")));
    }

    @Test
    public void theOptionIsWrittenBackAndCopied() throws IOException {
        ContainerMenu menu = (ContainerMenu) this.load("title_written", "size: 9\nname: \"Shop\"\ncenter-name: true\nitems: {}\n");
        YamlConfiguration written = new YamlConfiguration();
        menu.serialize(written);
        assertTrue(written.getBoolean("center-name"));
        assertTrue(menu.toBuilder().build().isCenterName());

        YamlConfiguration without = new YamlConfiguration();
        ((ContainerMenu) this.load("title_unwritten", "size: 9\nname: \"Shop\"\nitems: {}\n")).serialize(without);
        assertFalse(without.contains("center-name"));
    }

    @Test
    public void onlyWindowsWithTheirTitleOnTheLeftAreSupported() {
        assertTrue(TitleCentering.supports(InventoryType.CHEST));
        assertTrue(TitleCentering.supports(InventoryType.HOPPER));
        assertFalse(TitleCentering.supports(InventoryType.FURNACE));
        assertFalse(TitleCentering.supports(InventoryType.DISPENSER));
        assertFalse(TitleCentering.supports(InventoryType.ANVIL));
    }
}
