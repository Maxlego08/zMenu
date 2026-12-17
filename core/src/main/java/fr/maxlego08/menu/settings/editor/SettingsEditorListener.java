package fr.maxlego08.menu.settings.editor;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Forgets the pending settings changes of a player who leaves.
 */
public final class SettingsEditorListener implements Listener {

    private final SettingsEditor editor;

    public SettingsEditorListener(@NotNull SettingsEditor editor) {
        this.editor = editor;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        this.editor.forget(event.getPlayer().getUniqueId());
    }
}
