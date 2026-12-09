package fr.maxlego08.menu.api.menu.option;

import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.configuration.ZMenuSettings;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingsView;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuSettingsTest {

    @AfterEach
    void restoreConfiguration() {
        Configuration.apply(ZMenuSettings.SCHEMA.defaults());
    }

    private static MenuSettings read(YamlConfiguration yaml) {
        return MenuSettings.read(yaml, ZMenuSettings.SCHEMA.settings());
    }

    @Test
    void anEmptySectionKeepsTheServerValuesAndFollowsAReload() {
        MenuSettings settings = read(new YamlConfiguration());
        assertSame(MenuSettings.EMPTY, settings);

        YamlConfiguration config = new YamlConfiguration();
        config.set("close-on-move", false);
        config.set("max-move-distance", 7.5);
        Configuration.apply(ZMenuSettings.SCHEMA.read(config).snapshot());

        assertFalse(settings.resolve(ZMenuSettings.CLOSE_ON_MOVE));
        assertEquals(7.5, settings.resolve(ZMenuSettings.MAX_MOVE_DISTANCE));
    }

    @Test
    void theValuesOfTheMenuWin() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("close-on-move", false);
        yaml.set("cooldown-click-milliseconds", 50);

        MenuSettings settings = read(yaml);

        assertFalse(settings.resolve(ZMenuSettings.CLOSE_ON_MOVE));
        assertEquals(50L, settings.resolve(ZMenuSettings.COOLDOWN_CLICK_MILLISECONDS));
        assertTrue(settings.resolve(ZMenuSettings.CLOSE_ON_DAMAGE));
        assertEquals(Set.of(ZMenuSettings.CLOSE_ON_MOVE, ZMenuSettings.COOLDOWN_CLICK_MILLISECONDS), settings.overridden());
    }

    @Test
    void writeThenReadGivesTheSameSettings() {
        MenuSettings settings = MenuSettings.EMPTY
                .with(ZMenuSettings.CLOSE_ON_DAMAGE, false)
                .with(ZMenuSettings.MAX_MOVE_DISTANCE, 4.0);
        YamlConfiguration yaml = new YamlConfiguration();
        settings.write(yaml);

        assertEquals(2, yaml.getKeys(false).size());
        assertEquals(settings, read(yaml));
        assertSame(MenuSettings.EMPTY, settings.without(ZMenuSettings.CLOSE_ON_DAMAGE).without(ZMenuSettings.MAX_MOVE_DISTANCE));
    }

    @Test
    void withAllKeepsBothAndTheOtherWins() {
        MenuSettings pattern = MenuSettings.EMPTY.with(ZMenuSettings.CLOSE_ON_MOVE, false).with(ZMenuSettings.CLOSE_ON_DAMAGE, false);
        MenuSettings menu = MenuSettings.EMPTY.with(ZMenuSettings.CLOSE_ON_DAMAGE, true);

        MenuSettings merged = pattern.withAll(menu);

        assertEquals(Optional.of(false), merged.get(ZMenuSettings.CLOSE_ON_MOVE));
        assertEquals(Optional.of(true), merged.get(ZMenuSettings.CLOSE_ON_DAMAGE));
        assertSame(pattern, pattern.withAll(MenuSettings.EMPTY));
        assertSame(menu, MenuSettings.EMPTY.withAll(menu));
    }

    @Test
    void refusesWrongValuesUnknownKeysAndSettingsNotOverridable() {
        YamlConfiguration negative = new YamlConfiguration();
        negative.set("max-move-distance", -1);
        assertThrows(IllegalArgumentException.class, () -> read(negative));

        YamlConfiguration typo = new YamlConfiguration();
        typo.set("close-on-mvoe", false);
        assertThrows(IllegalArgumentException.class, () -> read(typo));

        YamlConfiguration notOverridable = new YamlConfiguration();
        notOverridable.set("enable-anti-dupe", false);
        assertThrows(IllegalArgumentException.class, () -> read(notOverridable));

        assertThrows(IllegalArgumentException.class, () -> MenuSettings.EMPTY.with(ZMenuSettings.ANTI_DUPE, false));
        assertThrows(IllegalArgumentException.class, () -> MenuSettings.EMPTY.with(ZMenuSettings.COOLDOWN_CLICK_MILLISECONDS, -5L));
    }

    @Test
    void anAddonSettingResolvesAgainstItsOwnValues() {
        Setting<Integer> limit = Setting.integer("addon-limit").defaultValue(3).min(0).menuOverridable().build();
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("addon-limit", 9);

        MenuSettings settings = MenuSettings.read(yaml, List.of(limit));
        SettingsView server = new SettingsView() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> T get(Setting<T> setting) {
                return (T) Integer.valueOf(3);
            }
        };

        assertEquals(9, settings.resolve(limit, server));
        assertEquals(3, MenuSettings.EMPTY.resolve(limit, server));
    }
}
