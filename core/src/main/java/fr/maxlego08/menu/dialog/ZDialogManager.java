package fr.maxlego08.menu.dialog;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.loader.context.ZLoadContext;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.config.Loader;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.dialog.DialogActionLoader;
import fr.maxlego08.menu.api.dialog.DialogService;
import fr.maxlego08.menu.api.dialog.canvas.CanvasManager;
import fr.maxlego08.menu.api.dialog.canvas.CanvasStateService;
import fr.maxlego08.menu.api.dialog.option.DialogFallback;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.ZInventoryManager;
import fr.maxlego08.menu.click.PendingUse;
import fr.maxlego08.menu.click.PendingUses;
import fr.maxlego08.menu.api.event.MenuOpenEvent;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.open.OpenCause;
import fr.maxlego08.menu.api.menu.open.OpenData;
import fr.maxlego08.menu.api.menu.open.OpenResult;
import fr.maxlego08.menu.api.menu.session.MenuHistory;
import fr.maxlego08.menu.api.exception.DialogException;
import fr.maxlego08.menu.api.exception.DialogFileNotFound;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.dialog.inventory.DialogListDialogInventory;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.dialog.DialogType;
import fr.maxlego08.menu.dialog.loader.ConfirmationDialogInventoryTypeLoader;
import fr.maxlego08.menu.dialog.loader.DialogInventoryTypeLoader;
import fr.maxlego08.menu.dialog.loader.DialogListDialogInventoryTypeLoader;
import fr.maxlego08.menu.dialog.loader.MultiActionDialogInventoryTypeLoader;
import fr.maxlego08.menu.dialog.loader.NoticeDialogInventoryTypeLoader;
import fr.maxlego08.menu.dialog.loader.ServerLinksDialogInventoryTypeLoader;
import fr.maxlego08.menu.registry.CoreRegistries;
import fr.maxlego08.menu.registry.FolderMenus;
import fr.maxlego08.menu.registry.TypeLoader;
import fr.maxlego08.menu.registry.ZRegistryManager;
import fr.maxlego08.menu.api.registry.RegistryManager;
import fr.maxlego08.menu.api.registry.WritableRegistry;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.api.dialog.option.DialogListEntry;
import fr.maxlego08.menu.api.version.ClientVersionManager;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.common.utils.PluginUtils;
import fr.maxlego08.menu.dialog.canvas.state.CanvasStateActions;
import fr.maxlego08.menu.api.dialog.handler.DialogHandlers;
import fr.maxlego08.menu.api.event.DialogResponseEvent;
import fr.maxlego08.menu.api.menu.session.MenuSession;
import fr.maxlego08.menu.dialog.click.DialogClicks;
import fr.maxlego08.menu.dialog.handler.DialogHandlerRegistry;
import fr.maxlego08.menu.dialog.handler.Interactions;
import fr.maxlego08.menu.dialog.inventory.AbstractDialogInventory;
import fr.maxlego08.menu.dialog.loader.DialogLoader;
import fr.maxlego08.menu.dialog.loader.dialogaction.ZCustomClickDialogActionLoader;
import fr.maxlego08.menu.dialog.loader.dialogaction.ZStaticDialogActionLoader;
import fr.maxlego08.menu.itemstack.ZBuildContext;
import fr.maxlego08.menu.meta.ComponentMeta;
import fr.maxlego08.menu.zcore.logger.Logger;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.robie.minimessageflow.Placeholder;
import io.papermc.paper.connection.PlayerGameConnection;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.event.player.PlayerCustomClickEvent;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import net.kyori.adventure.nbt.api.BinaryTagHolder;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.time.temporal.TemporalAmount;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.regex.Pattern;

public class ZDialogManager implements DialogService, Listener {
    private final MenuPlugin menuPlugin;

    private final FolderMenus<DialogInventory> dialogs;
    private final Map<UUID, Shown> activeDialogs = new ConcurrentHashMap<>();
    private final DialogClicks clicks = new DialogClicks(System::currentTimeMillis);
    private final DialogHandlerRegistry handlers = new DialogHandlerRegistry();
    private static final Pattern CODE_DIALOG_NAME = Pattern.compile("[A-Za-z0-9_-]+");
    private final List<CodeDialog> codeDialogs = new CopyOnWriteArrayList<>();
    private final Set<DialogInventory> fromCode = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean packPending = new AtomicBoolean();
    private volatile boolean loaded;

