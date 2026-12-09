package fr.maxlego08.menu.api.config.load;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.registry.RegistryAccess;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.Optional;

/**
 * Everything a loader needs to read one section of a file: who the file belongs to, where the section is, the
 * registries, the menu being loaded and the defaults of its buttons, and where to report problems. It replaces the
 * {@code Object...} arguments of the loaders.
 */
public interface LoadContext {

    /**
     * Returns the zMenu plugin.
     *
     * @return zMenu
     */
    @NotNull MenuPlugin plugin();

    /**
     * Returns the plugin the file belongs to.
     *
     * @return the plugin the file belongs to: zMenu for its own folders, an addon for the files it loads
     */
    @NotNull Plugin owner();

    /**
     * Returns the file being read.
     *
     * @return the file being read
     */
    @NotNull File file();

    /**
     * Returns the parsed content of the whole file.
     *
     * @return the whole file
     */
    @NotNull YamlConfiguration configuration();

    /**
     * The path of the section in {@link #configuration()}, ending with a dot, or empty for the root: the form the loaders
     * written before {@link LoadContext} take.
     *
     * @return the path
     */
    @NotNull String path();

    /**
     * Returns the section at {@link #path()}.
     *
     * @return the section being read, or {@code null} if the path names no section
     */
    @Nullable ConfigurationSection section();

    /**
     * Returns the registries to resolve keys against.
     *
     * @return the registries
     */
    @NotNull RegistryAccess registries();

    /**
     * Returns the menu being loaded.
     *
     * @return the menu being loaded, when the section belongs to one
     */
    @NotNull Optional<Menu> menu();

    /**
     * Returns the defaults of the buttons read in this section.
     *
     * @return the defaults of the buttons read here, when the section belongs to a menu
     */
    @NotNull Optional<ButtonDefaults> buttonDefaults();

    /**
     * Returns the reporter for this section.
     *
     * @return where problems are reported, with the file and this section's path
     */
    @NotNull LoadReporter report();

    /**
     * Returns the context of a nested section.
     *
     * @param key a key of this section
     * @return the context of that nested section: same file, menu and defaults
     */
    @NotNull LoadContext child(@NotNull String key);

    /**
     * Returns the context of another section of the same file.
     *
     * @param path a path in the same file, ending with a dot (or empty for the root)
     * @return the context of that section
     */
    @NotNull LoadContext at(@NotNull String path);

    /**
     * Returns a copy of this context bound to a menu.
     *
     * @param menu the menu the section belongs to, or {@code null} for none
     * @return the same context, for that menu
     */
    @NotNull LoadContext withMenu(@Nullable Menu menu);

    /**
     * Returns a copy of this context with other button defaults.
     *
     * @param defaults the defaults of the buttons read here, or {@code null} for none
     * @return the same context, with these defaults
     */
    @NotNull LoadContext withButtonDefaults(@Nullable ButtonDefaults defaults);
}
