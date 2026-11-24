package fr.maxlego08.menu;

import fr.maxlego08.menu.animation.ZAnimationManager;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.action.ActionLoader;
import fr.maxlego08.menu.api.animation.slot.AnimationManager;
import fr.maxlego08.menu.api.animation.slot.SlotAnimationLoader;
import fr.maxlego08.menu.api.annotation.*;
import fr.maxlego08.menu.api.bedrock.BedrockService;
import fr.maxlego08.menu.api.button.ButtonLoader;
import fr.maxlego08.menu.api.button.ButtonOption;
import fr.maxlego08.menu.api.button.ButtonOptionType;
import fr.maxlego08.menu.api.button.ButtonService;
import fr.maxlego08.menu.requirement.checker.InventoryLoadRequirement;
import fr.maxlego08.menu.requirement.checker.InventoryRequirementType;
import fr.maxlego08.menu.api.command.CommandArgumentValidator;
import fr.maxlego08.menu.api.config.Loader;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.dialog.DialogService;
import fr.maxlego08.menu.api.item.enchantment.Enchantments;
import fr.maxlego08.menu.api.menu.engine.OpenCause;
import fr.maxlego08.menu.api.event.FastEvent;
import fr.maxlego08.menu.api.event.ButtonLoaderRegisterEvent;
import fr.maxlego08.menu.api.event.InventoryLoadEvent;
import fr.maxlego08.menu.api.event.PlayerOpenInventoryEvent;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.exception.InventoryFileNotFound;
import fr.maxlego08.menu.api.text.font.FontImage;
import fr.maxlego08.menu.api.item.ItemStackSimilar;
import fr.maxlego08.menu.api.item.MenuItemStackConversion;
import fr.maxlego08.menu.api.loader.ClassRegistry;
import fr.maxlego08.menu.api.loader.NoneLoader;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuListener;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.menu.option.EnumInventory;
import fr.maxlego08.menu.api.menu.option.OpenWithItem;
import fr.maxlego08.menu.api.menu.pagination.PaginationManager;
import fr.maxlego08.menu.api.registry.KeyedRegistry;
import fr.maxlego08.menu.api.registry.RegistrationException;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.registry.RegistryListener;
import fr.maxlego08.menu.api.registry.reload.ReloadContext;
import fr.maxlego08.menu.api.registry.reload.ReloadReport;
import fr.maxlego08.menu.api.requirement.PermissibleLoader;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.cache.OfflinePlayerCache;
import fr.maxlego08.menu.common.utils.version.VersionFilter;
import fr.maxlego08.menu.button.buttons.ZNoneButton;
import fr.maxlego08.menu.command.validators.MaterialArgumentValidator;
import fr.maxlego08.menu.common.utils.ClickTypeParser;
import fr.maxlego08.menu.common.utils.PluginUtils;
import fr.maxlego08.menu.common.utils.ZUtils;
import fr.maxlego08.menu.common.utils.cache.YamlFileCache;
import fr.maxlego08.menu.common.utils.cache.YamlFileCacheEntry;
import fr.maxlego08.menu.common.utils.nms.ItemStackUtils;
import fr.maxlego08.menu.common.utils.yaml.YamlParser;
import fr.maxlego08.menu.inventory.inventories.InventoryDefault;
import fr.maxlego08.menu.inventory.setter.ContainerInventorySetter;
import fr.maxlego08.menu.inventory.zinv.ZInventory;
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
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ZInventoryManager extends ZUtils implements MenuService {
    private final ZPaginationManager paginationManager = new ZPaginationManager();
    private final AnimationManager animationManager;
    private final ZRegistryManager registries = new ZRegistryManager();
    private boolean slotAnimationsLoaded;
    private final Map<String, List<Menu>> inventories = new ConcurrentHashMap<>();
    private final List<MenuListener> inventoryListeners = new ArrayList<>();
    private final ZMenuPlugin plugin;
    private final Map<UUID, Menu> currentInventories = new ConcurrentHashMap<>();
    private final Map<Plugin, FastEvent> fastEventMap = new ConcurrentHashMap<>();

    private final Map<Key, Menu> otherInventories = new ConcurrentHashMap<>();

    /**
     * The value of {@code enable-inventory-paths} the inventories of zMenu were loaded with. It only
     * changes when they are all loaded again, so the keys and the references always follow the same rule.
     */
    private volatile boolean inventoryPaths;

    private final List<InventoryLoadRequirement> inventoryLoadRequirements = new ArrayList<>();

    public ZInventoryManager(@NotNull ZMenuPlugin plugin) {
        super();
        this.plugin = plugin;
        this.animationManager = new ZAnimationManager(plugin, this.registries);
        this.registries.provider(Registries.INVENTORY, ZMenuKeys.NAMESPACE, this::provideInventories);
        this.registries.listen(Registries.PERMISSIBLE, this.waitingInventoriesLoader(InventoryRequirementType.PERMISSIBLE));
        this.registries.listen(Registries.ACTION, this.waitingInventoriesLoader(InventoryRequirementType.ACTION));
        this.registries.listen(Registries.BUTTON, this.waitingInventoriesLoader(InventoryRequirementType.BUTTON));
    }

    private void registerAction(ActionLoader loader) {
        this.registries.writable(Registries.ACTION).register(this.plugin, loader, loader.aliases());
    }

    private void registerValidator(CommandArgumentValidator validator) {
        this.registries.writable(Registries.COMMAND_ARGUMENT_VALIDATOR).register(this.plugin, validator);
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

        ClassRegistry<SlotAnimationLoader, MenuPlugin> registry = ClassRegistry.
                <SlotAnimationLoader, MenuPlugin>of(SlotAnimationLoader.class, loader -> {
                    try {
                        this.registerSlotAnimation(this.plugin, loader);
                    } catch (RegistrationException exception) {
                        Logger.info(exception.getMessage(), LogType.ERROR);
                    }
                })
                .tryNoArgsConstructor()
                .tryConstructor((clazz, plugin) -> clazz.getConstructor(MenuPlugin.class).newInstance(plugin))
                .errorLogger(Logger::error);

        int count = VersionFilter.scanAndRegister("fr.maxlego08.menu", this.plugin, AutoSlotAnimationLoader.class, registry);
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
    public Menu loadInventory(Plugin plugin, File file) throws InventoryException {
        return this.loadInventory(plugin, file, ZInventory.class);
    }

    @Override
    public Menu loadInventory(Plugin plugin, String fileName) throws InventoryException {
        return this.loadInventory(plugin, fileName, ZInventory.class);
    }

    @Override
    public Menu loadInventory(Plugin plugin, String fileName, Class<? extends Menu> classz) throws InventoryException {

        File file = new File(plugin.getDataFolder(), fileName);
        if (!file.exists()) {
            throw new InventoryFileNotFound("Cannot find " + plugin.getDataFolder().getAbsolutePath() + "/" + fileName);
        }

        return this.loadInventory(plugin, file, classz);
    }

    /**
     * Loads an inventory. One of zMenu's own replaces the entry of the same file name in the
     * inventory registry; one of another plugin goes in the maps kept for other plugins.
     */
    @Override
    public Menu loadInventory(Plugin plugin, File file, Class<? extends Menu> classz) throws InventoryException {

        Menu inventory = this.parseInventory(plugin, file, classz);
        if (inventory == null) return null;

        if (plugin == this.plugin) {
            if (this.inventoryPaths) this.applyInventoryPath(inventory, file);
            ReloadReport report = this.registries.update(Registries.INVENTORY, ZMenuKeys.NAMESPACE, editor -> {
                editor.remove(inventory.key());
                editor.register(inventory);
                editor.onPublish(() -> this.inventoryLoaded(plugin, file, inventory));
            });
            this.logReport(report);
            return report.applied() ? inventory : null;
        }

        List<Menu> inventories = this.inventories.getOrDefault(plugin.getName(), new ArrayList<>());
        inventories.add(inventory);
        this.inventories.put(plugin.getName(), inventories);
        this.otherInventories.put(inventory.key(), inventory);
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
                Menu inventory = this.parseInventory(this.plugin, file, ZInventory.class);
                if (inventory == null) continue;

                if (paths) this.applyInventoryPath(inventory, file);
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
    private void applyInventoryPath(Menu inventory, File file) {
        String path = ZMenuKeys.inventoryPath(new File(this.plugin.getDataFolder(), "inventories"), file);
        if (path == null || !(inventory instanceof ContainerInventorySetter setter)) return;

        setter.setKey(ZMenuKeys.inventoryPathKey(path));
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
        if (Configuration.enableFastEvent) this.getFastEvents().forEach(event -> event.onInventoryLoad(inventoryLoadEvent));
        else inventoryLoadEvent.call();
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
     * @return the inventory, or null if it is disabled or waits for a requirement
     */
    @Nullable
    private Menu parseInventory(Plugin plugin, File file, Class<? extends Menu> classz) throws InventoryException {

        Optional<YamlFileCacheEntry> yamlFileEntry;
        try {
            yamlFileEntry = YamlFileCache.getYamlFileEntryStrict(file.toPath());
        } catch (IOException | InvalidConfigurationException exception) {
            throw new InventoryException("Cannot read " + file.getPath() + ": " + exception.getMessage(), exception);
        }

        if (yamlFileEntry.isEmpty()) throw new InventoryFileNotFound("Cannot find " + file.getAbsolutePath() + ". File does not exist.");

        YamlConfiguration configuration = yamlFileEntry.get().getYamlConfiguration();

        Map<String, Object> placeholders = this.plugin.getGlobalPlaceholders();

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
        Optional<InventoryLoadRequirement> optional = checker.canLoadInventory(configuration, plugin, file, classz);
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

        Loader<Menu> loader = isDeluxeMenu ? new InventoryDeluxeMenuLoader(this.plugin) : new InventoryLoader(this.plugin);
        return loader.load(configuration, "", file, classz, plugin);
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

        String pluginName = inventory.getPlugin().getName();
        List<Menu> inventories = this.inventories.getOrDefault(pluginName, new ArrayList<>());
        inventories.remove(inventory);
        this.inventories.put(pluginName, inventories);
        if (this.otherInventories.remove(inventory.key(), inventory)) {
            inventories.stream()
                    .filter(other -> other.key().equals(inventory.key()))
                    .reduce((first, second) -> second)
                    .ifPresent(other -> this.otherInventories.put(other.key(), other));
        }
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
        }
    }

    @Override
    public void openInventory(Player player, Menu inventory) {
        this.openInventory(player, inventory, 1, new ArrayList<>());
    }

    @Override
    public void openInventory(Player player, Menu inventory, int page) {
        this.openInventory(player, inventory, page, new ArrayList<>());
    }

    @Override
    public void openInventoryWithOldInventories(Player player, Menu inventory, int page) {

        List<Menu> oldInventories = new ArrayList<>();


        var topInventory = player.getOpenInventory().getTopInventory();
        if (topInventory != null && topInventory.getHolder() instanceof InventoryDefault inventoryDefault) {
            Menu fromInventory = inventoryDefault.getMenuInventory();
            oldInventories = inventoryDefault.getOldInventories();
            oldInventories.add(fromInventory);
        }

        this.openInventory(player, inventory, page, oldInventories);
    }

    @Override
    public void openInventory(Player player, Menu inventory, int page, List<Menu> oldInventories) {

        PlayerOpenInventoryEvent playerOpenInventoryEvent = new PlayerOpenInventoryEvent(player, inventory, page, oldInventories);
        if (Configuration.enableFastEvent) {
            this.getFastEvents().forEach(event -> event.onPlayerOpenInventory(playerOpenInventoryEvent));
        } else playerOpenInventoryEvent.call();

        if (playerOpenInventoryEvent.isCancelled()) return;

        page = playerOpenInventoryEvent.getPage();
        oldInventories = playerOpenInventoryEvent.getOldInventories();

        OpenCause cause = this.isAlreadyOpen(player, inventory) ? OpenCause.REFRESH : OpenCause.OPEN;

        this.currentInventories.put(player.getUniqueId(), inventory);
        this.createInventory(this.plugin, player, EnumInventory.INVENTORY_DEFAULT, page, inventory, oldInventories, cause);
    }

    public void loadButtons() {

        ButtonService buttonManager = this.plugin.getButtonManager();
        // Load Permissible before
        ClassRegistry<PermissibleLoader, MenuPlugin> permissibleRegistry = ClassRegistry.
                <PermissibleLoader,MenuPlugin>of(PermissibleLoader.class, loader -> this.registries.writable(Registries.PERMISSIBLE).register(this.plugin, loader))
                .tryConstructor((clazz, plugin) -> clazz.getConstructor(MenuPlugin.class).newInstance(plugin))
                .tryConstructor(((clazz, plugin) -> clazz.getConstructor(ButtonService.class).newInstance(buttonManager)))
                .tryNoArgsConstructor()
                .errorLogger(Logger::error);

        int count = VersionFilter.scanAndRegister("fr.maxlego08.menu", this.plugin, AutoPermissibleLoader.class, permissibleRegistry);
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

        ClassRegistry<ActionLoader, MenuPlugin> actionRegistry = ClassRegistry.
                <ActionLoader,MenuPlugin>of(ActionLoader.class, this::registerAction)
                .tryConstructor((clazz, plugin) -> clazz.getConstructor(MenuPlugin.class).newInstance(plugin))
                .tryNoArgsConstructor()
                .errorLogger(Logger::error);

        int actionCount = VersionFilter.scanAndRegister("fr.maxlego08.menu", this.plugin, AutoActionLoader.class, actionRegistry);
        if (Configuration.enableInformationMessage) {
            Logger.info("Registered " + actionCount + " auto action loader(s).");
        }

        // NoneLoader
        this.registerButton(new NoneLoader(this.plugin, ZNoneButton.class, "none"));
        this.registerButton(new NoneLoader(this.plugin, ZNoneButton.class, "none_slot"));
        this.registerButton(new NoneLoader(this.plugin, ZNoneButton.class, "perform_command"));

        ClassRegistry<ButtonLoader, MenuPlugin> buttonRegistry = ClassRegistry.
                <ButtonLoader, MenuPlugin>of(ButtonLoader.class, this::registerButton)
                .tryConstructor((clazz, plugin) -> clazz.getConstructor(MenuPlugin.class).newInstance(plugin))
                .tryConstructor(((clazz, plugin) -> clazz.getConstructor(Plugin.class).newInstance(plugin)))
                .tryNoArgsConstructor()
                .errorLogger(Logger::error);

        int buttonCount = VersionFilter.scanAndRegister("fr.maxlego08.menu", this.plugin, AutoButtonLoader.class, buttonRegistry);
        if (Configuration.enableInformationMessage) {
            Logger.info("Registered " + buttonCount + " auto button loader(s).");
        }

        ClassRegistry<ItemStackSimilar, MenuPlugin> itemStackRegistry = ClassRegistry.
                <ItemStackSimilar, MenuPlugin>of(ItemStackSimilar.class, similar -> this.registries.writable(Registries.ITEM_VERIFICATION).register(this.plugin, similar))
                .tryNoArgsConstructor()
                .errorLogger(Logger::error);

        int itemStackCount = VersionFilter.scanAndRegister("fr.maxlego08.menu", this.plugin, AutoItemStackSimilar.class, itemStackRegistry);
        if (Configuration.enableInformationMessage) {
            Logger.info("Registered " + itemStackCount + " auto item stack similar(s).");
        }

        ButtonLoaderRegisterEvent event = new ButtonLoaderRegisterEvent(buttonManager, this, this.plugin.getPatternManager());
        event.call();

        this.registerValidator(MaterialArgumentValidator.material());
        this.registerValidator(MaterialArgumentValidator.block());

        ClassRegistry<CommandArgumentValidator, MenuPlugin> validatorRegistry = ClassRegistry.
                <CommandArgumentValidator, MenuPlugin>of(CommandArgumentValidator.class, this::registerValidator)
                .tryNoArgsConstructor()
                .tryConstructor((clazz, plugin) -> clazz.getConstructor(MenuPlugin.class).newInstance(plugin))
                .tryConstructor((clazz, plugin) -> clazz.getConstructor(Plugin.class).newInstance(plugin))
                .errorLogger(Logger::error);

        int validatorCount = VersionFilter.scanAndRegister("fr.maxlego08.menu", this.plugin, AutoCommandArgumentValidator.class, validatorRegistry);
        if (Configuration.enableInformationMessage) {
            Logger.info("Registered " + validatorCount + " auto command argument validator(s).");
        }
    }

    @Override
    public void loadInventories() {

        this.paginationManager.clearMenuPages();
        this.inventoryLoadRequirements.removeIf(requirement -> requirement.getPlugin() == this.plugin);

        this.logReport(this.registries.reload(Registries.INVENTORY));
    }

    @Override
    public void openInventory(Player player, @NotNull Key key) {
        this.openInventory(player, key, 1);
    }

    @Override
    public void openInventory(Player player, @NotNull Key key, int page) {
        this.openOrTell(player, this.getInventory(key), key.value(), key.namespace(), page);
    }

    /**
     * Opens the inventory, or closes the player's one and tells them it does not exist.
     */
    private void openOrTell(Player player, Optional<Menu> optional, String name, String pluginName, int page) {
        if (optional.isEmpty()) {
            player.closeInventory();
            message(this.plugin, player, Message.INVENTORY_NOT_FOUND, "%name%", name, "%toName%", name, "%plugin%", pluginName);
            return;
        }

        this.openInventory(player, optional.get(), page);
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
        } catch (InventoryException e) {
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

    @Override
    public Menu loadInventoryOrSaveResource(Plugin plugin, String resourceName, Class<? extends Menu> classz) throws InventoryException {

        File file = new File(plugin.getDataFolder(), resourceName);
        if (!file.exists()) {
            plugin.saveResource(resourceName, false);
        }

        return this.loadInventory(plugin, file, classz);

    }

    @Override
    public Optional<Menu> getCurrentPlayerInventory(Player player) {
        return Optional.ofNullable(this.currentInventories.getOrDefault(player.getUniqueId(), null));
    }

    @Override
    public void unregisterListener(Plugin plugin) {
        this.fastEventMap.remove(plugin);
    }

    @Override
    public void registerFastEvent(Plugin plugin, FastEvent fastEvent) {
        this.fastEventMap.put(plugin, fastEvent);
    }

    @Override
    public Collection<FastEvent> getFastEvents() {
        return this.fastEventMap.values();
    }

    public void sendInventories(CommandSender sender) {

        Map<String, List<Menu>> byPlugin = new LinkedHashMap<>();
        List<Menu> own = new ArrayList<>(this.inventoryRegistry().values());
        if (!own.isEmpty()) byPlugin.put(this.plugin.getName(), own);
        this.inventories.forEach((plugin, inventories) -> {
            if (!inventories.isEmpty()) byPlugin.put(plugin, inventories);
        });

        if (byPlugin.isEmpty()) {
            message(this.plugin, sender, Message.LIST_EMPTY);
            return;
        }

        byPlugin.forEach((plugin, inventories) -> {
            List<String> fileNames = new ArrayList<>(inventories.size());
            for (Menu inventory : inventories) {
                fileNames.add(ZMenuKeys.inventoryReference(inventory, "inventories"));
            }
            String inventoriesAsString = ZUtils.toList(fileNames, "§8", "§7");
            messageWO(this.plugin, sender, Message.LIST_INFO, "%plugin%", plugin, "%amount%", inventories.size(), "%inventories%", inventoriesAsString);
        });
    }

    public void createNewInventory(CommandSender sender, String fileName, int inventorySize, String inventoryName) {

        fileName = fileName.replace(".yml", "");
        File file = new File(this.plugin.getDataFolder(), "inventories/" + fileName + ".yml");
        if (file.exists()) {
            message(this.plugin, sender, Message.INVENTORY_CREATE_ERROR_ALREADY, "%name%", fileName);
            return;
        }
        try {
            file.createNewFile();
        } catch (IOException exception) {
            message(this.plugin, sender, Message.INVENTORY_CREATE_ERROR_EXCEPTION, "%error%", exception.getMessage());
        }

        YamlConfiguration configuration = YamlConfiguration.loadConfiguration(file);

        configuration.set("name", inventoryName);
        configuration.set("size", inventorySize);
        configuration.set("items", new ArrayList<>());

        try {
            configuration.save(file);
        } catch (IOException exception) {
            message(this.plugin, sender, Message.INVENTORY_CREATE_ERROR_EXCEPTION, "%error%", exception.getMessage());
        }

        message(this.plugin, sender, Message.INVENTORY_CREATE_SUCCESS, "%name%", fileName);

        try {
            this.loadInventory(this.plugin, file);
        } catch (InventoryException exception) {
            message(this.plugin, sender, Message.INVENTORY_CREATE_ERROR_EXCEPTION, "%error%", exception.getMessage());
        }
    }

    private boolean isAlreadyOpen(Player player, Menu inventory) {
        InventoryHolder holder = player.getOpenInventory().getTopInventory().getHolder();
        return holder instanceof InventoryDefault inventoryDefault && inventoryDefault.getMenuInventory() == inventory;
    }

    @Override
    public void updateInventory(Player player) {
        this.plugin.getScheduler().runAtEntity(player, w -> {
            InventoryHolder holder = player.getOpenInventory().getTopInventory().getHolder();
            if (holder instanceof InventoryDefault inventoryDefault) {
                this.openInventory(player, inventoryDefault.getMenuInventory(), inventoryDefault.getPage(), inventoryDefault.getOldInventories());
            }
        });
    }

    @Override
    public void updateInventoryCurrentPage(Player player) {
        this.plugin.getScheduler().runAtEntity(player, w -> {
            InventoryHolder holder = player.getOpenInventory().getTopInventory().getHolder();
            if (holder instanceof InventoryDefault inventoryDefault) {
                this.openInventory(player, inventoryDefault.getMenuInventory(), this.paginationManager.getMenuPage(player.getUniqueId()), inventoryDefault.getOldInventories());
            }
        });
    }

    @Override
    public void updateInventory(Player player, Plugin plugin) {
        this.plugin.getScheduler().runAtEntity(player, w -> {
            InventoryHolder holder = player.getOpenInventory().getTopInventory().getHolder();
            if (holder instanceof InventoryDefault inventoryDefault) {
                if (inventoryDefault.getMenuInventory().getPlugin() == plugin) {
                    this.openInventory(player, inventoryDefault.getMenuInventory(), inventoryDefault.getPage(), inventoryDefault.getOldInventories());
                }
            }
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
                message(this.plugin, sender, Message.SAVE_ERROR_NAME);
                return;
            }
        }

        if (type.equalsIgnoreCase("yml")) {
            MenuItemStackConversion conversion = this.plugin.getItemStackService().fromItemStack(itemStack);
            conversion.menuItemStack().serialize(configuration.createSection("items." + name));
            if (!conversion.isReadable()) {
                message(this.plugin, sender, Message.SAVE_BASE64_FALLBACK, "%name%", name, "%components%", String.join(", ", conversion.unsupportedComponents()));
            }
        } else if (type.equalsIgnoreCase("base64")) {
            String base64 = ItemStackUtils.serializeItemStack(itemStack);
            configuration.set("items." + name + ".material", "base64:" + base64);
        } else {
            message(this.plugin, sender, Message.SAVE_ERROR_TYPE, "%name%", name);
            return;
        }

        try {
            configuration.save(file);
        } catch (IOException exception) {
            Logger.error(exception);
        }

        message(this.plugin, sender, Message.SAVE_SUCCESS, "%name%", name);

    }

    @EventHandler
    public void onQuid(PlayerQuitEvent event) {
        UUID uniqueId = event.getPlayer().getUniqueId();
        this.currentInventories.remove(uniqueId);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getItem() == null) return;

        for (Menu inventory : this.getInventories()) {
            OpenWithItem openWithItem = inventory.getOpenWithItem();
            if (openWithItem != null && openWithItem.shouldTrigger(event)) {
                event.setCancelled(true);
                this.openInventory(event.getPlayer(), inventory);
                return;
            }
        }
    }

    @Override
    public InventoryDefault getFakeInventory() {
        InventoryDefault inventoryDefault = new InventoryDefault();
        inventoryDefault.setPlugin(this.plugin);
        return inventoryDefault;
    }

    public void loadElement(InventoryRequirementType type, String value) {

        Iterator<InventoryLoadRequirement> iterator = this.inventoryLoadRequirements.iterator();
        while (iterator.hasNext()) {
            InventoryLoadRequirement inventoryLoadRequirement = iterator.next();
            inventoryLoadRequirement.removeRequirement(type, value);

            if (inventoryLoadRequirement.canLoad()) {
                if (Configuration.enableInformationMessage) {
                    Logger.info("Conditions are met to load the file " + inventoryLoadRequirement.getFile().getPath(), LogType.SUCCESS);
                }

                try {
                    this.loadInventory(inventoryLoadRequirement.getPlugin(), inventoryLoadRequirement.getFile(), inventoryLoadRequirement.getClassz());
                } catch (InventoryException exception) {
                    Logger.error(exception);
                } finally {
                    iterator.remove();
                }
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

    @Override
    public List<MenuListener> getInventoryListeners() {
        return this.inventoryListeners;
    }
}