    private final ComponentMeta paperComponent;

    public ZDialogManager(final MenuPlugin menuPlugin) {
        this.menuPlugin = menuPlugin;
        this.paperComponent = ((ComponentMeta) menuPlugin.getMetaUpdater());
        this.dialogs = new FolderMenus<>(menuPlugin, (ZRegistryManager) menuPlugin.getInventoryManager().getRegistries(), Registries.DIALOG, "dialogs",
                file -> this.parse(menuPlugin, file, AbstractDialogInventory.class),
                (dialog, key) -> {
                    if (dialog instanceof AbstractDialogInventory abstractDialog) abstractDialog.setKey(key);
                }, dialog -> {
                });
        WritableRegistry<TypeLoader<DialogInventoryTypeLoader<?>>> types = ((ZRegistryManager) menuPlugin.getInventoryManager().getRegistries()).writable(CoreRegistries.DIALOG_TYPE);
        types.register(menuPlugin, new TypeLoader<>(TypeLoader.key(DialogType.NOTICE), new NoticeDialogInventoryTypeLoader()));
        types.register(menuPlugin, new TypeLoader<>(TypeLoader.key(DialogType.CONFIRMATION), new ConfirmationDialogInventoryTypeLoader()));
        types.register(menuPlugin, new TypeLoader<>(TypeLoader.key(DialogType.MULTI_ACTION), new MultiActionDialogInventoryTypeLoader()));
        types.register(menuPlugin, new TypeLoader<>(TypeLoader.key(DialogType.SERVER_LINKS), new ServerLinksDialogInventoryTypeLoader()));
        types.register(menuPlugin, new TypeLoader<>(TypeLoader.key(DialogType.DIALOG_LIST), new DialogListDialogInventoryTypeLoader()));
    }

    public void enable() {
        RegistryManager registries = this.menuPlugin.getInventoryManager().getRegistries();
        WritableRegistry<DialogActionLoader> dialogActionLoaderWritableRegistry = registries.writable(Registries.DIALOG_ACTION);
        dialogActionLoaderWritableRegistry.register(this.menuPlugin, new ZCustomClickDialogActionLoader());
        dialogActionLoaderWritableRegistry.register(this.menuPlugin, new ZStaticDialogActionLoader());
    }

    @Override
    public DialogInventory loadDialog(Plugin plugin, String fileName) throws DialogException {
        try {
            return this.loadInventory(plugin, fileName);
        } catch (InventoryException e) {
            throw new DialogException("Failed to load dialog: " + e.getMessage());
        }
    }

    @Override
    public Optional<DialogInventory> getDialog(String dialogName) {
        Optional<DialogInventory> dialogs;
        if (dialogName.contains(":")){
            String[] values = dialogName.split(":",2);
            dialogs = this.getDialog(values[0], values[1]);
        } else {
            dialogs = this.getDialogOptional(dialogName);
        }
        return dialogs;
    }
    public Optional<DialogInventory> getDialogOptional(String name) {
        // With enable-inventory-paths, a name without a plugin only names a dialog of zMenu, as for the inventories
        if (Configuration.enableInventoryPaths) return this.getDialog(this.menuPlugin, name);
        for (DialogInventory dialog : this.dialogs.all()) {
            if (names(dialog, name)) {
                return Optional.of(dialog);
            }
        }
        return Optional.empty();
    }
    @Override
    public Optional<DialogInventory> getDialog(String pluginName, String fileName) {
        Optional<Plugin> plugin = PluginUtils.getPluginIgnoreCase(pluginName);
        return plugin.isEmpty() || fileName == null ? Optional.empty() : this.getDialog(plugin.get(), fileName);
    }

    @Override
    public Optional<DialogInventory> getDialog(Plugin plugin, String fileName) {
        return this.dialogs.of(plugin).stream()
                .filter(dialog -> names(dialog, fileName))
                .findFirst();
    }

