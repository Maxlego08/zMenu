package fr.maxlego08.menu.api.button;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.button.DefaultButtonValue;
import fr.maxlego08.menu.api.config.load.ButtonDefaults;
import fr.maxlego08.menu.api.config.load.LoadContext;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

/**
 * The ButtonLoader interface defines methods for loading buttons and related configurations.
 * Examples of implementations can be found in:
 * <ul>
 *     <li><a href="https://github.com/Maxlego08/zMenu/blob/master/src/fr/maxlego08/menu/button/loader/NoneLoader.java">NoneLoader</a></li>
 *     <li><a href="https://github.com/Maxlego08/zMenu/blob/master/src/fr/maxlego08/menu/button/loader/InventoryLoader.java">InventoryLoader</a></li>
 *     <li><a href="https://github.com/Maxlego08/zMenu/blob/master/src/fr/maxlego08/menu/button/loader/HomeLoader.java">HomeLoader</a></li>
 *     <li><a href="https://github.com/Maxlego08/zMenu/blob/master/src/fr/maxlego08/menu/button/loader/NextLoader.java">NextLoader</a></li>
 *     <li><a href="https://github.com/Maxlego08/zMenu/blob/master/src/fr/maxlego08/menu/button/loader/PreviousLoader.java">PreviousLoader</a></li>
 * </ul>
 * You must specify a unique name for your button, typically in the format 'your plugin name'_'button name'.
 * For example, if your plugin is called "test" and your button is called "magic", the name should be 'test_magic'.
 * You can then return a new instance of your button with the essential elements initialized.
 */
public abstract class ButtonLoader implements Keyed {

    /**
     * The plugin that registers this loader.
     */
    protected final Plugin plugin;
    /**
     * The button type name, the {@code type} value of a button in the configuration.
     */
    protected final String name;

    /**
     * Other type names this loader answers to.
     */
    protected final List<String> aliases = new ArrayList<>();

    /**
     * Creates a loader with aliases.
     *
     * @param plugin  the plugin that registers this loader
     * @param name    the button type name
     * @param aliases other type names this loader answers to
     */
    public ButtonLoader(@NotNull Plugin plugin,@NotNull String name, String... aliases) {
        this.plugin = plugin;
        this.name = name;
        this.aliases.addAll(List.of(aliases));
    }

    /**
     * Creates a loader without aliases.
     *
     * @param plugin the plugin that registers this loader
     * @param name   the button type name
     */
    public ButtonLoader(@NotNull Plugin plugin,@NotNull String name) {
        this(plugin, name, new String[0]);
    }

    /**
     * Loads a list of strings and transforms it into integers, supporting various slot formats.
     * More information <a href="https://zmenu.groupez.dev/configurations/buttons#none_slot">here</a>.
     *
     * @param slotsAsString List of slot strings
     * @return List of slots as integers
     */
    @NotNull
    public static List<Integer> loadSlot(@NotNull List<String> slotsAsString) {
        List<Integer> slots = new ArrayList<>();
        if (!slotsAsString.isEmpty()) {
            for (String line : slotsAsString) {
                if (line.contains("-")) {
                    try {
                        String[] values = line.split("-");
                        int from = Integer.parseInt(values[0].trim());
                        int to = Integer.parseInt(values[1].trim());
                        int first = Math.min(from, to);
                        int last = Math.max(from, to);
                        slots.addAll(IntStream.rangeClosed(first, last).boxed().toList());
                    } catch (Exception ignored) {
                    }
                } else {
                    try {
                        slots.add(Integer.parseInt(line.trim()));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        return slots;
    }

    /**
     * Gets the name of the button.
     *
     * @return The button name.
     */
    @Contract(pure = true)
    @NotNull
    public String getName() {
        return this.name;
    }

    /**
     * Gets the list of aliases for the button.
     *
     * @return An unmodifiable list of aliases.
     */
    @Contract(pure = true)
    @NotNull
    public List<String> getAliases() {
        return Collections.unmodifiableList(this.aliases);
    }

    /**
     * The key of this button type in {@link fr.maxlego08.menu.api.registry.Registries#BUTTON}, read
     * from {@link #getName()} like a {@code type} written in a file.
     *
     * @return the key
     */
    @Override
    public @NotNull Key key() {
        return ZMenuKeys.parse(this.name);
    }

    /**
     * {@link #getAliases()} read like the key.
     *
     * @return the other names, as keys
     */
    public @NotNull List<Key> aliases() {
        return this.aliases.stream().map(ZMenuKeys::parse).toList();
    }

    /**
     * Gets the plugin from which the button loader originates.
     *
     * @return The plugin.
     */
    @Contract(pure = true)
    @NotNull
    public Plugin getPlugin() {
        return this.plugin;
    }

    /**
     * Loads a button based on the provided configuration.
     *
     * @param configuration      The current file configuration.
     * @param path               The current button path.
     * @param defaultButtonValue Default button values.
     * @return The loaded button.
     */
    @Nullable
    public abstract Button load(@NotNull YamlConfiguration configuration, @NotNull String path, @NotNull DefaultButtonValue defaultButtonValue);

    /**
     * Loads a button from its section. zMenu calls this method; by default it calls
     * {@link #load(YamlConfiguration, String, DefaultButtonValue)} with the context's file, path and a copy of its
     * button defaults. Changing that copy does not change the defaults zMenu reads afterwards: change them in
     * {@link #buttonDefaults(ButtonDefaults)} instead.
     *
     * @param context the button's section, with the menu's button defaults
     * @return the button, or {@code null} if it cannot be loaded
     */
    @Nullable
    public Button load(@NotNull LoadContext context) {
        ButtonDefaults defaults = context.buttonDefaults().orElseThrow(() -> new IllegalArgumentException("a button is loaded with button defaults"));
        return this.load(context.configuration(), context.path(), defaults.toValue());
    }

    /**
     * The defaults of a button of this type, before its section is read: a type can change the menu's ones, as
     * {@code next} and {@code previous} buttons are permanent unless their section says otherwise.
     *
     * @param defaults the menu's defaults
     * @return the defaults for this button
     */
    @NotNull
    public ButtonDefaults buttonDefaults(@NotNull ButtonDefaults defaults) {
        return defaults;
    }
}
