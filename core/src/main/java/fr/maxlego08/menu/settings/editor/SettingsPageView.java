package fr.maxlego08.menu.settings.editor;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Shows the pages of the settings editor. {@link PaperSettingsView} shows them as Paper dialogs; tests record them.
 */
@FunctionalInterface
public interface SettingsPageView {

    /**
     * Shows a page; the buttons of the page shown before stop working.
     *
     * @param player the player
     * @param page   the page
     */
    void show(@NotNull Player player, @NotNull SettingsPage page);
}