    @Override
    public void deleteDialog(String name) {
        // Read as getDialog(String) reads it: with enable-inventory-paths, only a dialog of zMenu
        if (Configuration.enableInventoryPaths) {
            this.dialogs.removeIf(this.menuPlugin, dialog -> names(dialog, name));
        } else {
            this.dialogs.removeEverywhereIf(dialog -> names(dialog, name));
        }
    }

    @Override
    public void deleteDialog(Plugin plugin) {
        this.dialogs.removeAll(plugin);
    }

    @Override
    public void loadDialogs() {
        this.dialogs.reload();
        for (CodeDialog codeDialog : this.codeDialogs) this.loadCode(codeDialog);

        this.validateDialogLists();

        CanvasManager canvasManager = this.menuPlugin.getCanvasManager();
        if (canvasManager != null) {
            canvasManager.regenerate("the dialogs were loaded");
        }
        this.loaded = true;
    }

    /**
     * A dialog registered by a plugin: from code, or from a file written from code when it is missing.
     */
    private record CodeDialog(@NotNull Plugin plugin, @NotNull String name, @NotNull Supplier<? extends ConfigurationSection> supplier, boolean file) {

        @NotNull File path() {
            return new File(new File(this.plugin.getDataFolder(), "dialogs"), this.name + ".yml");
        }
    }

    @Override
    public void register(@NotNull Plugin plugin, @NotNull String name, @NotNull Supplier<? extends ConfigurationSection> supplier) {
        this.register(new CodeDialog(plugin, name, supplier, false));
    }

    @Override
    public void registerDefault(@NotNull Plugin plugin, @NotNull String name, @NotNull Supplier<? extends ConfigurationSection> supplier) {
        this.register(new CodeDialog(plugin, name, supplier, true));
    }

    private void register(@NotNull CodeDialog codeDialog) {
        if (!CODE_DIALOG_NAME.matcher(codeDialog.name()).matches()) {
            throw new IllegalArgumentException("a dialog name holds letters, digits, _ and - only: " + codeDialog.name());
        }
        if (codeDialog.plugin().getName().equals(this.menuPlugin.getName())) {
            throw new IllegalArgumentException("zMenu's own dialogs are files of its dialogs folder");
        }
        this.codeDialogs.removeIf(other -> other.plugin().equals(codeDialog.plugin()) && other.name().equalsIgnoreCase(codeDialog.name()));
        this.codeDialogs.add(codeDialog);
        if (!this.loaded) return;
        this.loadCode(codeDialog);
        this.schedulePack(codeDialog.plugin().getName() + ":" + codeDialog.name() + " was registered");
    }

    private void loadCode(@NotNull CodeDialog codeDialog) {
        File file = codeDialog.path();
        String name = codeDialog.plugin().getName() + ":" + codeDialog.name();
        try {
            AbstractDialogInventory dialog;
            if (codeDialog.file()) {
                if (!file.exists()) {
                    if (!file.getParentFile().exists() && !file.getParentFile().mkdirs()) throw new IOException("cannot create " + file.getParentFile());
                    copy(codeDialog.supplier().get()).save(file);
                }
                dialog = this.parse(codeDialog.plugin(), file, YamlConfiguration.loadConfiguration(file));
            } else {
                Optional<DialogInventory> fromFile = this.dialogs.of(codeDialog.plugin()).stream()
                        .filter(other -> !this.fromCode.contains(other) && names(other, codeDialog.name()))
                        .findFirst();
                if (fromFile.isPresent()) {
                    Logger.info("The dialog " + name + " registered in code is not loaded: " + codeDialog.plugin().getName() + " loaded a file of that name",
                            Logger.LogType.WARNING);
                    return;
                }
                dialog = this.parse(codeDialog.plugin(), file, copy(codeDialog.supplier().get()));
            }
            this.fromCode.removeIf(other -> other.key().equals(dialog.key()));
            if (!this.dialogs.add(codeDialog.plugin(), dialog, file)) return;
            if (!codeDialog.file()) this.fromCode.add(dialog);
        } catch (Exception exception) {
            Logger.info("The dialog " + name + " cannot be loaded: " + exception.getMessage(), Logger.LogType.ERROR);
            if (Configuration.enableDebug) Logger.error(exception);
        }
    }

