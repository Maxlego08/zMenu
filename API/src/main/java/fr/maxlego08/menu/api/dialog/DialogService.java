package fr.maxlego08.menu.api.dialog;

import fr.maxlego08.menu.api.dialog.handler.DialogHandlers;
import fr.maxlego08.menu.api.exception.DialogException;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.open.OpenResult;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import fr.maxlego08.menu.api.menu.session.MenuHistory;

import java.io.File;
import java.time.temporal.TemporalAmount;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * Loads, stores and opens the dialogs of zMenu and of its addons.
 */
public interface DialogService {

    /**
     * Loads a dialog file of a plugin, as {@link #loadInventory(Plugin, String)} does, with any
     * {@link InventoryException} wrapped in a {@link DialogException}.
     *
     * @param plugin   the plugin that owns the file
     * @param fileName the path of the file, relative to the plugin's data folder
     * @return the loaded dialog, or null when a dialog of that plugin is already loaded under the same name
     * @throws DialogException if the file does not exist or cannot be read
     */
    DialogInventory loadDialog(Plugin plugin, String fileName) throws DialogException;

    /**
     * Finds a loaded dialog by name: {@code <plugin>:<name>}, or only {@code <name>}, which searches every plugin (only
     * zMenu with {@code enable-inventory-paths}).
     *
     * @param name the name of the dialog
     * @return the dialog, or empty if none is loaded under that name
     */
    Optional<DialogInventory> getDialog(String name);

    /**
     * Finds a loaded dialog of a plugin.
     *
     * @param pluginName the name of the plugin, case ignored
     * @param fileName   the name of the dialog
     * @return the dialog, or empty if the plugin or the dialog does not exist
     */
    Optional<DialogInventory> getDialog(String pluginName, String fileName);

    /**
     * Finds a loaded dialog of a plugin.
     *
     * @param plugin   the plugin that loaded the dialog
     * @param fileName the name of the dialog
     * @return the dialog, or empty if none is loaded under that name
     */
    Optional<DialogInventory> getDialog(Plugin plugin, String fileName);

    /**
     * Removes the dialogs with this name, read as {@link #getDialog(String)} reads a name without a plugin.
     *
     * @param name the name of the dialog
     */
    void deleteDialog(String name);

    /**
     * Removes every dialog loaded by a plugin.
     *
     * @param plugin the plugin
     */
    void deleteDialog(Plugin plugin);

    /**
     * Loads the dialog files and the dialogs registered in code again, then generates the resource pack of the canvases.
     */
    void loadDialogs();

    /**
     * Loads a dialog file of a plugin.
     *
     * @param plugin   the plugin that owns the file
     * @param fileName the path of the file, relative to the plugin's data folder
     * @return the loaded dialog, or null when a dialog of that plugin is already loaded under the same name
     * @throws DialogException    if the file does not exist or a dialog value is wrong
     * @throws InventoryException if the file cannot be read
     */
    DialogInventory loadInventory(Plugin plugin, String fileName) throws DialogException, InventoryException;

    /**
     * Loads a dialog file for a plugin.
     *
     * @param plugin the plugin the dialog is loaded for
     * @param file   the dialog file
     * @return the loaded dialog, or null when a dialog of that plugin is already loaded under the same name
     * @throws DialogException    if a dialog value is wrong
     * @throws InventoryException if the file cannot be read
     */
    DialogInventory loadInventory(Plugin plugin, File file) throws DialogException, InventoryException;

    /**
     * Loads a dialog file of a plugin.
     *
     * @param plugin      the plugin that owns the file
     * @param fileName    the path of the file, relative to the plugin's data folder
     * @param dialogClass the class of the dialog; the dialog type of the file decides the class that is built
     * @return the loaded dialog, or null when a dialog of that plugin is already loaded under the same name
     * @throws DialogException    if the file does not exist or a dialog value is wrong
     * @throws InventoryException if the file cannot be read
     */
    DialogInventory loadInventory(Plugin plugin, String fileName, Class<? extends DialogInventory> dialogClass) throws DialogException, InventoryException;

    /**
     * Loads a dialog file for a plugin.
     *
     * @param plugin      the plugin the dialog is loaded for
     * @param file        the dialog file
     * @param dialogClass the class of the dialog; the dialog type of the file decides the class that is built
     * @return the loaded dialog, or null when a dialog of that plugin is already loaded under the same name
     * @throws DialogException    if a dialog value is wrong
     * @throws InventoryException if the file cannot be read
     */
    DialogInventory loadInventory(Plugin plugin, File file, Class<? extends DialogInventory> dialogClass) throws DialogException, InventoryException;

    //void registerBuilder(DialogBuilder builder);

