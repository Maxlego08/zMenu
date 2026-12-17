package fr.maxlego08.menu.settings;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.configuration.ZMenuSettings;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.common.utils.PlayerUtil;
import org.jetbrains.annotations.NotNull;

/**
 * Applies the zMenu settings that need more than a new value in {@link fr.maxlego08.menu.api.configuration.Configuration}
 * to take effect at once, so they can be {@link fr.maxlego08.menu.api.settings.ApplyMode#LIVE}.
 * <p>
 * Installed after the listener that copies the settings into {@code Configuration}: listeners run in the order they
 * were added, so these read the new values.
 */
public final class ZMenuSettingsEffects {

    private ZMenuSettingsEffects() {
    }

    /**
     * @param plugin   zMenu
     * @param settings zMenu's settings
     */
    public static void install(@NotNull ZMenuPlugin plugin, @NotNull Settings settings) {
        settings.listen(ZMenuSettings.HOT_RELOAD, (oldValue, newValue) -> plugin.updateHotReload());
        settings.listen(ZMenuSettings.LANGUAGE, (oldValue, newValue) -> plugin.getMessageLoader().load());
        settings.listen(update -> {
            boolean caches = update.changed(ZMenuSettings.COMPONENT_CACHE_MAX_SIZE) || update.changed(ZMenuSettings.COMPONENT_CACHE_EXPIRE_MINUTES);
            if (caches) {
                PlayerUtil.Profile.clearCache();
            }
            if (caches || update.changed(ZMenuSettings.NUMBER_STYLE)) {
                TextService.get().configure();
            }
        });
    }
}