    /**
     * A copy of a section in a new YAML document, as a file would be read: the loaders need a YAML root.
     */
    private static @NotNull YamlConfiguration copy(@Nullable ConfigurationSection section) {
        if (section == null) throw new IllegalArgumentException("the supplier gave no section");
        YamlConfiguration configuration = new YamlConfiguration();
        section.getValues(true).forEach((path, value) -> {
            if (value instanceof Map<?, ?> map) {
                configuration.createSection(path, map);
            } else if (!(value instanceof ConfigurationSection)) {
                configuration.set(path, value);
            }
        });
        return configuration;
    }

    /**
     * Generates the resource pack again on the next tick, once for every dialog loaded in the meantime, for the
     * dialogs loaded after the pack.
     */
    private void schedulePack(@NotNull String reason) {
        CanvasManager canvasManager = this.menuPlugin.getCanvasManager();
        if (canvasManager == null || !this.packPending.compareAndSet(false, true)) return;
        this.menuPlugin.getScheduler().runNextTick(task -> {
            this.packPending.set(false);
            canvasManager.regenerate(reason);
        });
    }

    private void validateDialogLists() {
        for (DialogInventory dialog : this.getDialogs()) {
            if (!(dialog instanceof DialogListDialogInventory dialogList)) continue;

            for (DialogListEntry entry : dialogList.getEntries()) {
                boolean exists = switch (entry.source()) {
                    case ZMENU -> this.getDialog(entry.reference()).isPresent();
                    case REGISTRY -> {
                        NamespacedKey key = NamespacedKey.fromString(entry.reference());
                        yield key != null && RegistryAccess.registryAccess().getRegistry(RegistryKey.DIALOG).get(key) != null;
                    }
                };
                if (!exists) {
                    Logger.info("The dialog list " + dialog.getFileName() + " references the dialog " + entry.reference() + " which does not exist, it will be skipped.", Logger.LogType.WARNING);
                }
            }
        }
    }

    @Override
    public DialogInventory loadInventory(Plugin plugin, String fileName) throws DialogException, InventoryException {
        return this.loadInventory(plugin, fileName, AbstractDialogInventory.class);
    }

    @Override
    public DialogInventory loadInventory(Plugin plugin, File file) throws DialogException, InventoryException {
        return this.loadInventory(plugin, file, AbstractDialogInventory.class);
    }

    @Override
    public DialogInventory loadInventory(Plugin plugin, String fileName, Class<? extends DialogInventory> dialogClass)
            throws DialogException, InventoryException {
        File file = new File(plugin.getDataFolder(), fileName);
        if (!file.exists()) {
            throw new DialogFileNotFound("Dialog file not found: " + fileName + " in " +
                    plugin.getDataFolder().getAbsolutePath() + "/" + fileName);
        }
        return this.loadInventory(plugin, file, dialogClass);
    }

    @Override
    public DialogInventory loadInventory(Plugin plugin, File file, Class<? extends DialogInventory> dialogClass)
            throws DialogException, InventoryException {
        AbstractDialogInventory dialog = this.parse(plugin, file, YamlConfiguration.loadConfiguration(file));
        if (!this.dialogs.add(plugin, dialog, file)) return null;

        if (Configuration.enableInformationMessage) {
            Logger.info(file.getPath() + " loaded successfully!");
        }
        if (this.loaded && !plugin.getName().equals(this.menuPlugin.getName())) this.schedulePack(file.getName() + " of " + plugin.getName() + " was loaded");

        return dialog;
    }

    /**
     * Reads a dialog file, without registering it anywhere.
     */
    private AbstractDialogInventory parse(Plugin plugin, File file, Class<? extends DialogInventory> dialogClass) throws InventoryException {
        return this.parse(plugin, file, YamlConfiguration.loadConfiguration(file));
    }

    /**
     * Reads a dialog from its YAML, as the file {@code file} would hold it, without registering it anywhere.
     */
    private AbstractDialogInventory parse(Plugin plugin, File file, YamlConfiguration configuration) throws InventoryException {
        Loader<AbstractDialogInventory> loader = new DialogLoader(this.menuPlugin, this);
        AbstractDialogInventory dialog = loader.load(ZLoadContext.of(this.menuPlugin, plugin, file, configuration));
        if (!plugin.getName().equals(this.menuPlugin.getName())) dialog.setKey(ZMenuKeys.fileKey(plugin.getName(), dialog.getFileName()));
        return dialog;
    }

