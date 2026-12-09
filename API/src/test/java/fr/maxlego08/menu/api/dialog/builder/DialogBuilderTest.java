package fr.maxlego08.menu.api.dialog.builder;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class DialogBuilderTest {

    private static final String HOMES = """
            name: <gold>Your homes
            type: multi_action
            after-action: NONE
            body:
              canvas:
                type: dialog-canvas
                width: 220
                height: 120
                fallback:
                - <gray>Load the server pack to see your homes
                elements:
                  bg:
                    type: panel
                    texture: panels/frame
                    border: 4
                    x: 0
                    y: 0
                    width: 220
                    height: 120
                  homes:
                    type: list
                    entries:
                      source: myhomes:homes
                    per-page: 5
                    x: 10
                    y: 20
                    slot-width: 200
                    slot-height: 16
                    template:
                      type: row
                      gap: 4
                      children:
                        icon:
                          type: item
                          item: entry
                        name:
                          type: text
                          text: <white>%entry_name%
                        go:
                          type: button
                          text: <green>Go
                          width: 30
                          height: 12
                    previous:
                      x: 10
                      y: 100
                      width: 30
                      height: 12
                      text: «
                    next:
                      x: 180
                      y: 100
                      width: 30
                      height: 12
                      text: »
            exit-button:
              label: <gray>Close
              width: 120
              actions:
                '1':
                  success:
                  - type: message
                    messages:
                    - Bye
            """;

    private static Map<String, Object> message(String text) {
        Map<String, Object> action = new LinkedHashMap<>();
        action.put("type", "message");
        action.put("messages", List.of(text));
        return action;
    }

    private static YamlConfiguration yaml(String text) throws InvalidConfigurationException {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.loadFromString(text);
        return configuration;
    }

    @Test
    public void theHomesDialogInCodeIsTheHomesFile() throws InvalidConfigurationException {
        DialogBuilder homes = DialogBuilder.multiAction("<gold>Your homes")
                .afterAction("NONE")
                .canvas(CanvasBodyBuilder.builder(220, 120)
                        .fallback("<gray>Load the server pack to see your homes")
                        .add(Canvas.panel("bg").texture("panels/frame").border(4).at(0, 0).size(220, 120))
                        .add(Canvas.list("homes").source("myhomes:homes").perPage(5).at(10, 20).slot(200, 16)
                                .template(Canvas.row("home").gap(4)
                                        .add(Canvas.item("icon").fromEntry())
                                        .add(Canvas.text("name").text("<white>%entry_name%"))
                                        .add(Canvas.button("go").text("<green>Go").size(30, 12)))
                                .previous(10, 100, 30, 12, "«")
                                .next(180, 100, 30, 12, "»")))
                .exitButton(button -> button.label("<gray>Close").width(120)
                        .actions(List.of(message("Bye"))));

        assertEquals(yaml(HOMES).getValues(true).toString(), yaml(homes.toYaml()).getValues(true).toString());
        assertEquals(HOMES, homes.toYaml());
        YamlConfiguration file = yaml(HOMES);
        YamlConfiguration built = homes.toSection();
        file.getValues(true).forEach((path, value) -> assertEquals(value instanceof ConfigurationSection, built.isConfigurationSection(path), path));
    }

    @Test
    public void setWritesAnyKeyAndNullRemovesIt() {
        CanvasElementBuilder slider = Canvas.element("slider", "volume").set("min", 0).set("max", 10).set("steps", 10).set("max", null);

        assertEquals("type: slider\nmin: 0\nsteps: 10\n", slider.toYaml());
        assertThrows(IllegalArgumentException.class, () -> Canvas.text("a.b"));
    }
}
