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

public interface DialogService {

    DialogInventory loadDialog(Plugin plugin, String fileName) throws DialogException;

    Optional<DialogInventory> getDialog(String name);

    Optional<DialogInventory> getDialog(String pluginName, String fileName);

    Optional<DialogInventory> getDialog(Plugin plugin, String fileName);

    void deleteDialog(String name);

    void deleteDialog(Plugin plugin);

    void loadDialogs();

    DialogInventory loadInventory(Plugin plugin, String fileName) throws DialogException, InventoryException;

    DialogInventory loadInventory(Plugin plugin, File file) throws DialogException, InventoryException;

    DialogInventory loadInventory(Plugin plugin, String fileName, Class<? extends DialogInventory> dialogClass) throws DialogException, InventoryException;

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

    default void openDialog(Player player, DialogInventory dialog) {
        this.open(MenuOpenRequest.of(player, dialog));
    }

    default void openDialog(Player player, DialogInventory dialogInventory, MenuHistory history) {
        this.open(MenuOpenRequest.builder(player, dialogInventory).history(history).build());
    }

    Collection<DialogInventory> getDialogs();

    void reloadDialogs();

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