    @Override
    public void reloadDialogs() {
        this.activeDialogs.clear();
        this.clicks.clearAll();

        this.loadDialogs();
        ((ZInventoryManager) this.menuPlugin.getInventoryManager()).updateOpenItems();
        ((ZInventoryManager) this.menuPlugin.getInventoryManager()).getOpenItems().reportCustomItems();

        Logger.info("Dialogs reloaded successfully!");
    }

    @Override
    public @NotNull OpenResult open(@NotNull MenuOpenRequest request) {
        Player player = request.player();
        if (!(request.menu() instanceof DialogInventory requestedDialog)) {
            Logger.info(request.menu().key().asString() + " is not a dialog, open it with its own service", Logger.LogType.ERROR);
            return OpenResult.FAILED;
        }
        PendingUses pendingUses = ((ZInventoryManager) this.menuPlugin.getInventoryManager()).getPendingUses();
        PendingUse pendingUse = pendingUses.accept(player);
        if (!this.menuPlugin.getClientVersionManager().supportsDialogs(player)) {
            if (!this.checkRequirement(requestedDialog.getOpenRequirement(), player)) return OpenResult.DENIED;
            OpenResult[] result = {OpenResult.FAILED};
            pendingUses.offerDuring(pendingUse, () -> result[0] = this.openFallbackInventory(player, requestedDialog, request.history(), request.data()));
            return result[0];
        }

        MenuOpenEvent openEvent = new MenuOpenEvent(request);
        pendingUses.offerDuring(pendingUse, openEvent::call);
        if (openEvent.isCancelled()) return pendingUse != null && pendingUse.isTaken() ? OpenResult.OPENED : OpenResult.CANCELLED;

        MenuOpenRequest opened = openEvent.getRequest();
        DialogInventory dialogInventory = opened.menu() instanceof DialogInventory changed ? changed : requestedDialog;
        MenuHistory history = opened.history();
        OpenData data = opened.data();

        Player targetPlayer = Bukkit.getPlayer(dialogInventory.getTargetPlayerNameTemplate() == null ? player.getName()
                : dialogInventory.getTargetPlayerNameTemplate().render(Placeholder.empty(), player));
        if (targetPlayer == null) {
            targetPlayer = player;
        }

        try {
            boolean canOpen = this.checkRequirement(dialogInventory.getOpenRequirement(), player);
            if (!canOpen){
                return OpenResult.DENIED;
            }
            if (pendingUse != null && !pendingUse.take()) return OpenResult.DENIED;

            MenuView fakeInventory = this.menuPlugin.getInventoryManager().detachedView();
            Placeholders placeholders = new Placeholders();
            placeholders.register("player", player.getName());
            if (!data.values().isEmpty()) placeholders.registerRawLookup(OpenData.PLACEHOLDER_PREFIX, data.values()::get);
            CanvasManager canvasManager = this.menuPlugin.getCanvasManager();
            if (canvasManager != null) {
                String fileName = reference(dialogInventory);
                CanvasStateService state = canvasManager.getStateService();
                state.onOpen(player.getUniqueId(), fileName);
                if (!opened.cause().equals(OpenCause.REFRESH)) {
                    data.state().forEach((key, value) -> state.set(player.getUniqueId(), fileName, key, value, CanvasStateService.Keep.OPEN));
                }
                placeholders.register(CanvasStateActions.DIALOG_PLACEHOLDER, fileName);
                placeholders.registerRawLookup(CanvasStateActions.PREFIX, key -> CanvasStateActions.lookup(state.get(player.getUniqueId(), fileName, key), key));
            }

            Player builtFor = targetPlayer;
            ((ZInventoryManager) this.menuPlugin.getInventoryManager()).session(player).opened(dialogInventory, null, 1, 1, history, data);
            this.clicks.open(player.getUniqueId(), () -> player.showDialog(dialogInventory.buildDialog(builtFor, this.paperComponent, fakeInventory, placeholders)));
            if (pendingUse != null) pendingUse.shown();

            Shown shown = new Shown(dialogInventory, closesOnClick(dialogInventory, builtFor, placeholders));
            Shown previous = this.activeDialogs.put(player.getUniqueId(), shown);
            boolean refreshed = previous != null && previous.dialog == dialogInventory && previous.onScreen;
            if (!refreshed) {
                if (previous != null) this.runCloseActions(player, previous);
                Action.runAll(dialogInventory.getOpenActions(), this.menuPlugin.getInventoryManager().context(player, dialogInventory, placeholders, MenuTrigger.OPEN));
            }
            if (pendingUse != null) pendingUse.runLastUse();
            return OpenResult.OPENED;
        } catch (Exception e) {
            if (pendingUse != null) pendingUse.giveBack();
            if (Configuration.enableInformationMessage){
                Logger.info("Failed to open dialog for player: " + player.getName()+" error :"+ e.getMessage(), Logger.LogType.ERROR);
                if (Configuration.enableDebug){
                    Logger.info("Error details: "+e, Logger.LogType.ERROR);
                    Logger.error(e);
                }
            }
            return OpenResult.FAILED;
        }
    }

