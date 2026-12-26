package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.menu.Menu;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code lore-wrap} on an item: every way its lore is written wraps it.
 */
public class LoreWrapTest extends MenuRuntimeTestBase {

    private static final String LORE = "      lore:\n        - \"<gray>aaaa bbbb cccc\"\n        - \"\"\n        - \"dd\"\n";
    private static final List<String> WRAPPED = List.of("aaaa bbbb", "cccc", "", "dd");

    private static String menu(String button, String options) {
        return "size: 9\nname: \"Wrap\"\nupdate-interval: 50\nitems:\n  text:\n    slot: 0\n" + button + item("PAPER") + options;
    }

    private static List<String> lore(PlayerMock player) {
        List<Component> lore = top(player).getItem(0).getItemMeta().lore();
        return lore.stream().map(line -> PlainTextComponentSerializer.plainText().serialize(line)).toList();
    }

    private String console() {
        StringBuilder console = new StringBuilder();
        for (String line = server.getConsoleSender().nextMessage(); line != null; line = server.getConsoleSender().nextMessage()) console.append(line).append('\n');
        return console.toString();
    }

    private List<String> shown(String name, String yaml) throws IOException {
        PlayerMock player = this.player();
        this.open(player, this.load(name, yaml));
        return lore(player);
    }

    @Test
    public void theLoreIsWrappedOnlyWhenAsked() throws IOException {
        assertEquals(List.of("aaaa bbbb cccc", "", "dd"), this.shown("wrap_none", menu("", LORE)));
        assertEquals(WRAPPED, this.shown("wrap_text", menu("", LORE + "      lore-wrap: 60\n")));
    }

    @Test
    public void aRefreshKeepsTheLoreWrapped() throws IOException {
        PlayerMock player = this.player();
        this.open(player, this.load("wrap_refresh", menu("    update: true\n", "      name: \"Name\"\n" + LORE + "      lore-wrap: 60\n")));
        this.ticks(10);
        assertEquals(WRAPPED, lore(player));
    }

    @Test
    public void aRefreshOfAMenuShownForAnotherPlayerKeepsTheLoreWrapped() throws IOException {
        this.player().setName("Alex");
        PlayerMock player = this.player();
        this.open(player, this.load("wrap_refresh_target", "target-player-name-placeholder: \"Alex\"\n"
                + menu("    update: true\n", "      name: \"Name\"\n" + LORE + "      lore-wrap: 60\n")));
        this.ticks(10);
        assertEquals(WRAPPED, lore(player));
    }

    @Test
    public void theLoreIsMeasuredWithItsPlaceholders() throws IOException {
        List<String> lore = this.shown("wrap_placeholder", menu("", "      lore:\n        - \"%page% aaaaaaaa %max-page%\"\n      lore-wrap: 60\n"));
        assertEquals(List.of("1 aaaaaaaa", "1"), lore);
    }

    @Test
    public void aLoreForAnotherPlayerIsWrappedToo() throws IOException {
        this.player().setName("Steve");
        assertEquals(WRAPPED, this.shown("wrap_target", menu("", "      target: \"Steve\"\n" + LORE + "      lore-wrap: 60\n")));
    }

    @Test
    public void theWrappedLinesAreTheOnesCentered() throws IOException {
        List<String> lore = this.shown("wrap_center", menu("", LORE + "      lore-wrap: 60\n      center-lore: true\n"));
        assertEquals(List.of("aaaa bbbb", "   cccc"), lore.subList(0, 2));
    }

    @Test
    public void anInvalidWidthIsReportedAndTheLoreLeftAlone() throws IOException {
        for (String width : List.of("5", "-1", "wide")) {
            this.console();
            List<String> lore = this.shown("wrap_invalid", menu("", LORE + "      lore-wrap: " + width + "\n"));
            String console = this.console();
            assertTrue(console.contains("lore-wrap: " + width + " is not valid"), console);
            assertEquals(List.of("aaaa bbbb cccc", "", "dd"), lore);
        }
        this.load("wrap_valid", menu("", LORE + "      lore-wrap: \"60\"\n"));
        this.load("wrap_zero", menu("", LORE + "      lore-wrap: 0\n"));
        assertFalse(this.console().contains("is not valid"));
    }

    @Test
    public void theOptionIsWrittenBackAndCopied() throws IOException {
        Menu menu = this.load("wrap_written", menu("", LORE + "      lore-wrap: 60\n"));
        YamlConfiguration written = new YamlConfiguration();
        menu.serialize(written);
        assertEquals(60, written.getInt("items.text.item.lore-wrap"));

        MenuItem item = ((fr.maxlego08.menu.api.menu.type.ContainerMenu) menu).getButtons().iterator().next().getItemStack();
        assertEquals(60, item.getLoreWrap());
        assertEquals(60, item.toBuilder().build().getLoreWrap());
    }
}
