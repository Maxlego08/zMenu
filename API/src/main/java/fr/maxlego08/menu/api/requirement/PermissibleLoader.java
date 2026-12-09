package fr.maxlego08.menu.api.requirement;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.button.ButtonService;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.api.menu.pattern.ActionPattern;
import fr.maxlego08.menu.api.requirement.Permissible;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Reads one type of {@link Permissible} (requirement) from the configuration, chosen by its {@code type} key.
 */
public abstract class PermissibleLoader implements Keyed {

    private final String key;

    /**
     * Creates a loader.
     *
     * @param key the type name, as written in the configuration
     */
    public PermissibleLoader(@NotNull String key) {
        this.key = key;
    }

    /**
     * Returns the key used to define the type of permissible.
     *
     * @return The key.
     */
    @Contract(pure = true)
    @NotNull
    public String getKey(){
        return this.key;
    }

    /**
     * The key of this type in {@link fr.maxlego08.menu.api.registry.Registries#PERMISSIBLE}, read from
     * {@link #getKey()} like a {@code type} written in a file.
     *
     * @return the key
     */
    @Override
    public @NotNull Key key() {
        return ZMenuKeys.parse(this.key);
    }

    /**
     * Creates a {@link Permissible} based on the provided configuration.
     *
     * @param path     The path in the configuration file.
     * @param accessor The map accessor that contains the configuration elements.
     * @param file     The file where the configuration is located.
     * @return The loaded {@link Permissible}.
     */
    @Nullable
    public abstract Permissible load(@NotNull String path,@NotNull TypedMapAccessor accessor,@NotNull File file);

    /**
     * Loads a list of Action from a configuration node.
     * The actions are loaded from the list of maps in the configuration node.
     *
     * @param buttonManager the button manager used to load the actions.
     * @param accessor      the typed map accessor to access the configuration node.
     * @param key           the key of the configuration node to read.
     * @param path          the path of the configuration file to read.
     * @param file          the file of the configuration file to read.
     * @return the list of loaded actions.
     */
    @SuppressWarnings("unchecked")
    @NotNull
    protected List<Action> loadAction(@NotNull ButtonService buttonManager,@NotNull TypedMapAccessor accessor,@NotNull String key,@NotNull String path,@NotNull File file) {
        return buttonManager.loadActions((List<Map<String, Object>>) accessor.getObject(key, new ArrayList<Map<String, Object>>()), path, file);
    }

    /**
     * Load a list of Action from a configuration node with action patterns and success flag.
     *
     * @param buttonManager the button manager used to load the actions.
     * @param accessor      the typed map accessor to access the configuration.
     * @param key           the key of the list of actions.
     * @param path          the path of the file.
     * @param file          the file of the configuration.
     * @param actionPatterns the list of action patterns to use.
     * @param useSuccess    whether to use success actions or not.
     * @param stopOnEmpty   true to append nothing (not even the action patterns) when the list itself is empty.
     * @return a list of Action.
     */
    @SuppressWarnings("unchecked")
    @NotNull
    protected List<Action> loadAction(@NotNull ButtonService buttonManager,@NotNull TypedMapAccessor accessor,@NotNull String key,@NotNull String path,@NotNull File file, @NotNull List<ActionPattern> actionPatterns, boolean useSuccess, boolean stopOnEmpty) {
        return buttonManager.loadActions((List<Map<String, Object>>) accessor.getObject(key, new ArrayList<Map<String, Object>>()), path, file, actionPatterns, useSuccess, stopOnEmpty);

    }
    /**
     * Load a list of Permissible from a configuration node.
     *
     * @param buttonManager the button manager used to load the actions.
     * @param accessor      the typed map accessor to access the configuration.
     * @param key           the key of the list of permissible.
     * @param path          the path of the file.
     * @param file          the file of the configuration.
     * @return a list of Permissible.
     */
    @SuppressWarnings("unchecked")
    @NotNull
    protected List<Permissible> loadPermissible(@NotNull ButtonService buttonManager,@NotNull TypedMapAccessor accessor,@NotNull String key,@NotNull String path,@NotNull File file) {
        return buttonManager.loadPermissible((List<Map<String, Object>>) accessor.getObject(key, new ArrayList<Map<String, Object>>()), path, file);
    }
}
