package fr.maxlego08.menu.api.configuration;

import fr.maxlego08.menu.api.settings.ApplyMode;
import fr.maxlego08.menu.api.settings.Setting;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ZMenuSettingsTest {

    private static Set<String> paths(ApplyMode mode) {
        return ZMenuSettings.SCHEMA.settings().stream().filter(setting -> setting.applyMode() == mode).map(Setting::path).collect(Collectors.toSet());
    }

    @Test
    public void onlyWhatMenusReadWhileLoadingNeedsAReload() {
        assertEquals(Set.of("specify-path-menus", "enable-inventory-paths", "all-clicks-type",
                "dialog-canvas.resource-pack.width-marker-alpha"), paths(ApplyMode.RELOAD));
    }

    @Test
    public void onlyWhatIsReadAtStartupNeedsARestart() {
        assertEquals(Set.of("features.custom-items", "skip-update-check", "generate-default-file", "enable-mini-message-format",
                "enable-player-commands-as-op-action", "enable-website-auto-connect"), paths(ApplyMode.RESTART));
    }

    @Test
    public void theRiskyOptionsAreSensitive() {
        Set<String> sensitive = ZMenuSettings.SCHEMA.settings().stream().filter(Setting::isSensitive).map(Setting::path).collect(Collectors.toSet());

        assertEquals(Set.of("enable-player-commands-as-op-action", "op-grant-method", "settings.allow-sensitive-in-game",
                "enable-download-command", "allowed-downloadable-website"), sensitive);
    }

    @Test
    public void everySettingHasACategoryOfTheSchema() {
        List<Setting<?>> uncategorized = ZMenuSettings.SCHEMA.settings(null);

        assertTrue(uncategorized.isEmpty(), "uncategorized: " + uncategorized);
    }
}
