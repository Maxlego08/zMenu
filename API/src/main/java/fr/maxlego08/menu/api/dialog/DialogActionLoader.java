package fr.maxlego08.menu.api.dialog;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.dialog.option.ZDialogAction;
import net.kyori.adventure.key.Keyed;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;

import java.io.File;

/**
 * Reads an action of a dialog button from its configuration; its key is the {@code type} the action is written with.
 */
public interface DialogActionLoader extends Keyed {

    /**
     * Reads an action.
     *
     * @param plugin        the plugin
     * @param configuration the file being loaded
     * @param path          the path of the action's section in the file
     * @param file          the file being loaded, for error messages
     * @return the action
     */
    @NotNull
    ZDialogAction load(@NotNull MenuPlugin plugin, @NotNull YamlConfiguration configuration, @NotNull String path, @NotNull File file);
}
