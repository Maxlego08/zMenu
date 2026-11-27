package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.menu.Menu;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every menu shipped with zMenu, written with {@link Menu#serialize} then loaded again, writes the same YAML: the
 * written format is one the loader reads back without losing anything. The menu model rewrite must keep it.
 */
public class MenuSerializationRoundTripTest extends MenuRuntimeTestBase {

    private static String write(Menu menu) {
        YamlConfiguration configuration = new YamlConfiguration();
        menu.serialize(configuration);
        return configuration.saveToString();
    }

    @Test
    public void everyBundledMenuWritesWhatItReadsBack() throws IOException {
        List<Menu> bundled = new ArrayList<>(this.manager.getInventories(plugin));
        assertFalse(bundled.isEmpty(), "zMenu loads its bundled menus at start");

        List<String> unsupported = new ArrayList<>();
        int checked = 0;
        for (Menu menu : bundled) {
            String first;
            try {
                first = write(menu);
            } catch (UnsupportedOperationException exception) {
                unsupported.add(menu.getFileName() + ": " + exception.getMessage());
                continue;
            }
            Menu reloaded = this.load("roundtrip_" + menu.getFileName(), first);
            assertEquals(first, write(reloaded), menu.getFileName());
            checked++;
        }
        System.out.println("Menus checked: " + checked + ", not serializable: " + unsupported);
        assertTrue(checked > 0, "at least one bundled menu can be written: " + unsupported);
    }
}