    /**
     * Opens the inventory configured under {@code fallback-inventory} for a player whose
     * client cannot render dialogs, with the history and data of the dialog. Sends a message when no usable fallback
     * exists, so the player is never left with nothing happening.
     */
    private @NotNull OpenResult openFallbackInventory(Player player, DialogInventory dialogInventory, MenuHistory history, OpenData data) {
        DialogFallback fallback = dialogInventory.getFallbackInventory();

        if (fallback == null || !fallback.isValid()) {
            MessageUtils.message(player, Message.DIALOG_NOT_SUPPORTED, Placeholders.raw("version", ClientVersionManager.DIALOG_MINIMUM_VERSION.toString()));
            return OpenResult.FAILED;
        }

        Optional<Menu> optional = this.menuPlugin.getInventoryManager().findInventory(fallback.plugin() + ":" + fallback.inventoryName());
        if (optional.isEmpty()) {
            MessageUtils.message(player, Message.INVENTORY_NOT_FOUND, Placeholders.raw("name", dialogInventory.getFileName()).withRaw("toName", fallback.inventoryName()));
            return OpenResult.FAILED;
        }

        try {
            return this.menuPlugin.getInventoryManager().open(MenuOpenRequest.builder(player, optional.get()).page(fallback.page()).history(history).data(data).build());
        } catch (Exception exception) {
            Logger.info("Failed to open the fallback inventory " + fallback.inventoryName() + " of the dialog " + dialogInventory.getFileName() + " for " + player.getName() + ": " + exception.getMessage(), Logger.LogType.ERROR);
            if (Configuration.enableDebug) Logger.error(exception);
            return OpenResult.FAILED;
        }
    }

    /**
     * Gets the active dialog for a player
     */
    public Optional<DialogInventory> getActiveDialog(Player player) {
        return Optional.ofNullable(this.activeDialogs.get(player.getUniqueId())).map(shown -> shown.dialog);
    }

    /**
     * Removes the active dialog for a player
     */
    public void removeActiveDialog(@NotNull Player player) {
        this.activeDialogs.remove(player.getUniqueId());
    }

