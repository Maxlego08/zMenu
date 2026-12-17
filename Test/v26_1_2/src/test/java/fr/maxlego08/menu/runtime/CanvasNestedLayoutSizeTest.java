package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.dialog.button.body.DialogCanvasBody;
import fr.maxlego08.menu.api.dialog.canvas.CanvasElement;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.dialog.ZDialogManager;
import fr.maxlego08.menu.dialog.canvas.element.ConditionalElement;
import fr.maxlego08.menu.dialog.canvas.element.LayoutElement;
import fr.maxlego08.menu.dialog.canvas.element.TextElement;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A row or a column inside another one takes the {@code layout-width} and {@code layout-height} its parent sizes it
 * with, like any child, and its own {@code width} and {@code height} when they are not written.
 */
public class CanvasNestedLayoutSizeTest extends MenuRuntimeTestBase {

    private static final String YAML = """
            type: notice
            body:
              canvas:
                type: dialog-canvas
                width: 360
                height: 100
                elements:
                  card:
                    type: row
                    x: 14
                    y: 10
                    width: 332
                    height: 30
                    padding: [ 0, 8, 0, 8 ]
                    gap: 8
                    children:
                      icon: { type: text, text: "I", width: 16 }
                      info:
                        type: column
                        layout-width: grow
                        children:
                          top:
                            type: row
                            layout-width: 100%
                            children:
                              name: { type: text, text: "Name", layout-width: grow }
                              reward: { type: text, text: "+50 gold", width: 50, align: right }
                      button: { type: text, text: "Go", width: 60 }
                  fixed:
                    type: row
                    y: 50
                    width: 300
                    gap: 4
                    children:
                      left:
                        type: column
                        width: 100
                        children:
                          label: { type: text, text: "Left" }
                      right: { type: text, text: "Right", width: 40 }
            notice: { text: "Close", width: 100 }
            """;

    private Map<String, TextElement> texts(String element) throws InvalidConfigurationException {
        Plugin kit = MockBukkit.createMockPlugin("Kit");
        ZDialogManager dialogs = (ZDialogManager) plugin.getDialogManager();
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.loadFromString(YAML);
        dialogs.register(kit, "layout", () -> configuration);
        DialogInventory dialog = (DialogInventory) dialogs.getDialog("Kit:layout").orElseThrow();
        DialogCanvasBody body = (DialogCanvasBody) dialog.getBodyButtons().getFirst();
        LayoutElement row = (LayoutElement) body.getElements().stream().map(ConditionalElement::unwrap)
                .filter(candidate -> candidate.name().equals(element)).findFirst().orElseThrow();
        Map<String, TextElement> texts = new HashMap<>();
        collect(row.place(reference -> Optional.empty()), texts);
        return texts;
    }

    private static void collect(List<CanvasElement> elements, Map<String, TextElement> texts) {
        for (CanvasElement element : elements) {
            CanvasElement inner = ConditionalElement.unwrap(element);
            if (inner instanceof TextElement text) texts.put(text.name(), text);
            if (inner instanceof LayoutElement layout) collect(layout.place(reference -> Optional.empty()), texts);
        }
    }

    @Test
    public void aNestedLayoutGrowsWithLayoutWidth() throws InvalidConfigurationException {
        Map<String, TextElement> texts = this.texts("card");

        assertEquals(46, texts.get("name").x().fixed());
        assertEquals(174, texts.get("name").width().fixed());
        assertEquals(220, texts.get("reward").x().fixed());
        assertEquals(278, texts.get("button").x().fixed());
    }

    @Test
    public void aNestedLayoutKeepsItsOwnWidthWithoutLayoutWidth() throws InvalidConfigurationException {
        Map<String, TextElement> texts = this.texts("fixed");

        assertEquals(104, texts.get("right").x().fixed());
    }
}