    /**
     * Opens a dialog: the menu of the request must be a {@link DialogInventory}. Its {@link MenuOpenRequest#data()} is
     * read as {@code %open_<key>%} in the whole dialog and kept while a canvas draws it again; its
     * {@link fr.maxlego08.menu.api.menu.open.OpenData#state()} gives the initial canvas values, unless the cause is
     * {@link fr.maxlego08.menu.api.menu.open.OpenCause#REFRESH}. A player whose client cannot show dialogs gets the
     * dialog's fallback inventory.
     *
     * <pre>{@code
     * dialogs.open(MenuOpenRequest.builder(player, dialog).data("target", target.getName()).build());
     * }</pre>
     *
     * @param request what to open
     * @return what came of it
     * @since 1.2.0.0
     */
    @NotNull
    OpenResult open(@NotNull MenuOpenRequest request);

    /**
     * Opens a dialog to a player, as {@link #open(MenuOpenRequest)} does with a plain request.
     *
     * @param player the player
     * @param dialog the dialog to open
     */
    default void openDialog(Player player, DialogInventory dialog) {
        this.open(MenuOpenRequest.of(player, dialog));
    }

    /**
     * Opens a dialog to a player with the history of the menus opened before, used to go back.
     *
     * @param player          the player
     * @param dialogInventory the dialog to open
     * @param history         the menus opened before
     */
    default void openDialog(Player player, DialogInventory dialogInventory, MenuHistory history) {
        this.open(MenuOpenRequest.builder(player, dialogInventory).history(history).build());
    }

    /**
     * Returns every loaded dialog.
     *
     * @return the loaded dialogs
     */
    Collection<DialogInventory> getDialogs();

    /**
     * Forgets the open dialogs and their click actions, then loads every dialog again, as {@link #loadDialogs()} does.
     */
    void reloadDialogs();

    /**
     * Returns the names of the loaded dialogs, as {@code <plugin>:<name>}.
     *
     * @return an unmodifiable set of names
     */
    Set<String> getDialogNames();

    /**
     * Creates the custom click action of a dialog button. It is kept in the player's click table, like the
     * click areas of canvases, instead of a Paper click callback: opening another dialog for the player
     * forgets it, so the buttons of the dialogs opened before stop working.
     *
     * @param viewer   The player the dialog is shown to.
     * @param action   What a click does, on the player's thread, with the values of the dialog inputs.
     * @param uses     How many clicks work, or {@code ClickCallback.UNLIMITED_USES}.
     * @param lifetime How long the click works, or null for {@code ClickCallback.DEFAULT_LIFETIME}.
     * @return The dialog action.
     */
    @NotNull
    DialogAction clickAction(@NotNull Player viewer, @NotNull BiConsumer<Player, DialogResponseView> action, int uses, @Nullable TemporalAmount lifetime);

    /**
     * The name of a dialog as actions, commands, the canvas state and handlers use it: {@code <plugin>:<name>}, the
     * plugin that loaded it and its file name (with {@code enable-inventory-paths}, its path in zMenu's folder).
     *
     * @param dialog a loaded dialog
     * @return its name
     * @since 1.2.0.0
     */
    @NotNull
    String name(@NotNull DialogInventory dialog);

    /**
     * The handlers of a plugin: Java code run on the clicks, changes and answers of dialogs, removed when the plugin
     * disables.
     *
     * @param plugin the plugin
     * @return its handlers
     * @since 1.2.0.0
     */
    @NotNull
    DialogHandlers handlers(@NotNull Plugin plugin);

    /**
     * Registers a dialog written in code, such as a {@link fr.maxlego08.menu.api.dialog.builder.DialogBuilder}
     * section, named {@code <plugin>:<name>} as a file {@code dialogs/<name>.yml} of the plugin would be: the
     * {@code dialog} action, {@code /zm dialogs open}, the canvas state and the handlers name it the same way.
     * <p>
     * The supplier runs at each dialog load (zMenu's enable, {@code /zm reload}), so the dialog can follow the
     * plugin's own configuration. Called from {@link fr.maxlego08.menu.api.MenuPlugin#registerAddon} in
     * {@code onLoad}, the dialog is in the first resource pack; called later, it is loaded at once and the pack is
     * generated again on the next tick. A dialog the plugin loaded from a file under the same name wins, with a
     * warning. The dialog is removed when the plugin disables.
     *
     * @param plugin   the plugin
     * @param name     the name of the dialog, without {@code .yml}: letters, digits, {@code _} and {@code -}
     * @param supplier gives the section of the dialog
     * @since 1.2.0.0
     */
    void register(@NotNull Plugin plugin, @NotNull String name, @NotNull Supplier<? extends ConfigurationSection> supplier);

    /**
     * Like {@link #register}, for a dialog the server owner can edit: the file
     * {@code plugins/<plugin>/dialogs/<name>.yml} is read at each dialog load, and written from the supplier first
     * when it does not exist, as {@code saveResource} does.
     *
     * @param plugin   the plugin
     * @param name     the name of the dialog and its file, without {@code .yml}
     * @param supplier gives the default section of the dialog
     * @since 1.2.0.0
     */
    void registerDefault(@NotNull Plugin plugin, @NotNull String name, @NotNull Supplier<? extends ConfigurationSection> supplier);
}