    /**
     * Drops the active dialog of a leaving player. Without this the map keeps one entry per
     * player who ever opened a dialog, and a reconnecting player inherits the dialog they
     * had open in a previous session.
     */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Shown shown = this.activeDialogs.remove(event.getPlayer().getUniqueId());
        this.clicks.clear(event.getPlayer().getUniqueId());
        if (shown != null) this.runCloseActions(event.getPlayer(), shown);
    }

    /**
     * An inventory opened over a dialog closes it on the client: the dialog runs its close actions, and its buttons
     * stop working.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        Shown shown = this.activeDialogs.remove(player.getUniqueId());
        if (shown == null) return;
        this.clicks.clear(player.getUniqueId());
        this.runCloseActions(player, shown);
    }

    /**
     * @param action What a button does.
     * @return The click of the button on the dialog the player sees now, as {@link #onCustomClick} runs it.
     */
    public @NotNull BiConsumer<Player, DialogResponseView> button(@NotNull BiConsumer<Player, DialogResponseView> action) {
        return (player, view) -> this.click(player, view, this.activeDialogs.get(player.getUniqueId()), action);
    }

    /**
     * What a button of a dialog does when clicked: the action, then, when the dialog closes after a click
     * ({@code after-action: CLOSE}) and the action opened no other dialog, the close actions of the dialog.
     * Every button made by {@link #clickAction} runs through it.
     *
     * @param shown  The dialog the player saw when they clicked, so a click run after another dialog opened never
     *               closes that one.
     * @param action What the button does.
     */
    private void click(@NotNull Player player, @Nullable DialogResponseView view, @Nullable Shown shown, @NotNull BiConsumer<Player, DialogResponseView> action) {
        boolean closes = shown != null && shown.closesOnClick;
        if (closes) shown.onScreen = false;
        try {
            action.accept(player, view);
        } finally {
            if (closes && this.activeDialogs.remove(player.getUniqueId(), shown)) {
                this.clicks.clear(player.getUniqueId());
                this.runCloseActions(player, shown);
            }
        }
    }

    private void runCloseActions(@NotNull Player player, @NotNull Shown shown) {
        Action.runAll(shown.dialog.getCloseActions(), this.menuPlugin.getInventoryManager().context(player, shown.dialog, new Placeholders(), MenuTrigger.CLOSE));
    }

    private static boolean closesOnClick(@NotNull DialogInventory dialog, @NotNull Player builtFor, @NotNull Placeholders placeholders) {
        ZBuildContext context = new ZBuildContext.Builder().player(builtFor).placeholders(placeholders).useCache(false).build();
        return Resolvable.resolveOrDefault(context, dialog.getAfterActionResolvable(), DialogBase.DialogAfterAction.CLOSE) == DialogBase.DialogAfterAction.CLOSE;
    }

    /**
     * A dialog shown to a player. Each opening is its own instance, so a later opening of the same dialog is
     * never taken for this one.
     */
    private static final class Shown {
        private final DialogInventory dialog;
        private final boolean closesOnClick;
        private volatile boolean onScreen = true;

        private Shown(DialogInventory dialog, boolean closesOnClick) {
            this.dialog = dialog;
            this.closesOnClick = closesOnClick;
        }
    }

    @EventHandler
    public void onCustomClick(PlayerCustomClickEvent event) {
        if (!event.getIdentifier().equals(DialogClicks.KEY)) return;
        if (!(event.getCommonConnection() instanceof PlayerGameConnection connection)) return;
        BinaryTagHolder tag = event.getTag();
        if (tag == null) return;
        Player player = connection.getPlayer();
        BiConsumer<Player, DialogResponseView> action = this.clicks.use(player.getUniqueId(), tag.string());
        if (action == null) return;
        DialogResponseView view = event.getDialogResponseView();
        Shown shown = this.activeDialogs.get(player.getUniqueId());
        this.menuPlugin.getScheduler().runAtEntity(player, task -> this.click(player, view, shown, action));
    }

    @Override
    public @NotNull DialogAction clickAction(@NotNull Player viewer, @NotNull BiConsumer<Player, DialogResponseView> action, int uses, @Nullable TemporalAmount lifetime) {
        TemporalAmount duration = lifetime == null ? ClickCallback.DEFAULT_LIFETIME : lifetime;
        return this.clicks.dialogAction(viewer.getUniqueId(), action, uses, Instant.EPOCH.plus(duration).toEpochMilli());
    }

    /**
     * @return The click table of the dialogs and canvases players see.
     */
    public @NotNull DialogClicks getClicks() {
        return this.clicks;
    }

    public boolean openDialogByName(@NotNull Player player, String dialogName) {
        Optional<DialogInventory> dialog = this.getDialog(dialogName);
        if (dialog.isPresent()) {
            this.openDialog(player, dialog.get());
            return true;
        }
        return false;
    }
    @Override
    public Collection<DialogInventory> getDialogs() {
        return Collections.unmodifiableCollection(this.dialogs.all());
    }

    @Override
    public Set<String> getDialogNames() {
        // The plugin a dialog is loaded for is the key of the map: getPlugin() is always zMenu
        Set<String> names = new HashSet<>();
        this.dialogs.byPlugin().forEach((pluginName, dialogList) -> dialogList.forEach(dialog -> names.add(pluginName + ":" + reference(dialog))));
        return Collections.unmodifiableSet(names);
    }

    @Override
    public @NotNull String name(@NotNull DialogInventory dialog) {
        for (Map.Entry<String, Collection<DialogInventory>> entry : this.dialogs.byPlugin().entrySet()) {
            for (DialogInventory candidate : entry.getValue()) {
                if (candidate == dialog) return entry.getKey() + ":" + reference(dialog);
            }
        }
        return dialog.getPlugin().getName() + ":" + reference(dialog);
    }

    /**
     * @param plugin zMenu
     * @param dialog a loaded dialog
     * @return its name, {@code <plugin>:<name>}, also without a dialog manager
     */
    public static @NotNull String name(@NotNull MenuPlugin plugin, @NotNull DialogInventory dialog) {
        DialogService dialogs = plugin.getDialogManager();
        return dialogs == null ? dialog.getPlugin().getName() + ":" + reference(dialog) : dialogs.name(dialog);
    }

    @Override
    public @NotNull DialogHandlers handlers(@NotNull Plugin plugin) {
        return this.handlers.of(plugin);
    }

    /**
     * @return the handlers of every plugin
     */
    public @NotNull DialogHandlerRegistry getHandlerRegistry() {
        return this.handlers;
    }

    /**
     * What every click, change and answer of a player in a dialog knows: the dialog, its name, its open data and its
     * canvas state.
     *
     * @param player the player
     * @param dialog the dialog
     * @return the origin
     */
    public @NotNull Interactions.Origin origin(@NotNull Player player, @NotNull DialogInventory dialog) {
        OpenData data = this.menuPlugin.getInventoryManager().findSession(player.getUniqueId()).map(MenuSession::data).orElse(OpenData.empty());
        CanvasManager canvasManager = this.menuPlugin.getCanvasManager();
        String reference = reference(dialog);
        return new Interactions.Origin(player, dialog, this.name(dialog), data,
                key -> canvasManager == null ? null : canvasManager.getStateService().get(player.getUniqueId(), reference, key));
    }

    /**
     * Announces an answer to the dialog the player sees: {@link DialogResponseEvent}, then the response handlers of the
     * button.
     *
     * @param player the player
     * @param button the name of the button
     * @param inputs the values of the inputs
     * @return true when the actions of the button may run
     */
    public boolean respond(@NotNull Player player, @NotNull String button, @NotNull Map<String, String> inputs) {
        Shown shown = this.activeDialogs.get(player.getUniqueId());
        if (shown == null) return true;
        Interactions.Response response = new Interactions.Response(this.origin(player, shown.dialog), button, inputs);
        DialogResponseEvent event = new DialogResponseEvent(response);
        event.call();
        if (event.isCancelled()) return false;
        this.handlers.response(response);
        return !response.isCancelled();
    }

    /**
     * A disabled plugin loses its handlers, its dialogs registered in code and every dialog it loaded.
     */
    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        Plugin plugin = event.getPlugin();
        this.handlers.remove(plugin);
        if (plugin.getName().equals(this.menuPlugin.getName())) return;
        this.codeDialogs.removeIf(codeDialog -> codeDialog.plugin().equals(plugin));
        this.dialogs.removeAll(plugin);
        Collection<DialogInventory> remaining = this.dialogs.all();
        this.fromCode.removeIf(dialog -> !remaining.contains(dialog));
    }

    /**
     * @return the name a dialog is referenced by, without its plugin, see {@link ZMenuKeys#inventoryReference(Menu, String)}
     */
    public static @NotNull String reference(@NotNull DialogInventory dialog) {
        return ZMenuKeys.inventoryReference(dialog, "dialogs");
    }

    /**
     * Tells whether a name without a plugin names this dialog: its reference or its declared name.
     */
    private static boolean names(DialogInventory dialog, String name) {
        return reference(dialog).equalsIgnoreCase(name) || dialog.getName().equalsIgnoreCase(name);
    }

    protected boolean checkRequirement(Requirement requirement, Player player) {
        if (requirement == null) return true;
        return requirement.execute(this.menuPlugin.getInventoryManager().context(player, null, new Placeholders(), MenuTrigger.DIALOG));
    }
}