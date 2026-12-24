package fr.maxlego08.menu.hooks.bedrock;

import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.loader.context.ZLoadContext;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.registry.FolderMenus;
import fr.maxlego08.menu.registry.TypeLoader;
import fr.maxlego08.menu.registry.ZRegistryManager;
import fr.maxlego08.menu.api.bedrock.BedrockType;
import fr.maxlego08.menu.api.registry.WritableRegistry;
import fr.maxlego08.menu.hooks.bedrock.loader.BedrockInventoryTypeLoader;
import fr.maxlego08.menu.hooks.bedrock.loader.inventory.CustomBedrockInventoryTypeLoader;
import fr.maxlego08.menu.hooks.bedrock.loader.inventory.ModalBedrockInventoryTypeLoader;
import fr.maxlego08.menu.hooks.bedrock.loader.inventory.SimpleBedrockInventoryTypeLoader;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.bedrock.BedrockService;
import fr.maxlego08.menu.api.config.Loader;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.ZInventoryManager;
import fr.maxlego08.menu.api.event.MenuOpenEvent;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.session.MenuHistory;
import fr.maxlego08.menu.api.exception.DialogException;
import fr.maxlego08.menu.api.exception.DialogFileNotFound;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.bedrock.inventory.BedrockInventory;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.click.PendingUse;
import fr.maxlego08.menu.click.PendingUses;
import fr.maxlego08.menu.api.menu.open.OpenData;
import fr.maxlego08.menu.api.menu.open.OpenResult;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.hooks.bedrock.loader.BedrockLoader;
import fr.maxlego08.menu.hooks.bedrock.loader.builder.BedrockBuilderManager;
import fr.maxlego08.menu.common.utils.PluginUtils;
import fr.maxlego08.menu.zcore.logger.Logger;
import fr.robie.minimessageflow.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.geysermc.cumulus.form.Form;
import org.geysermc.cumulus.form.util.FormBuilder;
import org.geysermc.cumulus.response.FormResponse;
import org.geysermc.floodgate.api.FloodgateApi;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ZBedrockManager extends BedrockBuilderManager implements BedrockService, Listener {
    private final MenuPlugin menuPlugin;
    private final MenuService inventoryManager;
    private final FolderMenus<BedrockInventory<?,?,?>> bedrockInventory;
    /**
     * The last form sent to each player, until it is closed, rejected as invalid or the player quits; form results
     * arrive on Geyser threads.
     */
    private final Map<UUID, BedrockInventory<?,?,?>> activeBedrockInventory = new ConcurrentHashMap<>();
    private final MetaUpdater metaUpdater;

    public ZBedrockManager(final MenuPlugin menuPlugin) {
        super(menuPlugin);
        this.menuPlugin = menuPlugin;
        this.inventoryManager = menuPlugin.getInventoryManager();
        this.metaUpdater = menuPlugin.getMetaUpdater();
        this.bedrockInventory = new FolderMenus<>(menuPlugin, (ZRegistryManager) menuPlugin.getInventoryManager().getRegistries(),
                Registries.BEDROCK_INVENTORY, "bedrock", file -> this.parse(menuPlugin, file, (Class) BedrockInventory.class),
                (inventory, key) -> {
                    if (inventory instanceof AbstractBedrockInventory<?, ?, ?> abstractInventory) abstractInventory.setKey(key);
                }, inventory -> {
                });
        ZRegistryManager registries = (ZRegistryManager) menuPlugin.getInventoryManager().getRegistries();
        if (!registries.types().contains(BedrockRegistries.BEDROCK_TYPE)) registries.create(BedrockRegistries.BEDROCK_TYPE);
        WritableRegistry<TypeLoader<BedrockInventoryTypeLoader<?>>> types = registries.writable(BedrockRegistries.BEDROCK_TYPE);
        types.register(menuPlugin, new TypeLoader<>(TypeLoader.key(BedrockType.MODAL), new ModalBedrockInventoryTypeLoader()));
        types.register(menuPlugin, new TypeLoader<>(TypeLoader.key(BedrockType.SIMPLE), new SimpleBedrockInventoryTypeLoader()));
        types.register(menuPlugin, new TypeLoader<>(TypeLoader.key(BedrockType.CUSTOM), new CustomBedrockInventoryTypeLoader()));
    }

    @Override
    public BedrockInventory<?,?,?> loadBedrockInventory(Plugin plugin, String fileName) throws DialogException {
        try {
            return this.loadInventory(plugin, fileName);
        } catch (InventoryException e) {
            throw new DialogException("Failed to load dialog: " + e.getMessage());
        }
    }

    @Override
    public Optional<BedrockInventory<?,?,?>> getBedrockInventory(String dialogName) {
        Optional<BedrockInventory<?,?,?>> dialogs;
        if (dialogName.contains(":")){
            String[] values = dialogName.split(":",2);
            dialogs = this.getBedrockInventory(values[0], values[1]);
        } else {
            dialogs = this.getBedrockInventoryOptional(dialogName);
        }
        return dialogs;
    }
    public Optional<BedrockInventory<?,?,?>> getBedrockInventoryOptional(String name) {
        // With enable-inventory-paths, a name without a plugin only names a bedrock inventory of zMenu, as for the inventories
        if (Configuration.enableInventoryPaths) return this.getBedrockInventory(this.menuPlugin, name);
        for (BedrockInventory<?,?,?> dialog : this.bedrockInventory.all()) {
            if (names(dialog, name)) {
                return Optional.of(dialog);
            }
        }
        return Optional.empty();
    }
    @Override
    public Optional<BedrockInventory<?,?,?>> getBedrockInventory(String pluginName, String fileName) {
        Optional<Plugin> plugin = PluginUtils.getPluginIgnoreCase(pluginName);
        return plugin.isEmpty() || fileName == null ? Optional.empty() : this.getBedrockInventory(plugin.get(), fileName);
    }

    @Override
    public Optional<BedrockInventory<?,?,?>> getBedrockInventory(Plugin plugin, String fileName) {
        return this.bedrockInventory.of(plugin).stream()
                .filter(dialog -> names(dialog, fileName))
                .findFirst();
    }

    @Override
    public void deleteBedrockInventory(String name) {
        // Read as getBedrockInventory(String) reads it: with enable-inventory-paths, only one of zMenu
        if (Configuration.enableInventoryPaths) {
            this.bedrockInventory.removeIf(this.menuPlugin, dialog -> names(dialog, name));
        } else {
            this.bedrockInventory.removeEverywhereIf(dialog -> names(dialog, name));
        }
    }

    @Override
    public void deleteBedrockInventory(Plugin plugin) {
        this.bedrockInventory.removeAll(plugin);
    }

    @Override
    public void loadBedrockInventory() {
        this.bedrockInventory.reload();
    }

    @Override
    public BedrockInventory<?,?,?> loadInventory(Plugin plugin, String fileName) throws DialogException, InventoryException {
        return this.loadInventory(plugin, fileName, (Class) BedrockInventory.class);
    }

    @Override
    public BedrockInventory<?,?,?> loadInventory(Plugin plugin, File file) throws DialogException, InventoryException {
        return this.loadInventory(plugin, file, (Class) BedrockInventory.class);
    }

    @Override
    @SuppressWarnings("unchecked")
    public BedrockInventory<?,?,?> loadInventory(Plugin plugin, String fileName, Class<? extends BedrockInventory<?, ?, ?>> dialogClass) throws DialogException, InventoryException {
        File file = new File(plugin.getDataFolder(), fileName);
        if (!file.exists()) {
            throw new DialogFileNotFound("Dialog file not found: " + fileName + " in " + plugin.getDataFolder().getAbsolutePath() + "/" + fileName);
        }
        return this.loadInventory(plugin, file, dialogClass);
    }

    @Override
    @SuppressWarnings("unchecked")
    public BedrockInventory<?,?,?> loadInventory(Plugin plugin, File file, Class<? extends BedrockInventory<?, ?, ?>> dialogClass) throws DialogException, InventoryException {
        BedrockInventory<?,?,?> dialog = this.parse(plugin, file, dialogClass);
        if (!this.bedrockInventory.add(plugin, dialog, file)) return null;

        if (Configuration.enableInformationMessage) {
            Logger.info(file.getPath() + " loaded successfully!");
        }

        return dialog;
    }

    /**
     * Reads a Bedrock form file, without registering it anywhere.
     */
    private BedrockInventory<?,?,?> parse(Plugin plugin, File file, Class<? extends BedrockInventory<?, ?, ?>> dialogClass) throws InventoryException {
        YamlConfiguration configuration = YamlConfiguration.loadConfiguration(file);
        Loader<AbstractBedrockInventory<?,?,?>> loader = new BedrockLoader(this.menuPlugin, this);
        AbstractBedrockInventory<?, ?, ?> form = loader.load(ZLoadContext.of(this.menuPlugin, plugin, file, configuration));
        if (!plugin.getName().equals(this.menuPlugin.getName())) form.setKey(ZMenuKeys.fileKey(plugin.getName(), form.getFileName()));
        return form;
    }

    @Override
    public void reloadBedrockInventory() {
        this.activeBedrockInventory.clear();

        this.loadBedrockInventory();
        ((ZInventoryManager) this.inventoryManager).updateOpenItems();
        ((ZInventoryManager) this.inventoryManager).getOpenItems().reportCustomItems();

        Logger.info("Bedrock Inventory reloaded successfully!");
    }

    @Override
    public @NotNull OpenResult open(@NotNull MenuOpenRequest request) {
        Player player = request.player();
        if (!(request.menu() instanceof BedrockInventory<?, ?, ?> requestedInventory)) {
            Logger.info(request.menu().key().asString() + " is not a Bedrock inventory, open it with its own service", Logger.LogType.ERROR);
            return OpenResult.FAILED;
        }
        PendingUses pendingUses = ((ZInventoryManager) this.inventoryManager).getPendingUses();
        PendingUse pendingUse = pendingUses.accept(player);
        if (!this.isBedrockPlayer(player)){
            MessageUtils.message(player, Message.BEDROCK_OPEN_ERROR_NOT_BEDROCK_PLAYER);
            return OpenResult.FAILED;
        }

        MenuOpenEvent openEvent = new MenuOpenEvent(request);
        pendingUses.offerDuring(pendingUse, openEvent::call);
        if (openEvent.isCancelled()) return pendingUse != null && pendingUse.isTaken() ? OpenResult.OPENED : OpenResult.CANCELLED;

        BedrockInventory<?, ?, ?> bedrockInventory = openEvent.getMenu() instanceof BedrockInventory<?, ?, ?> changed ? changed : requestedInventory;
        MenuHistory history = openEvent.getHistory();

        Player targetPlayer = Bukkit.getPlayer(bedrockInventory.getTargetPlayerNameTemplate() == null ? player.getName()
                : bedrockInventory.getTargetPlayerNameTemplate().render(Placeholder.empty(), player));
        if (targetPlayer == null) {
            targetPlayer = player;
        }

        try {
            boolean canOpen = this.checkRequirement(bedrockInventory.getOpenRequirement(), player);
            if (!canOpen){
                return OpenResult.DENIED;
            }
            if (pendingUse != null && !pendingUse.take()) return OpenResult.DENIED;

            ((ZInventoryManager) this.inventoryManager).session(player).opened(bedrockInventory, null, 1, 1, history, openEvent.getRequest().data());
            OpenData data = openEvent.getRequest().data();
            MenuView fakeInventory = ((ZInventoryManager) this.inventoryManager).detachedView(openEvent.getRequest());
            FormBuilder formBuilder = bedrockInventory.buildForm(targetPlayer, this.metaUpdater, fakeInventory);
            Form form = this.withDefaultResultHandler(formBuilder, player, bedrockInventory, data);

            if (!FloodgateApi.getInstance().sendForm(player.getUniqueId(), form)) throw new IllegalStateException("Floodgate did not send the form");
            if (pendingUse != null) pendingUse.shown();

            Action.runAll(bedrockInventory.getOpenActions(), this.inventoryManager.context(player, bedrockInventory, AbstractBedrockInventory.createPlaceholders(data), MenuTrigger.OPEN));

            this.activeBedrockInventory.put(player.getUniqueId(), bedrockInventory);
            if (pendingUse != null) pendingUse.runLastUse();
            return OpenResult.OPENED;
        } catch (Exception e) {
            if (pendingUse != null) pendingUse.giveBack();
            if (Configuration.enableInformationMessage){
                Logger.info("Failed to open bedrock inventory for player: " + player.getName()+" error :"+ e.getMessage(), Logger.LogType.ERROR);
                if (Configuration.enableDebug){
                    Logger.info("Error details: "+e, Logger.LogType.ERROR);
                }
            }
            return OpenResult.FAILED;
        }
    }

    protected  <B extends FormBuilder<B, F, R>, F extends Form, R extends FormResponse> Form withDefaultResultHandler(B builder, Player player, BedrockInventory inventory, OpenData data) {
        builder.closedResultHandler((form) -> {
            this.activeBedrockInventory.remove(player.getUniqueId(), inventory);

            Action.runAll(inventory.getCloseActions(), this.inventoryManager.context(player, inventory, AbstractBedrockInventory.createPlaceholders(data), MenuTrigger.CLOSE));
        });
        builder.invalidResultHandler(() -> this.activeBedrockInventory.remove(player.getUniqueId(), inventory));
        return builder.build();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.activeBedrockInventory.remove(event.getPlayer().getUniqueId());
    }

    /**
     * Gets the active bedrock Inventory for a player
     */
    public Optional<BedrockInventory<?,?,?>> getActiveBedrockInventory(Player player) {
        return Optional.ofNullable(this.activeBedrockInventory.get(player.getUniqueId()));
    }

    /**
     * Removes the active bedrock Inventory for a player
     */
    public void removeActiveBedrockInventory(Player player) {
        this.activeBedrockInventory.remove(player.getUniqueId());
    }

    public boolean openBedrockInventoryByName(Player player, String dialogName) {
        Optional<BedrockInventory<?,?,?>> dialog = this.getBedrockInventory(dialogName);
        if (dialog.isPresent()) {
            this.openBedrockInventory(player, dialog.get());
            return true;
        }
        return false;
    }

    protected boolean checkRequirement(Requirement requirement, Player player) {
        if (requirement == null) return true;
        return requirement.execute(this.menuPlugin.getInventoryManager().context(player, null, new Placeholders(), MenuTrigger.BEDROCK));
    }
    
    @Override
    public Set<String> getBedrockInventoryNames() {
        // The plugin an inventory is loaded for is the key of the map: getPlugin() is always zMenu
        Set<String> names = new HashSet<>();
        this.bedrockInventory.byPlugin().forEach((pluginName, inventories) -> inventories.forEach(inventory -> names.add((pluginName + ":" + reference(inventory)).toLowerCase(Locale.ROOT))));
        return Collections.unmodifiableSet(names);
    }

    /**
     * @return the name a bedrock inventory is referenced by, without its plugin, see {@link ZMenuKeys#inventoryReference(Menu, String)}
     */
    private static String reference(BedrockInventory<?, ?, ?> inventory) {
        return ZMenuKeys.inventoryReference(inventory, "bedrock");
    }

    /**
     * Tells whether a name without a plugin names this bedrock inventory: its reference or its declared name.
     */
    private static boolean names(BedrockInventory<?, ?, ?> inventory, String name) {
        return reference(inventory).equalsIgnoreCase(name) || inventory.getName().equalsIgnoreCase(name);
    }

    @Override
    public Collection<BedrockInventory<?,?,?>> getBedrockInventory() {
        return Collections.unmodifiableCollection(this.bedrockInventory.all());
    }

    @Override
    public boolean isBedrockPlayer(Player player) {
        return FloodgateApi.getInstance().isFloodgatePlayer(player.getUniqueId());
    }

    @Override
    public boolean isBedrockPlayer(String playerName) {
        Player player = this.menuPlugin.getServer().getPlayerExact(playerName);
        return player != null && this.isBedrockPlayer(player);
    }
}