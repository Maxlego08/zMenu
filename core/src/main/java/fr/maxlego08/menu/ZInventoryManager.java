package fr.maxlego08.menu;

import fr.maxlego08.menu.api.configuration.ZMenuSettings;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.placeholder.PlaceholderService;
import fr.maxlego08.menu.pattern.ZPatternManager;
import fr.maxlego08.menu.placeholder.ZPlaceholderService;

import fr.maxlego08.menu.loader.context.ZLoadContext;
import fr.maxlego08.menu.animation.ZAnimationManager;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.action.ActionLoader;
import fr.maxlego08.menu.api.animation.slot.AnimationManager;
import fr.maxlego08.menu.api.annotation.*;
import fr.maxlego08.menu.api.bedrock.BedrockService;
import fr.maxlego08.menu.api.button.ButtonLoader;
import fr.maxlego08.menu.api.button.ButtonService;
import fr.maxlego08.menu.requirement.checker.InventoryLoadRequirement;
import fr.maxlego08.menu.requirement.checker.InventoryRequirementType;
import fr.maxlego08.menu.settings.MenuSettingsSupport;
import fr.maxlego08.menu.api.command.argument.CommandArgumentType;
import fr.maxlego08.menu.api.config.Loader;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.dialog.DialogService;
import fr.maxlego08.menu.api.menu.open.OpenCause;
import fr.maxlego08.menu.api.menu.open.MenuOpenRequest;
import fr.maxlego08.menu.api.menu.open.OpenResult;
import fr.maxlego08.menu.api.menu.session.MenuHistory;
import fr.maxlego08.menu.api.menu.session.MenuSession;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.session.ZMenuSession;
import org.bukkit.inventory.Inventory;
import fr.maxlego08.menu.api.event.ButtonLoaderRegisterEvent;
import fr.maxlego08.menu.api.event.InventoryLoadEvent;
import fr.maxlego08.menu.api.event.MenuOpenEvent;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.exception.InventoryFileNotFound;
import fr.maxlego08.menu.api.item.MenuItemStackConversion;
import fr.maxlego08.menu.api.loader.NoneLoader;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuListener;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.menu.pagination.PaginationManager;
import fr.maxlego08.menu.api.registry.KeyedRegistry;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.registry.WritableRegistry;
import fr.maxlego08.menu.registry.AddonRegistrations;
import fr.maxlego08.menu.text.TextTagSync;
import fr.maxlego08.menu.api.registry.RegistryListener;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.registry.reload.ReloadContext;
import fr.maxlego08.menu.api.registry.reload.ReloadReport;
import fr.maxlego08.menu.api.registry.reload.ReloadableRegistry;
import fr.maxlego08.menu.click.LiveItemText;
import fr.maxlego08.menu.click.OpenItemIndex;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.cache.OfflinePlayerCache;
import fr.maxlego08.menu.registry.AutoRegistrar;
import fr.maxlego08.menu.button.buttons.ZNoneButton;
import fr.maxlego08.menu.command.argument.BedrockPlayerArgumentType;
import fr.maxlego08.menu.command.argument.CommandArgumentTypes;
import fr.maxlego08.menu.common.utils.ZUtils;
import fr.maxlego08.menu.common.utils.cache.YamlFileCache;
import fr.maxlego08.menu.common.utils.cache.YamlFileCacheEntry;
import fr.maxlego08.menu.common.utils.nms.ItemStackUtils;
import fr.maxlego08.menu.common.utils.yaml.YamlParser;
import fr.maxlego08.menu.view.ContainerMenuView;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import fr.maxlego08.menu.api.menu.type.MenuType;
import fr.maxlego08.menu.click.PendingUse;
import fr.maxlego08.menu.click.PendingUses;
import fr.maxlego08.menu.inventory.zinv.AnvilMenuType;
import fr.maxlego08.menu.inventory.zinv.ZContainerMenuBuilder;
import fr.maxlego08.menu.inventory.zinv.ZMenuType;
import fr.maxlego08.menu.registry.CoreRegistries;
import fr.maxlego08.menu.view.ShownMenus;
import fr.maxlego08.menu.view.ViewFactory;
import fr.maxlego08.menu.loader.InventoryLoader;
import fr.maxlego08.menu.loader.actions.BedrockLoader;
import fr.maxlego08.menu.loader.actions.DialogLoader;
import fr.maxlego08.menu.loader.actions.PlayerCommandAsOPLoader;
import fr.maxlego08.menu.loader.deluxemenu.InventoryDeluxeMenuLoader;
import fr.maxlego08.menu.pagination.ZPaginationManager;
import fr.maxlego08.menu.registry.ZRegistryManager;
import fr.maxlego08.menu.requirement.checker.InventoryRequirementChecker;
import fr.maxlego08.menu.zcore.logger.Logger;
import fr.maxlego08.menu.zcore.logger.Logger.LogType;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ZInventoryManager extends ZUtils implements MenuService {
    private final ZPaginationManager paginationManager = new ZPaginationManager();
    private final AnimationManager animationManager;
    private final ZRegistryManager registries = new ZRegistryManager();
    private final ZPlaceholderService placeholderService;
    private final AddonRegistrations addonRegistrations;
    private boolean slotAnimationsLoaded;
    private final Map<String, List<Menu>> inventories = new ConcurrentHashMap<>();
    private final List<MenuListener> inventoryListeners = new CopyOnWriteArrayList<>();
    private final ZMenuPlugin plugin;
    private final Map<UUID, ZMenuSession> sessions = new ConcurrentHashMap<>();

    private final Map<Key, Menu> otherInventories = new ConcurrentHashMap<>();
    /**
     * Grows with every menu another plugin loads or removes, see {@link #menusRevision()}.
     */
    private final AtomicLong otherInventoriesRevision = new AtomicLong();
    private final PendingUses pendingUses = new PendingUses(() -> this.getPlugin().getClearedInventoryService());
    private final OpenItemIndex openItems = new OpenItemIndex(this, this::open, this.pendingUses, this::getInventories, () -> this.getPlugin().getItemManager(), this::menusRevision);
    private final LiveItemText liveItemText = new LiveItemText(this.openItems);

    /**
     * The value of {@code enable-inventory-paths} the inventories of zMenu were loaded with. It only
     * changes when they are all loaded again, so the keys and the references always follow the same rule.
     */
    private volatile boolean inventoryPaths;

    private final List<InventoryLoadRequirement> inventoryLoadRequirements = new ArrayList<>();
    private volatile boolean serverLoaded;

    public ZInventoryManager(@NotNull ZMenuPlugin plugin) {
        super();
        this.plugin = plugin;
        this.placeholderService = new ZPlaceholderService(() -> this.registries.registry(Registries.PLACEHOLDER).values(), plugin.getLogger());
        PlaceholderService.install(this.placeholderService);
        this.animationManager = new ZAnimationManager(plugin, this.registries);
        this.addonRegistrations = new AddonRegistrations(plugin, this.registries);
        this.registries.provider(Registries.INVENTORY, ZMenuKeys.NAMESPACE, this::provideInventories);
        WritableRegistry<MenuType> menuTypes = this.registries.writable(Registries.MENU_TYPE);
        menuTypes.register(plugin, ZMenuType.plain(InventoryType.CHEST));
        menuTypes.register(plugin, new AnvilMenuType());
        this.registries.writable(Registries.CLEAR_INVENTORY_MODE).register(plugin, ClearInventoryMode.DEFAULT);
        this.registries.writable(CoreRegistries.VIEW_FACTORY).register(plugin, new ViewFactory(ZMenuType.defaultKey(InventoryType.CHEST), ContainerMenuView::new));
        this.registries.listen(Registries.TEXT_TAG, new TextTagSync());
        this.registries.listen(Registries.PLACEHOLDER, this.placeholderService);
        this.registries.listen(Registries.PERMISSIBLE, this.waitingInventoriesLoader(InventoryRequirementType.PERMISSIBLE));
        this.registries.listen(Registries.ACTION, this.waitingInventoriesLoader(InventoryRequirementType.ACTION));
        this.registries.listen(Registries.BUTTON, this.waitingInventoriesLoader(InventoryRequirementType.BUTTON));
        this.registries.listen(Registries.SETTINGS, new RegistryListener<>() {
            @Override
            public void onRegister(@NotNull Key key, @NotNull Settings value, @NotNull String owner) {
                ZInventoryManager.this.loadElement(InventoryRequirementType.SETTINGS, MenuSettingsSupport.prefix(value));
            }

            @Override
            public void onUnregister(@NotNull Key key, @NotNull Settings value) {
                ZInventoryManager.this.settingsRemoved(value);
            }
        });
    }

    /**
     * A plugin removed its settings, when it is disabled: the patterns and menus changing them wait for the plugin
     * again, so that its settings, registered anew, apply to them.
     */
    private void settingsRemoved(Settings removed) {
        if (removed.schema() == ZMenuSettings.SCHEMA || !this.plugin.isEnabled()) return;
        Set<String> patterns = this.plugin.getPatternManager() instanceof ZPatternManager manager ? manager.unloadPatternsUsing(removed) : Set.of();
        for (Menu menu : this.getInventories()) {
            if (menu.getFile() == null) continue;
            boolean usesPattern = menu instanceof ContainerMenu container && container.getPatterns().stream().anyMatch(pattern -> patterns.contains(pattern.name()));
            if (!usesPattern && !MenuSettingsSupport.uses(menu.getSettings(), removed)) continue;
            this.deleteInventory(menu);
            try {
                this.loadInventory(menu.getPlugin(), menu.getFile());
            } catch (InventoryException | RuntimeException exception) {
                Logger.error(exception);
            }
        }
    }

    private void registerAction(ActionLoader loader) {
        this.registries.writable(Registries.ACTION).register(this.plugin, loader, loader.aliases());
    }

    private void registerButton(ButtonLoader loader) {
        this.registries.writable(Registries.BUTTON).register(loader.getPlugin(), loader, loader.aliases());
    }

    /**
     * @return a listener loading the menus that were waiting for an element, once a key or an alias
     * is registered; replacing an entry does not load anything
     */
    private <T extends Keyed> RegistryListener<T> waitingInventoriesLoader(InventoryRequirementType type) {
        return new RegistryListener<>() {
            @Override
            public void onRegister(@NotNull Key key, @NotNull T value, @NotNull String owner) {
                ZInventoryManager.this.loadWaitingInventories(type, key);
            }
        };
    }

    /**
     * Loads the menus that were waiting for an element, now registered under {@code key}.
     */
    private void loadWaitingInventories(InventoryRequirementType type, Key key) {
        this.loadElement(type, ZMenuKeys.NAMESPACE.equals(key.namespace()) ? key.value() : key.asString());
    }

    public void load() {
        this.loadSlotAnimations();
        this.loadButtons();
        this.addonRegistrations.runPending();
        this.plugin.getPatternManager().loadActionsPatterns();
        this.plugin.getPatternManager().loadPatterns();
        this.animationManager.loadAnimations();
        this.loadInventories();
        DialogService dialogManager = this.plugin.getDialogManager();
        if (dialogManager != null) {
            dialogManager.loadDialogs();
        }
        BedrockService bedrockManager = this.plugin.getBedrockManager();
        if (bedrockManager != null) {
            bedrockManager.loadBedrockInventory();
        }
        this.startOfflineTask(this.plugin.getConfig().getInt("cache-offline-player", 300));
    }

    /**
     * Registers the slot animations of zMenu, once: their registry stops accepting entries when the
     * server has finished loading.
     */
    private void loadSlotAnimations() {
        if (this.slotAnimationsLoaded) return;
        this.slotAnimationsLoaded = true;

        int count = new AutoRegistrar(this.plugin, this.registries).registerZMenu(AutoRegistrar.SLOT_ANIMATION, exception -> Logger.info(exception.getMessage(), LogType.ERROR));
        if (Configuration.enableInformationMessage) {
            Logger.info("Registered " + count + " auto slot animation loader(s).");
        }
    }

    private void startOfflineTask(int seconds) {

        if (seconds <= 0) return;

        this.plugin.getScheduler().runTimerAsync(OfflinePlayerCache::clearCache, seconds, seconds, TimeUnit.SECONDS);
    }

    @Override
    @NotNull
    public MenuPlugin getPlugin() {
        return this.plugin;
    }

    /**
     * @return the callbacks of {@link fr.maxlego08.menu.api.MenuPlugin#registerAddon}
     */
    public AddonRegistrations getAddonRegistrations() {
        return this.addonRegistrations;
    }

    @Override
    public ZRegistryManager getRegistries() {
        return this.registries;
    }

    @Override
    public AnimationManager getAnimationManager() {
        return this.animationManager;
    }

    @Override
    public PaginationManager getPaginationManager() {
        return this.paginationManager;
    }

    @Override
    public @NotNull PlaceholderService getPlaceholderService() {
        return this.placeholderService;
    }

    @Override
    public @NotNull ContainerMenu.Builder newContainerMenu(@NotNull MenuType type, @NotNull Plugin owner, @NotNull String fileName) {
        return new ZContainerMenuBuilder(type, owner, fileName);
    }

    @Override
    public Menu loadInventory(Plugin plugin, String fileName) throws InventoryException {

        File file = new File(plugin.getDataFolder(), fileName);
        if (!file.exists()) {
            throw new InventoryFileNotFound("Cannot find " + plugin.getDataFolder().getAbsolutePath() + "/" + fileName);
        }

        return this.loadInventory(plugin, file);
    }

    /**
     * Loads an inventory. One of zMenu's own replaces the entry of the same file name in the
     * inventory registry; one of another plugin goes in the maps kept for other plugins.
     */
    @Override
    public Menu loadInventory(Plugin plugin, File file) throws InventoryException {

        Menu inventory = this.parseInventory(plugin, file, plugin == this.plugin && this.inventoryPaths);
        if (inventory == null) return null;

        if (plugin == this.plugin) {
            ReloadReport report = this.registries.update(Registries.INVENTORY, ZMenuKeys.NAMESPACE, editor -> {
                editor.remove(inventory.key());
                editor.register(inventory);
                editor.onPublish(() -> this.inventoryLoaded(plugin, file, inventory));
            });
            this.logReport(report);
            return report.applied() ? inventory : null;
        }

        List<Menu> inventories = this.inventories.computeIfAbsent(plugin.getName(), name -> new CopyOnWriteArrayList<>());
        inventories.removeIf(other -> other.key().equals(inventory.key()));
        inventories.add(inventory);
        this.otherInventories.put(inventory.key(), inventory);
        this.otherInventoriesRevision.incrementAndGet();
        this.inventoryLoaded(plugin, file, inventory);

        return inventory;
    }

    /**
     * Provides the inventories of zMenu's own folder to the inventory registry. A file that cannot
     * be read keeps its previous version, and the load events fire only once the new snapshot is live.
     */
    private void provideInventories(ReloadContext<Menu> context) {
        KeyedRegistry<Menu> next = context.registries().registry(Registries.INVENTORY);
        boolean paths = Configuration.enableInventoryPaths;
        context.onPublish(() -> this.inventoryPaths = paths);

        for (File file : this.inventoryFiles()) {
            try {
                Menu inventory = this.parseInventory(this.plugin, file, paths);
                if (inventory == null) continue;

                if (next.contains(inventory.key())) {
                    context.warn(inventory.key(), file.getPath() + " has the same name as another inventory, it is not loaded");
                    continue;
                }
                context.register(inventory);
                context.onPublish(() -> this.inventoryLoaded(this.plugin, file, inventory));
            } catch (Exception exception) {
                Logger.error(exception);
                // A version loaded with the other value of enable-inventory-paths has a key this file cannot keep
                Optional<Menu> previous = context.previous().stream().filter(inventory -> paths == this.inventoryPaths && file.equals(inventory.getFile())).findFirst();
                if (previous.isPresent() && !next.contains(previous.get().key())) {
                    context.register(previous.get());
                    context.warn(previous.get().key(), file.getPath() + " cannot be loaded, its previous version is kept: " + exception.getMessage());
                } else {
                    context.warn(file.getPath() + " cannot be loaded: " + exception.getMessage());
                }
            }
        }
    }

    /**
     * Names an inventory of zMenu by its path inside the inventories folder, such as
     * {@code admin/shop}, when its file is in a sub folder. A file of the folder itself or of
     * {@code specify-path-menus} keeps the key of its file name.
     */
    private @Nullable Key inventoryPathKey(File file) {
        String path = ZMenuKeys.inventoryPath(new File(this.plugin.getDataFolder(), "inventories"), file);
        return path == null ? null : ZMenuKeys.inventoryPathKey(path);
    }

    /**
     * @return the files of the inventories folder, then the ones of {@code specify-path-menus}
     */
    private List<File> inventoryFiles() {
        List<File> files = new ArrayList<>();

        File folder = new File(this.plugin.getDataFolder(), "inventories");
        if (!folder.exists()) {
            folder.mkdir();
        }

        try (Stream<Path> stream = Files.walk(Paths.get(folder.getPath()))) {
            stream.skip(1).map(Path::toFile).filter(file -> file.isFile() && file.getName().endsWith(".yml")).forEach(files::add);
        } catch (IOException exception) {
            Logger.error(exception);
        }

        for (String path : Configuration.specifyPathMenus) {
            File file = new File(path);
            if (file.isFile() && file.getName().endsWith(".yml")) {
                files.add(file);
            }
        }
        return files;
    }

    private void inventoryLoaded(Plugin plugin, File file, Menu inventory) {
        if (Configuration.enableInformationMessage) {
            Logger.info(file.getPath() + " loaded successfully !", LogType.INFO);
        }
        this.warnAboutSharedName(inventory);

        InventoryLoadEvent inventoryLoadEvent = new InventoryLoadEvent(plugin, file, inventory);
        inventoryLoadEvent.call();
    }

    private void logReport(ReloadReport report) {
        for (ReloadReport.Issue issue : report.issues()) {
            String line = (issue.subject() == null ? "" : issue.subject().asString() + ": ") + issue.message();
            Logger.info(line, issue.severity() == ReloadReport.Severity.ERROR ? LogType.ERROR : LogType.WARNING);
        }
        if (!report.applied()) {
            Logger.info("The reload of " + report.type() + " was rejected, the previous version stays loaded.", LogType.ERROR);
        }
    }

    /**
     * Reads an inventory file, without registering it anywhere.
     *
     * @param pathKey true to key a menu of a sub folder by its path ({@code enable-inventory-paths})
     * @return the inventory, or null if it is disabled or waits for a requirement
     */
    @Nullable
    private Menu parseInventory(Plugin plugin, File file, boolean pathKey) throws InventoryException {

        Optional<YamlFileCacheEntry> yamlFileEntry;
        try {
            yamlFileEntry = YamlFileCache.getYamlFileEntryStrict(file.toPath());
        } catch (IOException | InvalidConfigurationException exception) {
            throw new InventoryException("Cannot read " + file.getPath() + ": " + exception.getMessage(), exception);
        }

        if (yamlFileEntry.isEmpty()) throw new InventoryFileNotFound("Cannot find " + file.getAbsolutePath() + ". File does not exist.");

        YamlConfiguration configuration = yamlFileEntry.get().getYamlConfiguration();

        Map<String, Object> placeholders = new HashMap<>(this.plugin.getGlobalPlaceholders());

        this.loadLocalPlaceholders(configuration, placeholders);

        configuration = YamlParser.parseConfiguration(configuration, placeholders);

        boolean enableInventoryLoad = configuration.getBoolean("enable", true);
        if (!enableInventoryLoad) {
            if (Configuration.enableInformationMessage) {
                Logger.info("The inventory " + file.getPath() + " is disabled, so it will not be loaded.", LogType.WARNING);
            }
            return null;
        }

        InventoryRequirementChecker checker = new InventoryRequirementChecker(this.plugin);
        Optional<InventoryLoadRequirement> optional = checker.canLoadInventory(configuration, plugin, file);
        if (optional.isPresent()) {

            if (Configuration.enableInformationMessage) {
                Logger.info("Cannot load inventory " + file.getPath() + ", inventory is waiting.", LogType.WARNING);

                InventoryLoadRequirement inventoryLoadRequirement = optional.get();
                Logger.info("Inventory load requirement: " + inventoryLoadRequirement.getDisplayError(), LogType.WARNING);
            }

            // Only one pending load per file, the file may be loaded several times (hot reload)
            this.removeInventoryLoadRequirement(file);
            this.inventoryLoadRequirements.add(optional.get());

            return null;
        }

        boolean isDeluxeMenu = configuration.contains("menu_title");

        Key key = pathKey ? this.inventoryPathKey(file) : null;
        Loader<Menu> loader = isDeluxeMenu ? new InventoryDeluxeMenuLoader(this.plugin, key) : new InventoryLoader(this.plugin, key);
        return loader.load(ZLoadContext.of(this.plugin, plugin, file, configuration));
    }

    /**
     * @return the menus that open with an item
     */
    public @NotNull OpenItemIndex getOpenItems() {
        return this.openItems;
    }

    /**
     * @return the menus being opened with an item
     */
    public @NotNull PendingUses getPendingUses() {
        return this.pendingUses;
    }

    /**
     * Gives the online players the current look of the items that open a menu, after the files changed.
     */
    public void updateOpenItems() {
        for (Player player : this.plugin.getServer().getOnlinePlayers()) {
            this.plugin.getScheduler().runAtEntity(player, task -> {
                this.openItems.update(player);
                this.liveItemText.refresh(player);
            });
        }
    }

    /**
     * @return the text with placeholders of the items that open a menu, as each player is shown it
     */
    public @NotNull LiveItemText getLiveItemText() {
        return this.liveItemText;
    }

    /**
     * @return a number that grows with every menu loaded or removed, of zMenu or of another plugin
     */
    private long menusRevision() {
        long own = this.inventoryRegistry() instanceof ReloadableRegistry<Menu> registry ? registry.generation() : 0;
        return own + this.otherInventoriesRevision.get();
    }

    private KeyedRegistry<Menu> inventoryRegistry() {
        return this.registries.registry(Registries.INVENTORY);
    }

    /**
     * Warns when several plugins provide an inventory with the same file name: the name on its own
     * then always opens the same one, and the plugin:name form is needed to pick another. Not with
     * {@code enable-inventory-paths}, where the name on its own only opens an inventory of zMenu.
     */
    private void warnAboutSharedName(Menu inventory) {
        if (this.inventoryPaths) return;

        String shortName = inventory.key().value();
        List<Menu> matches = new ArrayList<>(this.getInventories().stream()
                .filter(other -> other.key().value().equals(shortName))
                .collect(Collectors.toMap(Menu::key, other -> other, (first, second) -> second))
                .values());
        if (matches.size() < 2) return;

        StringBuilder owners = new StringBuilder();
        for (Menu match : matches) {
            if (!owners.isEmpty()) owners.append(", ");
            owners.append(match.getPlugin().getName()).append(':').append(match.getFileName());
        }
        String winner = this.findInventory(shortName).map(found -> found.getPlugin().getName()).orElse("?");
        Logger.info("The inventory name \"" + inventory.getFileName() + "\" is provided by several plugins ("
                + owners + "). Using that name on its own will always open the one from " + winner
                + ", use the plugin:name form to pick another.", LogType.WARNING);
    }

    @Override
    public Optional<Menu> getInventory(@NotNull Key key) {
        Optional<Menu> own = this.inventoryRegistry().get(key);
        return own.isPresent() ? own : Optional.ofNullable(this.otherInventories.get(key));
    }

    @Override
    public Set<Key> getInventoryKeys() {
        Set<Key> keys = new HashSet<>(this.inventoryRegistry().keys());
        keys.addAll(this.otherInventories.keySet());
        return Collections.unmodifiableSet(keys);
    }

    @Override
    public Collection<Menu> getInventories() {
        List<Menu> allInventories = new ArrayList<>(this.inventoryRegistry().values());
        for (List<Menu> inventoryList : this.inventories.values()) {
            allInventories.addAll(inventoryList);
        }
        return allInventories;
    }

    @Override
    public Collection<Menu> getInventories(Plugin plugin) {
        if (plugin == null) return new ArrayList<>();
        if (plugin == this.plugin) return new ArrayList<>(this.inventoryRegistry().values());
        return this.inventories.getOrDefault(plugin.getName(), new ArrayList<>());
    }

    @Override
    public Optional<Menu> findInventory(@NotNull String inventoryName) {
        int separator = inventoryName.indexOf(':');
        if (this.inventoryPaths && (separator < 0 || ZMenuKeys.inventoryKey(inventoryName).namespace().equals(ZMenuKeys.NAMESPACE))) {
            return this.inventoryRegistry().get(ZMenuKeys.inventoryPathKey(inventoryName.substring(separator + 1)));
        }

        Optional<Menu> optional = this.getInventory(ZMenuKeys.inventoryKey(inventoryName));
        if (optional.isPresent() || inventoryName.indexOf(':') >= 0) return optional;

        return this.otherInventories.values().stream()
                .filter(inventory -> ZMenuKeys.matches(inventory.key(), inventoryName))
                .min(Comparator.comparing(inventory -> inventory.getPlugin().getName(), String.CASE_INSENSITIVE_ORDER));
    }

    /**
     * @return whether the inventories of zMenu are named by their path, see {@code enable-inventory-paths}
     */
    public boolean usesInventoryPaths() {
        return this.inventoryPaths;
    }

    /**
     * Tells whether a reference written by a user names this inventory, read as
     * {@link #findInventory(String)} reads it.
     */
    public boolean matches(Menu inventory, String reference) {
        if (this.inventoryPaths) {
            return this.findInventory(reference).filter(found -> found.key().equals(inventory.key())).isPresent();
        }
        return ZMenuKeys.matches(inventory.key(), reference);
    }

    @Override
    public void deleteInventory(Menu inventory) {
        if (inventory.getPlugin() == this.plugin) {
            this.logReport(this.registries.update(Registries.INVENTORY, ZMenuKeys.NAMESPACE, editor -> {
                if (editor.previous().get(inventory.key()).orElse(null) == inventory) editor.remove(inventory.key());
            }));
            return;
        }

        List<Menu> inventories = this.inventories.get(inventory.getPlugin().getName());
        if (inventories != null) inventories.remove(inventory);
        this.otherInventories.remove(inventory.key(), inventory);
        this.otherInventoriesRevision.incrementAndGet();
    }

    /**
     * Remove the pending load of this file, if it is waiting for a load requirement.
     *
     * @param file the inventory file
     */
    public void removeInventoryLoadRequirement(File file) {
        File absoluteFile = file.getAbsoluteFile();
        this.removeInventoryLoadRequirements(requirementFile -> requirementFile.getAbsoluteFile().equals(absoluteFile));
    }

    /**
     * Remove the pending loads whose file matches the predicate.
     *
     * @param predicate the file predicate
     */
    public void removeInventoryLoadRequirements(Predicate<File> predicate) {
        this.inventoryLoadRequirements.removeIf(requirement -> predicate.test(requirement.getFile()));
    }

    @Override
    public boolean deleteInventory(@NotNull Key key) {
        Optional<Menu> optional = this.getInventory(key);
        optional.ifPresent(this::deleteInventory);
        return optional.isPresent();
    }

    @Override
    public void deleteInventories(Plugin plugin) {
        if (plugin == this.plugin) {
            this.logReport(this.registries.update(Registries.INVENTORY, ZMenuKeys.NAMESPACE, editor -> editor.previous().keys().forEach(editor::remove)));
            return;
        }

        List<Menu> removed = this.inventories.remove(plugin.getName());
        if (removed != null) {
            for (Menu inventory : removed) {
                this.otherInventories.remove(inventory.key(), inventory);
            }
            this.otherInventoriesRevision.incrementAndGet();
        }
    }

    @Override
    public @NotNull OpenResult open(@NotNull MenuOpenRequest request) {
        return this.open(request, this.pendingUses.offered(request.player()));
    }

    /**
     * Opens a menu with an item. Its use goes to what a listener of the open event shows instead, if any.
     */
    private OpenResult open(MenuOpenRequest request, @Nullable PendingUse pendingUse) {

        if (!request.player().isOnline()) return OpenResult.FAILED;

        MenuOpenEvent event = new MenuOpenEvent(request);
        this.pendingUses.offerDuring(pendingUse, event::call);
        if (event.isCancelled()) return pendingUse != null && pendingUse.isTaken() ? OpenResult.OPENED : OpenResult.CANCELLED;

        MenuOpenRequest opened = event.getRequest();
        if (opened.cause().equals(OpenCause.OPEN) && this.isAlreadyOpen(opened.player(), opened.menu())) {
            opened = opened.withCause(OpenCause.REFRESH);
        }

        return this.plugin.getMenuOpener().open(opened, pendingUse);
    }

    @Override
    public @NotNull OpenResult openPage(@NotNull Player player, int page) {
        ZMenuSession session = this.session(player);
        Optional<Menu> menu = session.currentMenu();
        if (menu.isEmpty()) return OpenResult.FAILED;
        return this.open(MenuOpenRequest.builder(player, menu.get()).page(page).history(session.history()).cause(OpenCause.PAGE).data(session.data()).build());
    }

    @Override
    public @NotNull OpenResult back(@NotNull Player player) {
        MenuHistory history = this.session(player).history();
        Optional<MenuHistory.Entry> previous = history.last();
        if (previous.isEmpty()) return OpenResult.FAILED;
        MenuHistory.Entry entry = previous.get();
        return this.open(MenuOpenRequest.builder(player, entry.menu()).page(entry.page()).history(history.pop()).cause(OpenCause.BACK).data(entry.data()).build());
    }

    @Override
    public @NotNull OpenResult home(@NotNull Player player) {
        Optional<MenuHistory.Entry> first = this.session(player).history().first();
        if (first.isEmpty()) return OpenResult.FAILED;
        return this.open(MenuOpenRequest.builder(player, first.get().menu()).cause(OpenCause.HOME).data(first.get().data()).build());
    }

    @Override
    public @NotNull ZMenuSession session(@NotNull Player player) {
        if (!player.isOnline()) {
            ZMenuSession session = this.sessions.get(player.getUniqueId());
            return session == null ? new ZMenuSession(player.getUniqueId()) : session;
        }
        return this.sessions.computeIfAbsent(player.getUniqueId(), ZMenuSession::new);
    }

    @Override
    public @NotNull Optional<MenuSession> findSession(@NotNull UUID playerId) {
        return Optional.ofNullable(this.sessions.get(playerId));
    }

    /**
     * @return the session of every player who has one
     */
    public @NotNull Collection<ZMenuSession> getSessions() {
        return Collections.unmodifiableCollection(this.sessions.values());
    }

    /**
     * Forgets the session of a player, when they quit.
     *
     * @param playerId the player
     */
    public void removeSession(@NotNull UUID playerId) {
        this.sessions.remove(playerId);
    }

    public void loadButtons() {

        ButtonService buttonManager = this.plugin.getButtonManager();
        AutoRegistrar autoRegistrar = new AutoRegistrar(this.plugin, this.registries);
        // Load Permissible before
        int count = autoRegistrar.registerZMenu(AutoRegistrar.PERMISSIBLE);
        if (Configuration.enableInformationMessage) {
            Logger.info("Registered " + count + " auto permissible loader(s).");
        }

        // Load actions

        if (Configuration.enablePlayerCommandsAsOPAction) { // Disabled by default for security reasons
            this.registerAction(new PlayerCommandAsOPLoader());
        }
        if (this.plugin.getDialogManager() != null) {
            this.registerAction(new DialogLoader(this.plugin, this.plugin.getDialogManager()));
        }
        if (this.plugin.getBedrockManager() != null) {
            this.registerAction(new BedrockLoader(this.plugin, this.plugin.getBedrockManager()));
        }

        int actionCount = autoRegistrar.registerZMenu(AutoRegistrar.ACTION);
        if (Configuration.enableInformationMessage) {
            Logger.info("Registered " + actionCount + " auto action loader(s).");
        }

        // NoneLoader
        this.registerButton(new NoneLoader(this.plugin, ZNoneButton.class, "none"));
        this.registerButton(new NoneLoader(this.plugin, ZNoneButton.class, "none_slot"));
        this.registerButton(new NoneLoader(this.plugin, ZNoneButton.class, "perform_command"));

        int buttonCount = autoRegistrar.registerZMenu(AutoRegistrar.BUTTON);
        if (Configuration.enableInformationMessage) {
            Logger.info("Registered " + buttonCount + " auto button loader(s).");
        }

        int itemStackCount = autoRegistrar.registerZMenu(AutoRegistrar.ITEM_STACK_SIMILAR);
        if (Configuration.enableInformationMessage) {
            Logger.info("Registered " + itemStackCount + " auto item stack similar(s).");
        }

        ButtonLoaderRegisterEvent event = new ButtonLoaderRegisterEvent(buttonManager, this, this.plugin.getPatternManager());
        event.call();

        WritableRegistry<CommandArgumentType> argumentTypes = this.registries.writable(Registries.COMMAND_ARGUMENT_TYPE);
        for (CommandArgumentType type : CommandArgumentTypes.builtins()) {
            argumentTypes.register(this.plugin, type);
        }
        argumentTypes.register(this.plugin, new BedrockPlayerArgumentType(this.plugin::getBedrockManager));
        int argumentTypeCount = autoRegistrar.registerZMenu(AutoRegistrar.COMMAND_ARGUMENT_TYPE);
        if (Configuration.enableInformationMessage) {
            Logger.info("Registered " + argumentTypeCount + " auto command argument type(s).");
        }
    }

    @Override
    public void loadInventories() {

        this.inventoryLoadRequirements.removeIf(requirement -> requirement.getPlugin() == this.plugin);

        this.logReport(this.registries.reload(Registries.INVENTORY));
        if (this.serverLoaded) this.reportWaitingInventories();
        this.openItems.reload();
        this.updateOpenItems();

        if (!Configuration.mainMenu.isBlank() && this.findInventory(Configuration.mainMenu).isEmpty()) {
            Logger.info("main-menu in config.yml is \"" + Configuration.mainMenu + "\", but no menu has this name: the main menu button, /zm openMainMenu and the swap-hand key open nothing until it exists (an addon may still load it).", LogType.WARNING);
        }
    }

    /**
     * Called once every plugin is enabled: an inventory still waiting then waits for something that will not come
     * (a typo in a button, action or requirement type, a missing plugin), so it is reported, even without
     * {@code enable-information-message}. After that, {@link #loadInventories()} reports them on every reload.
     */
    public void onServerLoaded() {
        this.serverLoaded = true;
        this.reportWaitingInventories();
    }

    private void reportWaitingInventories() {
        for (InventoryLoadRequirement requirement : List.copyOf(this.inventoryLoadRequirements)) {
            Logger.info("The inventory " + requirement.getFile().getPath() + " is not loaded: it waits for something no plugin registered."
                    + " Check these names for a typo, or install the plugin that adds them:\n" + requirement.getDisplayError().strip(), LogType.ERROR);
        }
    }

    @Override
    public @NotNull OpenResult open(@NotNull Player player, @NotNull Key key, int page) {
        return this.openOrTell(player, this.getInventory(key), key.value(), key.namespace(), page);
    }

    /**
     * Opens the inventory, or closes the player's one and tells them it does not exist.
     */
    private OpenResult openOrTell(Player player, Optional<Menu> optional, String name, String pluginName, int page) {
        if (optional.isEmpty()) {
            player.closeInventory();
            message(player, Message.INVENTORY_NOT_FOUND, Placeholders.raw("name", name).withRaw("toName", name));
            return OpenResult.FAILED;
        }

        return this.open(player, optional.get(), page);
    }

    @Override
    public void reloadInventory(Menu inventory) {

        if (inventory.getPlugin() != this.plugin) {
            this.deleteInventory(inventory);
        }

        /*
         * CommandManager commandManager = this.plugin.getCommandManager();
         * Optional<Command> optional = commandManager.getCommand(inventory); if
         * (optional.isPresent()) { Command command = optional.get();
         * commandManager.unregistetCommands(command); }
         */

        try {
            this.loadInventory(inventory.getPlugin(), inventory.getFile());
            this.updateOpenItems();
        } catch (InventoryException | RuntimeException e) {
            Logger.error(e);
        }

    }

    @Override
    public Menu loadInventoryOrSaveResource(Plugin plugin, String resourceName) throws InventoryException {

        File file = new File(plugin.getDataFolder(), resourceName);
        if (!file.exists()) {
            plugin.saveResource(resourceName, false);
        }

        return this.loadInventory(plugin, file);
    }


    public void sendInventories(CommandSender sender) {

        Map<String, List<Menu>> byPlugin = new LinkedHashMap<>();
        List<Menu> own = new ArrayList<>(this.inventoryRegistry().values());
        if (!own.isEmpty()) byPlugin.put(this.plugin.getName(), own);
        this.inventories.forEach((plugin, inventories) -> {
            if (!inventories.isEmpty()) byPlugin.put(plugin, inventories);
        });

        if (byPlugin.isEmpty()) {
            message(sender, Message.LIST_EMPTY);
            return;
        }

        byPlugin.forEach((plugin, inventories) -> {
            List<String> fileNames = new ArrayList<>(inventories.size());
            for (Menu inventory : inventories) {
                fileNames.add(ZMenuKeys.inventoryReference(inventory, "inventories"));
            }
            String inventoriesAsString = ZUtils.toList(fileNames, "§8", "§7");
            messageWO(sender, Message.LIST_INFO, Placeholders.raw("plugin", plugin).withNumber("amount", inventories.size()).withFormatted("inventories", inventoriesAsString));
        });
    }

    /**
     * Writes a new empty menu file in the {@code inventories} folder, or one of its sub-folders, and
     * loads it. A name leading outside that folder ({@code ../}, an absolute path) is refused.
     */
    public void createNewInventory(CommandSender sender, String fileName, int inventorySize, String inventoryName) {

        fileName = fileName.endsWith(".yml") ? fileName.substring(0, fileName.length() - 4) : fileName;
        Path folder = new File(this.plugin.getDataFolder(), "inventories").toPath().toAbsolutePath().normalize();
        Path target;
        try {
            target = folder.resolve(fileName + ".yml").normalize();
        } catch (InvalidPathException exception) {
            message(sender, Message.INVENTORY_CREATE_ERROR_PATH, Placeholders.raw("name", fileName));
            return;
        }
        if (!target.startsWith(folder) || target.equals(folder)) {
            message(sender, Message.INVENTORY_CREATE_ERROR_PATH, Placeholders.raw("name", fileName));
            return;
        }
        File file = target.toFile();
        if (file.exists()) {
            message(sender, Message.INVENTORY_CREATE_ERROR_ALREADY, Placeholders.raw("name", fileName));
            return;
        }

        YamlConfiguration configuration = new YamlConfiguration();
        configuration.set("name", inventoryName);
        configuration.set("size", inventorySize);
        configuration.set("items", new ArrayList<>());

        try {
            configuration.save(file);
        } catch (IOException exception) {
            message(sender, Message.INVENTORY_CREATE_ERROR_EXCEPTION, Placeholders.raw("error", exception.getMessage()));
            return;
        }

        message(sender, Message.INVENTORY_CREATE_SUCCESS, Placeholders.raw("name", fileName));

        try {
            this.loadInventory(this.plugin, file);
        } catch (InventoryException exception) {
            message(sender, Message.INVENTORY_CREATE_ERROR_EXCEPTION, Placeholders.raw("error", exception.getMessage()));
        }
    }

    private boolean isAlreadyOpen(Player player, Menu inventory) {
        return ShownMenus.of(player) instanceof MenuView inventoryDefault && inventoryDefault.getMenuInventory() == inventory;
    }

    @Override
    public void reopen(@NotNull Player player) {
        this.reopenIf(player, menu -> true);
    }

    @Override
    public void reopen(@NotNull Player player, @NotNull Plugin plugin) {
        this.reopenIf(player, menu -> menu.getPlugin() == plugin);
    }

    private void reopenIf(Player player, Predicate<Menu> predicate) {
        this.plugin.getScheduler().runAtEntity(player, w -> {
            ZMenuSession session = this.session(player);
            Optional<MenuView> view = session.currentView();
            if (view.isEmpty() || view.get().isClosed()) return;
            Menu menu = view.get().getMenuInventory();
            if (menu == null || !predicate.test(menu)) return;
            this.open(MenuOpenRequest.builder(player, menu).page(view.get().getPage()).history(session.history()).cause(OpenCause.REFRESH).data(session.data()).build());
        });
    }

    public void saveItem(CommandSender sender, ItemStack itemStack, String name, String type) {

        File file = new File(this.plugin.getDataFolder(), "save_items.yml");
        if (!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException exception) {
                Logger.error(exception);
            }
        }

        YamlConfiguration configuration = YamlConfiguration.loadConfiguration(file);

        ConfigurationSection configurationSection = configuration.getConfigurationSection("items.");
        if (configurationSection != null) {
            Set<String> names = configurationSection.getKeys(false);
            if (names.contains(name)) {
                message(sender, Message.SAVE_ERROR_NAME);
                return;
            }
        }

        if (type.equalsIgnoreCase("yml")) {
            MenuItemStackConversion conversion = this.plugin.getItemStackService().fromItemStack(itemStack);
            conversion.menuItemStack().serialize(configuration.createSection("items." + name));
            if (!conversion.isReadable()) {
                message(sender, Message.SAVE_BASE64_FALLBACK, Placeholders.raw("name", name).withRaw("components", String.join(", ", conversion.unsupportedComponents())));
            }
        } else if (type.equalsIgnoreCase("base64")) {
            String base64 = ItemStackUtils.serializeItemStack(itemStack);
            configuration.set("items." + name + ".material", "base64:" + base64);
        } else {
            message(sender, Message.SAVE_ERROR_TYPE);
            return;
        }

        try {
            configuration.save(file);
        } catch (IOException exception) {
            Logger.error(exception);
        }

        message(sender, Message.SAVE_SUCCESS, Placeholders.raw("name", name));

    }

    @EventHandler
    public void onQuid(PlayerQuitEvent event) {
        UUID uniqueId = event.getPlayer().getUniqueId();
        this.removeSession(uniqueId);
    }

    @Override
    public ContainerMenuView detachedView() {
        ContainerMenuView inventoryDefault = new ContainerMenuView();
        inventoryDefault.setPlugin(this.plugin);
        return inventoryDefault;
    }

    public void loadElement(InventoryRequirementType type, String value) {

        List<InventoryLoadRequirement> ready = new ArrayList<>();
        for (InventoryLoadRequirement inventoryLoadRequirement : this.inventoryLoadRequirements) {
            inventoryLoadRequirement.removeRequirement(type, value);
            if (inventoryLoadRequirement.canLoad()) ready.add(inventoryLoadRequirement);
        }
        this.inventoryLoadRequirements.removeAll(ready);

        for (InventoryLoadRequirement inventoryLoadRequirement : ready) {
            if (Configuration.enableInformationMessage) {
                Logger.info("Conditions are met to load the file " + inventoryLoadRequirement.getFile().getPath(), LogType.SUCCESS);
            }
            try {
                this.loadInventory(inventoryLoadRequirement.getPlugin(), inventoryLoadRequirement.getFile());
            } catch (InventoryException | RuntimeException exception) {
                Logger.error(exception);
            }
        }
    }

    @Override
    public void registerInventoryListener(MenuListener inventoryListener) {
        this.inventoryListeners.add(inventoryListener);
    }

    @Override
    public void unregisterInventoryListener(MenuListener inventoryListener) {
        this.inventoryListeners.remove(inventoryListener);
    }

    /**
     * Removes the menu listeners whose class a disabling plugin defined.
     */
    public void unregisterInventoryListeners(@NotNull ClassLoader loader) {
        this.inventoryListeners.removeIf(listener -> listener.getClass().getClassLoader() == loader);
    }

    @Override
    public List<MenuListener> getInventoryListeners() {
        return this.inventoryListeners;
    }
}
