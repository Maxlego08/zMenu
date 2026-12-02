package fr.maxlego08.menu.settings.editor;

import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingMessage;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.settings.SettingsTransaction;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What a player is editing: the pending changes, kept while they move between pages, and the values they typed that
 * are not valid, shown again with their problems.
 */
final class SettingsSession {

    final Settings settings;
    final Map<Setting<?>, List<SettingMessage>> errors = new LinkedHashMap<>();
    final Map<Setting<?>, String> typed = new HashMap<>();
    SettingsTransaction transaction;

    SettingsSession(@NotNull Settings settings) {
        this.settings = settings;
        this.transaction = settings.edit();
    }

    void clear(@NotNull Setting<?> setting) {
        this.errors.remove(setting);
        this.typed.remove(setting);
    }

    void restart() {
        this.transaction = this.settings.edit();
        this.errors.clear();
        this.typed.clear();
    }
}
