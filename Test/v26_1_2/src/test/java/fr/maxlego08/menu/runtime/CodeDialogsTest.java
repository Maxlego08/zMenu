package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.dialog.builder.Canvas;
import fr.maxlego08.menu.api.dialog.builder.CanvasBodyBuilder;
import fr.maxlego08.menu.api.dialog.builder.DialogBuilder;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.dialog.ZDialogManager;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Dialogs registered in code ({@code DialogService#register}) and shipped as default files
 * ({@code DialogService#registerDefault}): named {@code <plugin>:<name>}, built again at each load, beaten by a file of
 * the same name, removed with their plugin.
 */
public class CodeDialogsTest extends MenuRuntimeTestBase {

    private Plugin homes;
    private final AtomicInteger built = new AtomicInteger();

    private static ZDialogManager dialogs() {
        ZDialogManager dialogs = (ZDialogManager) plugin.getDialogManager();
        assertNotNull(dialogs, "dialogs are supported by this server");
        return dialogs;
    }

    @BeforeEach
    public void addon() {
        this.homes = MockBukkit.createMockPlugin("Homes");
    }

    @AfterEach
    public void removeAddon() throws IOException {
        server.getPluginManager().disablePlugin(this.homes);
        File folder = new File(this.homes.getDataFolder(), "dialogs");
        File[] files = folder.listFiles();
        if (files != null) for (File file : files) Files.delete(file.toPath());
    }

    private DialogBuilder homesDialog(String title) {
        this.built.incrementAndGet();
        return DialogBuilder.notice(title)
                .canvas(CanvasBodyBuilder.builder(200, 60)
                        .fallback("<gray>No pack")
                        .add(Canvas.text("title").text("<gold>%open_target%").at(10, 8))
                        .add(Canvas.button("go").text("<green>Go").at(10, 30).size(40, 12)))
                .notice(button -> button.label("<gray>Close").actions(List.of(Map.of("type", "message", "messages", List.of("Bye")))));
    }

    private DialogInventory find(String name) {
        return dialogs().getDialog(name).orElse(null);
    }

    @Test
    public void aCodeDialogIsNamedLikeAFileOfItsPluginAndBuiltAgainAtEachLoad() {
        dialogs().register(this.homes, "homes", () -> this.homesDialog("<gold>Homes").toSection());

        DialogInventory dialog = this.find("Homes:homes");
        assertNotNull(dialog, "the late registration loads the dialog at once");
        assertEquals("Homes:homes", dialogs().name(dialog));
        assertEquals("<gold>Homes", dialog.getName());
        assertEquals(1, this.built.get());

        dialogs().reloadDialogs();

        assertNotNull(this.find("homes:HOMES"));
        assertEquals(2, this.built.get());
    }

    @Test
    public void aFileOfTheSameNameWins() throws Exception {
        File file = new File(this.homes.getDataFolder(), "dialogs/homes.yml");
        file.getParentFile().mkdirs();
        Files.writeString(file.toPath(), "type: notice\nname: \"From the file\"\n");
        dialogs().loadInventory(this.homes, file);

        dialogs().register(this.homes, "homes", () -> this.homesDialog("<gold>From code").toSection());

        assertEquals("From the file", this.find("Homes:homes").getName());
    }

    @Test
    public void aDefaultIsWrittenOnceThenTheFileIsRead() throws Exception {
        File file = new File(this.homes.getDataFolder(), "dialogs/homes.yml");

        dialogs().registerDefault(this.homes, "homes", () -> this.homesDialog("<gold>Default").toSection());

        assertTrue(file.exists(), "the default is written");
        assertEquals("<gold>Default", YamlConfiguration.loadConfiguration(file).getString("name"));
        assertEquals("<gold>Default", this.find("Homes:homes").getName());

        Files.writeString(file.toPath(), Files.readString(file.toPath()).replace("<gold>Default", "Edited by the owner"));
        dialogs().reloadDialogs();

        assertEquals("Edited by the owner", this.find("Homes:homes").getName());
        assertEquals(1, this.built.get(), "the default is built only when the file is missing");
    }

    @Test
    public void aDisabledPluginLosesItsDialogs() {
        dialogs().register(this.homes, "homes", () -> this.homesDialog("<gold>Homes").toSection());
        assertNotNull(this.find("Homes:homes"));

        server.getPluginManager().disablePlugin(this.homes);
        dialogs().reloadDialogs();

        assertTrue(dialogs().getDialog(this.homes, "homes").isEmpty());
    }

    @Test
    public void aBadNameOrABrokenDialogIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> dialogs().register(this.homes, "a:b", YamlConfiguration::new));
        assertThrows(IllegalArgumentException.class, () -> dialogs().register(this.homes, "../up", YamlConfiguration::new));
        assertThrows(IllegalArgumentException.class, () -> dialogs().register(plugin, "mine", YamlConfiguration::new));

        dialogs().register(this.homes, "broken", () -> {
            throw new IllegalStateException("on purpose");
        });

        assertFalse(dialogs().getDialog(this.homes, "broken").isPresent());
    }

    @Test
    public void aListOfASourceWithEntryItemsLoadsFromTheBuilderOrFromMaps() {
        dialogs().register(this.homes, "listed", () -> DialogBuilder.notice("<gold>Listed")
                .canvas(CanvasBodyBuilder.builder(200, 60)
                        .fallback("<gray>No pack")
                        .add(Canvas.list("homes").source("homes:homes").perPage(2).at(10, 8).slot(180, 18)
                                .template(Canvas.row("home").gap(4)
                                        .add(Canvas.item("icon").fromEntry())
                                        .add(Canvas.text("label").text("<white>%entry%")))
                                .previous(10, 46, 30, 12, "<")
                                .next(160, 46, 30, 12, ">")))
                .toSection());
        assertNotNull(this.find("Homes:listed"), "the template of a list with a source takes item: entry");

        dialogs().register(this.homes, "maps", () -> {
            YamlConfiguration section = new YamlConfiguration();
            section.set("type", "notice");
            section.set("name", "Maps");
            section.set("body.canvas.type", "dialog-canvas");
            section.set("body.canvas.width", 200);
            section.set("body.canvas.height", 60);
            section.set("body.canvas.elements.homes", Map.of("type", "list", "entries", Map.of("source", "homes:homes"), "x", 10, "y", 8,
                    "previous", Map.of("x", 10, "y", 46), "next", Map.of("x", 160, "y", 46),
                    "template", Map.of("type", "item", "item", "entry")));
            return section;
        });
        assertNotNull(this.find("Homes:maps"), "a section holding maps is read like a file");
    }
}
