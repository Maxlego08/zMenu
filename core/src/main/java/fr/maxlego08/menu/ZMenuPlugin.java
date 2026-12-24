package fr.maxlego08.menu;

import dev.dejvokep.boostedyaml.YamlDocument;
import dev.faststats.bukkit.BukkitContext;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.animation.title.TitleAnimationService;
import fr.maxlego08.menu.api.annotation.AutoFontImage;
import fr.maxlego08.menu.api.annotation.AutoHook;
import fr.maxlego08.menu.api.bedrock.BedrockService;
import fr.maxlego08.menu.api.button.ButtonService;
import fr.maxlego08.menu.api.command.CommandManager;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.configuration.Feature;
import fr.maxlego08.menu.api.configuration.ZMenuSettings;
import fr.maxlego08.menu.api.dialog.DialogService;
import fr.maxlego08.menu.api.dialog.canvas.CanvasManager;
import fr.maxlego08.menu.api.item.ItemStackService;
import fr.maxlego08.menu.api.item.attribute.AttributApplier;
import fr.maxlego08.menu.api.item.component.ItemComponentService;
import fr.maxlego08.menu.api.item.click.ClickItemService;
import fr.maxlego08.menu.api.item.custom.CustomItemService;
import fr.maxlego08.menu.api.item.dupe.DupeManager;
import fr.maxlego08.menu.api.item.enchantment.Enchantments;
import fr.maxlego08.menu.api.loader.ClassRegistry;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.menu.open.OpenData;
import fr.maxlego08.menu.api.menu.pattern.PatternManager;
import fr.maxlego08.menu.api.menu.saved.ClearedInventoryService;
import fr.maxlego08.menu.api.menu.saved.LeaveReason;
import fr.maxlego08.menu.api.packet.PacketManager;
import fr.maxlego08.menu.api.registry.AutoRegistration;
import fr.maxlego08.menu.api.registry.RegistrationContext;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.registry.WritableRegistry;
import fr.maxlego08.menu.api.scheduler.MenuScheduler;
import fr.maxlego08.menu.api.scheduler.MenuTask;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.settings.SettingsService;
import fr.maxlego08.menu.api.settings.SettingsView;
import fr.maxlego08.menu.api.sound.SoundService;
import fr.maxlego08.menu.api.storage.StorageManager;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.api.text.font.FontImage;
import fr.maxlego08.menu.api.text.placeholder.ZMenuPlaceholder;
import fr.maxlego08.menu.api.text.toast.ToastHelper;
import fr.maxlego08.menu.api.version.ClientVersionManager;
import fr.maxlego08.menu.api.version.ClientVersionProvider;
import fr.maxlego08.menu.api.version.MinecraftVersion;
import fr.maxlego08.menu.api.website.WebsiteManager;
import fr.maxlego08.menu.click.ItemClickListener;
import fr.maxlego08.menu.click.LiveItemTextListener;
import fr.maxlego08.menu.click.OpenItemListener;
import fr.maxlego08.menu.mechanics.onclick.OnClickSource;
import fr.maxlego08.menu.command.commands.CommandMenu;
import fr.maxlego08.menu.common.enums.Permission;
import fr.maxlego08.menu.common.hook.HookContext;
import fr.maxlego08.menu.common.hook.HookPhase;
import fr.maxlego08.menu.common.hook.PluginHook;
import fr.maxlego08.menu.common.scheduler.PaperMenuScheduler;
import fr.maxlego08.menu.common.utils.cache.YamlFileCache;
import fr.maxlego08.menu.common.utils.version.VersionFilter;
import fr.maxlego08.menu.dialog.ZDialogManager;
import fr.maxlego08.menu.dialog.canvas.ZCanvasManager;
import fr.maxlego08.menu.dupe.DupeAlertService;
import fr.maxlego08.menu.dupe.DupeListener;
import fr.maxlego08.menu.dupe.PDCDupeManager;
import fr.maxlego08.menu.enchantment.ZEnchantments;
import fr.maxlego08.menu.font.EmptyFont;
import fr.maxlego08.menu.inventory.InventoryHotReload;
import fr.maxlego08.menu.itemstack.ZItemStackService;
import fr.maxlego08.menu.listener.ItemUpdaterListener;
import fr.maxlego08.menu.meta.ApplySpigotAttribute;
import fr.maxlego08.menu.meta.ComponentMeta;
import fr.maxlego08.menu.pattern.ZPatternManager;
import fr.maxlego08.menu.placeholder.ItemPlaceholders;
import fr.maxlego08.menu.placeholder.MenuPlaceholders;
import fr.maxlego08.menu.placeholder.PlaceholderParser;
import fr.maxlego08.menu.players.DataManager;
import fr.maxlego08.menu.players.ZDataManager;
import fr.maxlego08.menu.players.inventory.ZClearedInventoryService;
import fr.maxlego08.menu.registry.AutoRegistrar;
import fr.maxlego08.menu.registry.CoreRegistries;
import fr.maxlego08.menu.registry.DefaultMaterialTags;
import fr.maxlego08.menu.registry.ZRuleLoaderRegistry;
import fr.maxlego08.menu.save.LanguageFiles;
import fr.maxlego08.menu.save.MessageLoader;
import fr.maxlego08.menu.settings.MenuSettingsSupport;
import fr.maxlego08.menu.settings.ZMenuSettingsEffects;
import fr.maxlego08.menu.settings.ZSettingsService;
import fr.maxlego08.menu.settings.editor.PaperSettingsView;
import fr.maxlego08.menu.settings.editor.SettingsEditor;
import fr.maxlego08.menu.settings.editor.SettingsEditorListener;
import fr.maxlego08.menu.sound.ZSoundService;
import fr.maxlego08.menu.storage.ZStorageManager;
import fr.maxlego08.menu.text.PaperTextService;
import fr.maxlego08.menu.variables.ZVariableService;
import fr.maxlego08.menu.version.PaperProtocolClientVersionProvider;
import fr.maxlego08.menu.view.MenuOpener;
import fr.maxlego08.menu.view.MenuViewListener;
import fr.maxlego08.menu.view.ViewFactory;
import fr.maxlego08.menu.website.ZWebsiteManager;
import fr.maxlego08.menu.zcore.ComponentItemStackPlatformHelper;
import fr.maxlego08.menu.zcore.ZPlugin;
import fr.maxlego08.menu.zcore.logger.BukkitLogger;
import fr.maxlego08.menu.zcore.logger.ComponentLogger;
import fr.maxlego08.menu.zcore.logger.Logger;
import fr.maxlego08.menu.zcore.utils.VersionedYamlFile;
import fr.maxlego08.menu.zcore.utils.plugins.Metrics;
import fr.maxlego08.menu.zcore.utils.plugins.Plugins;
import fr.maxlego08.menu.zcore.utils.plugins.VersionChecker;
import fr.maxlego08.menu.zcore.utils.toast.ToastManager;
import fr.robie.paperdispatch.cache.OfflinePlayerCache;
import fr.robie.paperdispatch.manager.ICommandManager;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.ServicesManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * System to create your plugins very simply Projet with <a href="https://github.com/Maxlego08/TemplatePlugin">https://github.com/Maxlego08/TemplatePlugin</a>
 * Documentation: <a href="https://docs.groupez.dev/zmenu/getting-started/">https://docs.groupez.dev/zmenu/getting-started</a>
 * <p>
 * zMenus is a complete inventory plugin.
 * You can create your inventories and link them to custom commands. With the button system you will be able to push to the maximum the customization of your inventories.
 * You need to create an inventory per file, and you can sort your files into folders.
 * The plugin has an advanced API to allow other developers to use the same inventory configuration system. You can link inventories of several plugins together without any worries! The goal of this API is to have a uniform configuration for a better user experience.
 * </p>
 *
 * @author Maxlego08
 */
public class ZMenuPlugin extends ZPlugin implements fr.maxlego08.menu.api.MenuPlugin {
    /**
     * The oldest server version zMenu loads its dialog support on.
     * <p>
     * Note this is <b>not</b> the same threshold as
     * {@link fr.maxlego08.menu.api.version.ClientVersionManager#DIALOG_MINIMUM_VERSION}
     * (1.21.6), which is the oldest <i>client</i> able to render a dialog. The server gate is
     * deliberately one patch higher; the consequence is that on a 1.21.6 server dialogs are
     * not loaded at all, so neither dialogs nor their fallbacks exist there.
     */
    private static final MinecraftVersion DIALOG_MINIMUM_SERVER_VERSION = MinecraftVersion.parse("1.21.7");
    private static ZMenuPlugin instance;
    private final boolean isMockBukkitServer;
    private final ICommandManager<ZMenuPlugin> commandManagerLib;
    private final StorageManager storageManager;
    private final ButtonService buttonManager;
    private final ZInventoryManager inventoryManager;
    private final TitleAnimationService titleAnimationManager;
    private final ZClientVersionManager clientVersionManager;
    private final CommandManager commandManager;
    private final MessageLoader messageLoader;
    private final DataManager dataManager;
    private final ZClearedInventoryService clearedInventoryService;
    private final ZSettingsService settingsService;
    private Settings zMenuSettings;
    private SettingsEditor settingsEditor;
    private MenuTask hotReloadTimer;
    private boolean warnedHotReloadWithoutPlus;
    private final DupeAlertService dupeAlertService;
    private final PatternManager patternManager;
    private final Enchantments enchantments;
    private final Set<Feature> enabledFeatures = EnumSet.noneOf(Feature.class);
    private final ItemStackService itemStackService = new ZItemStackService(this);
    private final SoundService soundService = new ZSoundService();
    private final ItemComponentService componentsManager;
    private volatile Map<String, Object> globalPlaceholders = Map.of();
    private final ToastHelper toastHelper;
    private final AttributApplier attributApplier;
    private final File configFile;
    private final MenuScheduler scheduler;
    private final BukkitContext context = new BukkitContext.Factory(this, "df00d7dc59087d9e248fe7723489b87b").metrics(dev.faststats.Metrics.Factory::create).create();
    private CustomItemService itemManager = new DisabledItemManager();
    private ZWebsiteManager websiteManager;
    private DialogService dialogManager;
    private CanvasManager canvasManager;
    private BedrockService bedrockManager;
    private CommandMenu commandMenu;
    private DupeManager dupeManager;
    private FontImage fontImage = new EmptyFont();
    private ComponentMeta metaUpdater;
    private PacketManager packetManager;
    private InventoryHotReload inventoryHotReload;
    private final HookContext hookContext = new PluginHookContext();
    private List<PluginHook> pluginHooks;

    public ZMenuPlugin() {
        this(false);
    }

    public ZMenuPlugin(Boolean isMockBukkitServer) {
        this.isMockBukkitServer = isMockBukkitServer != null && isMockBukkitServer;
        try {
            TextService.install(new PaperTextService(this));
        } catch (RuntimeException | LinkageError exception) {
            this.getLogger().log(java.util.logging.Level.WARNING, "Unable to set up MiniMessageFlow's Paper integration, zMenu formats text without it", exception);
        }

        new BukkitLogger(this.getDescription().getFullName());

        this.commandManagerLib = new fr.robie.paperdispatch.manager.CommandManager<>(this);
        this.storageManager = new ZStorageManager(this);
        this.buttonManager = new ZButtonManager(this);
        this.inventoryManager = new ZInventoryManager(this);
        this.titleAnimationManager = new ZTitleAnimationManager(this.inventoryManager.getRegistries());
        this.clientVersionManager = new ZClientVersionManager();
        this.commandManager = new ZCommandManager(this);
        this.messageLoader = new MessageLoader(this);
        this.dataManager = new ZDataManager(this);
        this.clearedInventoryService = new ZClearedInventoryService(this);
        this.settingsService = new ZSettingsService(this, this.inventoryManager.getRegistries());
        this.dupeAlertService = new DupeAlertService(this);
        this.patternManager = new ZPatternManager(this);
        this.enchantments = new ZEnchantments();
        this.componentsManager = new ZComponentsManager(this.inventoryManager.getRegistries());
        this.toastHelper = new ToastManager(this);
        this.attributApplier = new ApplySpigotAttribute();
        this.configFile = new File(this.getDataFolder(), "config.yml");
        this.scheduler = new PaperMenuScheduler(this);
    }

    public static ZMenuPlugin getInstance() {
        return instance;
    }

    @Override
    public void onLoad() {
        try {
            VersionedYamlFile.open(this.configFile, () -> this.getResource("config.yml"), this.getLogger(),
                    VersionedYamlFile.CONFIG_FREE_ROUTES, false, Map.of("1", DupeAlertService::migrateLegacyKeys));
        } catch (Exception exception) {
            this.getLogger().log(Level.SEVERE, "Unable to update config.yml", exception);
        }
        this.runHooks(HookPhase.LOAD);
    }

    private List<PluginHook> getPluginHooks() {
        if (this.pluginHooks == null) {
            List<PluginHook> hooks = new ArrayList<>();
            ClassRegistry<PluginHook, MenuPlugin> registry = ClassRegistry.<PluginHook, MenuPlugin>of(PluginHook.class, hooks::add).tryNoArgsConstructor().errorLogger(Logger::error);
            VersionFilter.scanAndRegister("fr.maxlego08.menu", this, AutoHook.class, registry);
            hooks.sort(Comparator.comparingInt(PluginHook::getPriority));
            this.pluginHooks = hooks;
        }
        return this.pluginHooks;
    }

    private void runHooks(HookPhase phase) {
        for (PluginHook hook : this.getPluginHooks()) {
            if (phase == HookPhase.DISABLE) {
                this.safeDisable(hook.getName(), () -> {
                    if (hook.isAvailable(phase)) hook.run(phase, this.hookContext);
                });
            } else if (!this.getFailedHooks().contains(hook.getName())) {
                this.safeHook(hook.getName(), () -> {
                    if (hook.isAvailable(phase)) hook.run(phase, this.hookContext);
                });
            }
        }
    }

    @Override
    public void onEnable() {

        instance = this;

        if (!this.loadMeta()) {
            return;
        }
        LanguageFiles.migrate(this);
        this.zMenuSettings = this.settingsService.register(this, ZMenuSettings.SCHEMA);
        this.applySettings(this.zMenuSettings.snapshot());
        this.zMenuSettings.listen(update -> this.applySettings(update.after()));
        this.loadFeatures();
        this.websiteManager = new ZWebsiteManager(this); // Create a website manager after loading config.yml, for API URL. Never change the URL, only for dev purposes

        Configuration.HAS_DIALOG_SUPPORT = this.isDialogCapableServer() && Configuration.enableMiniMessageFormat;
        Configuration.HAS_BEDROCK_INVENTORY_SUPPORT = this.hasBedrockSupport();
        OfflinePlayerCache.install(this);

        this.runHooks(HookPhase.ENABLE);

        fr.traqueur.currencies.CurrenciesAPI.init(this);

        this.dupeManager = new PDCDupeManager(this);
        this.enchantments.register();

        this.preEnable();

        this.storageManager.loadDatabase();
        if (!this.isEnabled()) return;
        this.addListener(this.storageManager);


        DefaultMaterialTags.register(this.inventoryManager.getRegistries().writable(Registries.MATERIAL_TAG), this.getName());
        ZRuleLoaderRegistry.registerDefaultLoaders(this);
        this.componentsManager.initializeDefaultComponents(this);

        List<String> files = this.getInventoriesFiles();
        File folder = new File(this.getDataFolder(), "inventories");

        if (!folder.exists()) folder.mkdirs();

        if (Configuration.generateDefaultFile) {
            files.forEach(filePath -> {
                if (!new File(this.getDataFolder(), filePath).exists()) {
                    this.saveResource(filePath, false);
                }
            });
        }

        this.loadGlobalPlaceholders();

        this.menuViewListener = new MenuViewListener(this);
        this.menuOpener = new MenuOpener(this);

        ServicesManager servicesManager = this.getServer().getServicesManager();
        servicesManager.register(TextService.class, TextService.get(), this, ServicePriority.Highest);
        servicesManager.register(MenuService.class, this.inventoryManager, this, ServicePriority.Highest);
        servicesManager.register(ClickItemService.class, this.inventoryManager.getOpenItems(), this, ServicePriority.Highest);
        servicesManager.register(ButtonService.class, this.buttonManager, this, ServicePriority.Highest);
        servicesManager.register(CommandManager.class, this.commandManager, this, ServicePriority.Highest);
        servicesManager.register(WebsiteManager.class, this.websiteManager, this, ServicePriority.Highest);
        servicesManager.register(ClearedInventoryService.class, this.clearedInventoryService, this, ServicePriority.Highest);
        servicesManager.register(SettingsService.class, this.settingsService, this, ServicePriority.Highest);
        servicesManager.register(PatternManager.class, this.patternManager, this, ServicePriority.Highest);
        servicesManager.register(DupeManager.class, this.dupeManager, this, ServicePriority.Highest);
        servicesManager.register(Enchantments.class, this.enchantments, this, ServicePriority.Highest);
        servicesManager.register(TitleAnimationService.class, this.titleAnimationManager, this, ServicePriority.Highest);

        // Order matters: translation plugins are asked first because they rewrite the
        // handshake protocol number Paper reads, which would otherwise report the server
        // version for every translated client.
        this.runHooks(HookPhase.CLIENT_VERSION);
        this.safeHook("Paper client version", () -> this.clientVersionManager.registerProvider(new PaperProtocolClientVersionProvider()));
        this.addListener(this.clientVersionManager);
        servicesManager.register(ClientVersionManager.class, this.clientVersionManager, this, ServicePriority.Highest);

        if (this.isDialogCapableServer()) {
            if (Configuration.enableMiniMessageFormat) {
                boolean loaded = this.safeHook("Dialogs", () -> {
                    Logger.info("Paper server detected, loading Dialogs support");
                    ZDialogManager zDialogManager = new ZDialogManager(this);
                    this.dialogManager = zDialogManager;
                    zDialogManager.enable();
                    this.addListener((ZDialogManager) this.dialogManager);
                    servicesManager.register(DialogService.class, this.dialogManager, this, ServicePriority.Highest);
                });
                if (!loaded) {
                    this.dialogManager = null;
                    Configuration.HAS_DIALOG_SUPPORT = false;
                } else {
                    boolean editorLoaded = this.safeHook("Settings editor", () -> {
                        SettingsEditor editor = new SettingsEditor(this.settingsService, new PaperSettingsView(((ZDialogManager) this.dialogManager).getClicks()),
                                (player, task) -> this.scheduler.runAtEntity(player, scheduled -> task.run()),
                                Permission.ZMENU_RELOAD.getPermission(), player -> player.performCommand("zmenu reload"));
                        editor.setMenuOverrides(setting -> MenuSettingsSupport.countOverrides(this.inventoryManager.getInventories(), setting));
                        this.addListener(new SettingsEditorListener(editor));
                        this.settingsEditor = editor;
                    });
                    if (!editorLoaded) this.settingsEditor = null;
                    boolean canvasLoaded = this.safeHook("Dialog canvases", () -> {
                        ZCanvasManager zCanvasManager = new ZCanvasManager(this, ((ZDialogManager) this.dialogManager).getClicks());
                        this.canvasManager = zCanvasManager;
                        zCanvasManager.enable();
                        servicesManager.register(CanvasManager.class, zCanvasManager, this, ServicePriority.Highest);
                    });
                    if (!canvasLoaded) this.canvasManager = null;
                }
            } else {
                Logger.info("Paper server detected but MiniMessage format is disabled, Dialogs support will not be loaded. Enable MiniMessage format in config.yml to use Dialogs.");
            }
        }

        this.runHooks(HookPhase.LATE_ENABLE);

        this.commandManagerLib.trackCommand(this.commandMenu = new CommandMenu(this));
        this.commandManagerLib.flushRegistrations();

        /* Add Listener */
        this.safeHook("auto listeners", this::registerAutoListeners);
        this.addListener(this.menuViewListener);
        this.addListener(this.clearedInventoryService);
        if (this.isFeatureEnabled(Feature.CUSTOM_ITEMS)) this.addListener(new ItemUpdaterListener(this.itemManager));
        this.addListener(this.inventoryManager);

        this.safeHook("material loaders", this::registerMaterialLoaders);
        this.safeHook("plugin hooks", this::registerHooks);
        this.applyFontImages();

        this.inventoryManager.load();
        this.safeHook("anti-dupe actions", this.dupeAlertService::load);
        this.commandManager.loadCommands();
        this.messageLoader.load();
        this.dataManager.loadPlayers();
        this.itemManager.loadAll();
        this.inventoryManager.getOpenItems().reportCustomItems();

        Bukkit.getOnlinePlayers().forEach(this.inventoryManager.getAnimationManager().getHistory()::load);

        this.inventoryHotReload = new InventoryHotReload(this);
        this.updateHotReload();
        ZMenuSettingsEffects.install(this, this.zMenuSettings);

        this.registerPlaceholders();

        new Metrics(this, 14951);

        File tokenFile = new File(this.getDataFolder(), "token.json");
        if (tokenFile.exists()) tokenFile.delete(); // Delete old token file

        if (this.getConfig().getBoolean("DEV-ONLY-DONT-ENABLE-THIS", false)) {
            this.websiteManager.onEnable();
        }


        new VersionChecker(this, 253).useLastVersion();
        this.context.ready();

        Bukkit.getMessenger().registerOutgoingPluginChannel(this, "BungeeCord");

        this.addListener(new DupeListener(this.dupeManager, this.dupeAlertService));
        this.addListener(new ItemClickListener(List.of(new OnClickSource(this.itemManager), this.inventoryManager.getOpenItems())));
        this.addListener(new OpenItemListener(this.inventoryManager.getOpenItems()));
        this.addListener(this.inventoryManager.getPendingUses());
        this.addListener(new LiveItemTextListener(this.scheduler, this.inventoryManager.getLiveItemText()));

        if (!this.isActive(Plugins.ZMENUPLUS)) {
            Logger.info("");
            Logger.info("Do you like zMenu? You can financially support zMenu and get more functionalities with zMenu+: https://minecraft-inventory-builder.com/resources/4");
            Logger.info("");
        }
        Logger.info("Get 23.5% discount at MineStrator, the top server hosting for Minecraft : https://cashback.groupez.dev/en");
        Logger.info("Don't look for a better offer, it's impossible, it's the only permanent offer that gives you this much discount");


        this.dataManager.loadDefaultValues();

        this.runHooks(HookPhase.POST_ENABLE);

        this.logFailedHooks();

        this.postEnable();
    }

    private void logFailedHooks() {
        List<String> failedHooks = this.getFailedHooks();
        if (failedHooks.isEmpty()) return;

        Logger.info("The following hooks failed and are disabled for this session: " + String.join(", ", failedHooks), Logger.LogType.WARNING);
        Logger.info("zMenu is running normally, but the features provided by those plugins are unavailable.", Logger.LogType.WARNING);
        Logger.info("If you need help, please contact the zMenu support team.", Logger.LogType.WARNING);

        this.clearFailedHooks();
    }

    /**
     * @return true when Floodgate is installed <i>and</i> enabled: Bedrock players and forms go through its API, so Geyser
     * alone is not enough
     */
    private boolean hasBedrockSupport() {
        if (this.isEnable(Plugins.FLOODGATE)) return true;
        if (this.isEnable(Plugins.GEYSER)) {
            Logger.info("Geyser is installed without Floodgate: Bedrock inventories are disabled, install Floodgate to use them.", Logger.LogType.WARNING);
        }
        return false;
    }

    private void registerAutoListeners() {
        int count = new AutoRegistrar(this, this.inventoryManager.getRegistries()).registerZMenu(AutoRegistrar.LISTENER);

        if (Configuration.enableInformationMessage) Logger.info("Registered " + count + " auto listener(s).");
    }

    private boolean hasClass(String className) {
        try {
            Class.forName(className.replace("{}", "."));
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }


    /**
     * Gives the font images of the font plugin found by the hooks to the text engine, which applies them when it
     * compiles text, so every configured text gets them and keeps its source as written. Nothing to do without one.
     */
    private void applyFontImages() {
        FontImage fontImage = this.fontImage;
        TextService.get().flow().preprocessor(fontImage instanceof EmptyFont ? null : fontImage::replace);
    }

    /**
     * Registers all the hooks for the plugins that are present.
     * This method is called at the end of {@link #onEnable()} and it will
     * register all the material loaders for the plugins that are present.
     * This method will be called only once, after the plugin has been enabled.
     */
    private void registerHooks() {
        this.runHooks(HookPhase.REGISTER);

        ClassRegistry<FontImage, MenuPlugin> registry = ClassRegistry.<FontImage, MenuPlugin>of(FontImage.class, fontImage1 -> this.fontImage = fontImage1).tryNoArgsConstructor().errorLogger(Logger::error);

        VersionFilter.scanAndRegister("fr.maxlego08.menu", this, AutoFontImage.class, registry);
    }

    private void registerMaterialLoaders() {
        int count = new AutoRegistrar(this, this.inventoryManager.getRegistries()).registerZMenu(AutoRegistrar.MATERIAL_LOADER);

        if (Configuration.enableInformationMessage) Logger.info("Registered " + count + " auto material loader(s).");
    }

    private List<String> getInventoriesFiles() {
        List<String> files = new ArrayList<>();
        files.add("inventories/basic_inventory.yml");
        files.add("inventories/advanced_inventory.yml");
        files.add("inventories/pro_inventory.yml");
        files.add("inventories/animated_title_inventory.yml");
        files.add("inventories/example_punish.yml");
        files.add("inventories/examples/cookies.yml");
        files.add("inventories/examples/playtimes.yml");
        files.add("inventories/examples/switch.yml");
        files.add("inventories/examples/item_drag.yml");
        files.add("inventories/examples/hidden_inventory.yml");

        files.add("animations/fancy_open.yml");
        files.add("animations/wave_in.yml");
        files.add("animations/pulse.yml");
        files.add("animations/glint.yml");
        files.add("animations/sparkle.yml");
        files.add("animations/heartbeat.yml");

        files.add("commands/commands.yml");
        files.add("commands/punish/punish.yml");

        files.add("patterns/pattern_example.yml");
        files.add("patterns/pattern_cookies.yml");
        files.add("patterns/playtime_reward.yml");

        files.add("actions_patterns/default-actions.yml");

        if (this.isDialogCapableServer()) {
            files.add("dialogs/confirmation-dialog.yml");
            files.add("dialogs/default-dialog.yml");
            files.add("dialogs/multi_action-dialog.yml");
            files.add("dialogs/server_link-dialog.yml");
            files.add("dialogs/dynamic-dialog-example.yml");
            files.add("dialogs/dialog_list-dialog.yml");
        }

        if (this.hasBedrockSupport()) {
            files.add("bedrock/custom-form.yml");
            files.add("bedrock/modal-form.yml");
            files.add("bedrock/simple-form.yml");
            files.add("bedrock/dynamic-bedrock-example.yml");
            files.add("bedrock/dynamic-simple-bedrock-example.yml");
        }

        if (this.isFeatureEnabled(Feature.CUSTOM_ITEMS)) files.add("items/default-items.yml");

        return files;
    }

    private void applySettings(SettingsView values) {
        Configuration.apply(values);
        this.settingsService.setSensitiveInGame(values.get(ZMenuSettings.ALLOW_SENSITIVE_IN_GAME));
        this.settingsService.texts().language(LanguageFiles.code(values.get(ZMenuSettings.LANGUAGE)));
    }

    /**
     * Reads {@code config.yml} again: Bukkit's copy for the services that read it, and zMenu's settings.
     */
    public void reloadSettings() {
        this.reloadConfig();
        this.applySettings(this.zMenuSettings.reload().snapshot());
        this.settingsService.reloadTexts();
    }

    /**
     * Starts or stops the inventory hot reload as {@code hot-reload.enable} says, with its two-second check, which
     * also restarts a watcher that stopped. Called at startup, on reload and when the setting changes.
     */
    public void updateHotReload() {
        if (this.inventoryHotReload == null || this.isMockBukkitServer) return;
        if (Configuration.enableHotReload && !this.isActive(Plugins.ZMENUPLUS)) {
            if (!this.warnedHotReloadWithoutPlus) this.getLogger().warning("zMenuPlus is not active, hot-reload will not be enabled");
            this.warnedHotReloadWithoutPlus = true;
            return;
        }
        this.warnedHotReloadWithoutPlus = false;
        this.inventoryHotReload.update();
        if (Configuration.enableHotReload && this.hotReloadTimer == null) {
            this.hotReloadTimer = this.scheduler.runTimer(this.inventoryHotReload::update, 2, 2, TimeUnit.SECONDS);
        }
    }

    /**
     * @return the in-game settings editor, or null on a server without dialogs
     */
    public SettingsEditor getSettingsEditor() {
        return this.settingsEditor;
    }

    /**
     * @return the settings of zMenu's {@code config.yml}
     */
    public Settings getZMenuSettings() {
        return this.zMenuSettings;
    }

    private void loadFeatures() {
        for (Feature feature : Feature.values()) {
            if (Configuration.isEnabled(feature)) this.enabledFeatures.add(feature);
        }
        if (this.isFeatureEnabled(Feature.CUSTOM_ITEMS)) this.itemManager = new ZItemManager(this);
        if (Configuration.enableInformationMessage) {
            for (Feature feature : Feature.values()) {
                if (!this.isFeatureEnabled(feature)) Logger.info("Feature " + feature.getPath() + " is disabled in config.yml.");
            }
        }
    }

    /**
     * Logs a warning for every feature whose state in {@code config.yml} no longer matches the state
     * zMenu started with, since features only change on restart.
     */
    public void warnChangedFeatures() {
        for (Feature feature : Feature.values()) {
            if (Configuration.isEnabled(feature) != this.isFeatureEnabled(feature)) {
                Logger.info("Feature " + feature.getPath() + " was " + (Configuration.isEnabled(feature) ? "enabled" : "disabled") + " in config.yml, restart the server to apply it.", Logger.LogType.WARNING);
            }
        }
    }

    @Override
    public boolean isFeatureEnabled(@NotNull Feature feature) {
        return this.enabledFeatures.contains(feature);
    }

    @Override
    public void onDisable() {


        this.safeDisable("metrics", this.context::shutdown);

        this.runHooks(HookPhase.DISABLE);

        this.preDisable();

        this.safeDisable("player inventories", () -> this.clearedInventoryService.leaveAll(LeaveReason.SHUTDOWN));
        this.safeDisable("uses of the items", () -> this.inventoryManager.getPendingUses().giveBackAll());
        if (this.menuViewListener != null) this.safeDisable("inventories", this.menuViewListener::close);

        if (this.inventoryHotReload != null) this.inventoryHotReload.stop();

        if (this.storageManager != null) this.safeDisable("storage", this.storageManager::flush);
        if (this.storageManager instanceof ZStorageManager zStorageManager) this.safeDisable("storage writer", zStorageManager::close);

        this.safeDisable("file cache", YamlFileCache::clearCache);
        this.safeDisable("api offline player cache", fr.maxlego08.menu.common.utils.cache.OfflinePlayerCache::clearCache);

        if (this.websiteManager != null) this.safeDisable("website manager", this.websiteManager::onDisable);

        this.safeDisable("offline player cache", () -> OfflinePlayerCache.uninstall(this));

        this.safeDisable("item manager", this.itemManager::unloadListeners);

        this.safeDisable("services", () -> this.getServer().getServicesManager().unregisterAll(this));

        this.postDisable();
    }

    /**
     * Whether this server can run the Paper Dialog API at all: right platform, new enough,
     * and the Paper dialog classes actually present.
     *
     * @return true if dialog support can be loaded
     */
    private boolean isDialogCapableServer() {
        return MinecraftVersion.getCurrentVersion().isAtLeast(DIALOG_MINIMUM_SERVER_VERSION)
                && this.hasClass("io{}papermc{}paper{}registry{}data{}dialog{}action{}DialogAction");
    }

    /**
     * Returns the class that will manage the loading of the buttons
     *
     * @return {@link ButtonService}
     */
    public ButtonService getButtonManager() {
        return this.buttonManager;
    }

    /**
     * Return the class that will manage the inventories
     *
     * @return the inventoryManager
     */
    public ZInventoryManager getInventoryManager() {
        return this.inventoryManager;
    }

    /**
     * Returns the class that will load the message file
     *
     * @return the messageLoader
     */
    public MessageLoader getMessageLoader() {
        return this.messageLoader;
    }

    /**
     * Returns the class that will manager the commands
     *
     * @return the commandManager
     */
    public CommandManager getCommandManager() {
        return this.commandManager;
    }

    /**
     * Returns the paper-dispatch manager that registers {@code /zm} and the YAML commands with Brigadier
     *
     * @return the paper-dispatch command manager
     */
    public ICommandManager<ZMenuPlugin> getCommandDispatchManager() {
        return this.commandManagerLib;
    }

    /**
     * Returns the class that will manager the dialogs
     *
     * @return the DialogManager
     */
    @Override
    public DialogService getDialogManager() {
        return this.dialogManager;
    }

    @Override
    public CanvasManager getCanvasManager() {
        return this.canvasManager;
    }

    @Override
    public CustomItemService getItemManager() {
        return this.itemManager;
    }

    @Override
    public @NotNull ClickItemService getClickItemService() {
        return this.inventoryManager.getOpenItems();
    }

    @Override
    public AttributApplier getAttributApplier() {
        return this.attributApplier;
    }

    @Override
    public TitleAnimationService getTitleAnimationManager() {
        return this.titleAnimationManager;
    }

    @Override
    public ItemComponentService getComponentsManager() {
        return this.componentsManager;
    }

    /**
     * Returns the class that will manager the bedrock inventory
     *
     * @return the BedrockManager
     */
    @Override
    public BedrockService getBedrockManager() {
        return this.bedrockManager;
    }

    @Override
    public ClientVersionManager getClientVersionManager() {
        return this.clientVersionManager;
    }

    @Override
    public String[] getClickRequirementKeys() {
        return new String[]{"click_requirement.", "click-requirement.", "click_requirements.", "click-requirements.", "clicks_requirement.", "clicks-requirement.", "clicks_requirements.", "clicks-requirements."};
    }

    @Override
    public @NotNull AutoRegistration registerAutoClasses(@NotNull Plugin addon) {
        return new AutoRegistrar(this, this.inventoryManager.getRegistries()).registerAddon(addon);
    }

    @Override
    public void registerAddon(@NotNull Plugin addon, @NotNull Consumer<RegistrationContext> callback) {
        this.inventoryManager.getAddonRegistrations().register(addon, callback);
    }

    @Override
    public StorageManager getStorageManager() {
        return this.storageManager;
    }

    @Override
    public ZVariableService getVariableService() {
        return ((ZStorageManager) this.storageManager).getVariableService();
    }

    @Override
    public boolean isFolia() {
        return this.scheduler.isFolia();
    }

    @Override
    public void registerPlaceholder(String startWith, BiFunction<OfflinePlayer, String, String> biConsumer) {
        ZMenuPlaceholder placeholder = ZMenuPlaceholder.prefix(startWith).text(context -> biConsumer.apply(context.player(), context.argument()));
        WritableRegistry<ZMenuPlaceholder> registry = this.inventoryManager.getRegistries().writable(Registries.PLACEHOLDER);
        synchronized (registry) {
            if (!registry.contains(placeholder.key())) registry.register(this, placeholder);
        }
    }

    /**
     * Registers zMenu's own {@code %zmenu_…%} placeholders in {@link Registries#PLACEHOLDER}; the canvas ones are
     * registered by the canvas manager.
     */
    private void registerPlaceholders() {
        List<ZMenuPlaceholder> placeholders = new ArrayList<>(new MenuPlaceholders().create(this));
        placeholders.add(new ItemPlaceholders().create(this));
        placeholders.addAll(((ZDataManager) this.dataManager).placeholders());
        placeholders.add(ZMenuPlaceholder.prefix("argument_")
                .plain(context -> context.player() == null ? null : this.commandManager.getPlayerArgument(context.player().getUniqueId(), context.argument()).orElse(null)));
        placeholders.add(ZMenuPlaceholder.prefix(OpenData.PLACEHOLDER_PREFIX).withoutPlayer("")
                .plain(context -> this.inventoryManager.findSession(context.player().getUniqueId()).map(session -> session.data().value(context.argument())).orElse("")));

        WritableRegistry<ZMenuPlaceholder> registry = this.inventoryManager.getRegistries().writable(Registries.PLACEHOLDER);
        for (ZMenuPlaceholder placeholder : placeholders) {
            registry.register(this, placeholder);
        }
    }

    @Override
    public ItemStackService getItemStackService() {
        return this.itemStackService;
    }

    @Override
    public SoundService getSoundService() {
        return this.soundService;
    }

    @Override
    public @NotNull Optional<YamlConfiguration> readYamlFile(@NotNull Path path) {
        return YamlFileCache.getYamlConfiguration(path);
    }

    @Override
    public Optional<PacketManager> getPacketManager() {
        if (this.packetManager == null || !this.packetManager.isReady()) return Optional.empty();
        return Optional.of(this.packetManager);
    }

    /**
     * Returns the class that will manage the website
     *
     * @return the websiteManager
     */
    public WebsiteManager getWebsiteManager() {
        return this.websiteManager;
    }

    /**
     * Returns the class that watches the inventories folder to reload modified inventories
     *
     * @return the inventoryHotReload
     */
    public InventoryHotReload getInventoryHotReload() {
        return this.inventoryHotReload;
    }

    /**
     * Returns the main command
     *
     * @return the commandMenu
     */
    public CommandMenu getCommandMenu() {
        return this.commandMenu;
    }

    public DataManager getDataManager() {
        return this.dataManager;
    }

    @Override
    public MenuScheduler getScheduler() {
        return this.scheduler;
    }

    @Override
    public ClearedInventoryService getClearedInventoryService() {
        return this.clearedInventoryService;
    }

    @Override
    public SettingsService getSettingsService() {
        return this.settingsService;
    }

    /**
     * @return the service running {@code anti-dupe-actions}
     */
    public DupeAlertService getDupeAlertService() {
        return this.dupeAlertService;
    }

    @Override
    public PatternManager getPatternManager() {
        return this.patternManager;
    }

    @Override
    public DupeManager getDupeManager() {
        return this.dupeManager;
    }

    @Override
    public Enchantments getEnchantments() {
        return this.enchantments;
    }

    @Override
    public MetaUpdater getMetaUpdater() {
        return this.metaUpdater;
    }

    @Override
    public FontImage getFontImage() {
        return this.fontImage;
    }

    @Override
    public Map<String, Object> getGlobalPlaceholders() {
        return this.globalPlaceholders;
    }

    @Override
    public boolean isMockBukkitServer() {
        return this.isMockBukkitServer;
    }

    public void loadGlobalPlaceholders() {

        this.globalPlaceholders = Map.of();
        File file = new File(this.getDataFolder(), "global-placeholders.yml");
        YamlDocument configuration;
        try {
            configuration = VersionedYamlFile.open(file, () -> this.getResource("global-placeholders.yml"), this.getLogger(), Set.of(), true, Map.of());
        } catch (Exception exception) {
            this.getLogger().log(Level.SEVERE, "Unable to load global-placeholders.yml", exception);
            return;
        }
        Map<String, Object> placeholders = new HashMap<>();
        configuration.getRoutesAsStrings(false).stream()
                .filter(key -> !key.equals(VersionedYamlFile.VERSION_ROUTE))
                .forEach(key -> placeholders.put(key, configuration.get(key)));
        this.globalPlaceholders = Collections.unmodifiableMap(placeholders);
    }

    @Override
    public <T> T getProvider(Class<T> classPath) {
        RegisteredServiceProvider<T> provider = this.getServer().getServicesManager().getRegistration(classPath);
        if (provider == null) {
            Logger.info("Unable to retrieve the provider " + classPath);
            return null;
        }
        return provider.getProvider();
    }

    @Override
    public String parse(Player player, String string) {
        return PlaceholderParser.parse(player, string);
    }

    @Override
    public String parse(OfflinePlayer offlinePlayer, String string) {
        return PlaceholderParser.parse(offlinePlayer, string);
    }

    @Override
    public List<String> parse(Player player, List<String> strings) {
        return PlaceholderParser.parse(player, strings);
    }

    @Override
    public List<String> parse(OfflinePlayer offlinePlayer, List<String> strings) {
        return PlaceholderParser.parse(offlinePlayer, strings);
    }

    /**
     * Creates the {@link ComponentMeta} used to format items, messages and titles.
     *
     * @return {@code false} if the formatter could not be created, in which case the plugin is disabled.
     */
    private boolean loadMeta() {
        try {
            ComponentMeta componentMeta = new ComponentMeta(this);
            this.metaUpdater = componentMeta;
            new ComponentLogger(this.getDescription().getFullName(), componentMeta);
            new ComponentItemStackPlatformHelper(componentMeta);
            return true;
        } catch (Exception exception) {
            Logger.error("Unable to initialize the MiniMessage formatter, zMenu will be disabled.", exception);
            this.getServer().getPluginManager().disablePlugin(this);
            return false;
        }
    }

    @Override
    public ToastHelper getToastHelper() {
        return this.toastHelper;
    }

    public File getConfigFile() {
        return this.configFile;
    }

    private final class PluginHookContext implements HookContext {

        @Override
        public @NotNull MenuPlugin getPlugin() {
            return ZMenuPlugin.this;
        }

        @Override
        public void setPacketManager(@Nullable PacketManager packetManager) {
            ZMenuPlugin.this.packetManager = packetManager;
        }

        @Override
        public void setBedrockManager(@Nullable BedrockService bedrockManager) {
            ZMenuPlugin.this.bedrockManager = bedrockManager;
        }

        @Override
        public void registerClientVersionProvider(@NotNull ClientVersionProvider provider) {
            ZMenuPlugin.this.clientVersionManager.registerProvider(provider);
        }

        @Override
        public void addListener(@NotNull Listener listener) {
            ZMenuPlugin.this.addListener(listener);
        }

        @Override
        public <T> void registerService(@NotNull Class<T> serviceClass, @NotNull T service) {
            ZMenuPlugin.this.getServer().getServicesManager().register(serviceClass, service, ZMenuPlugin.this, ServicePriority.Highest);
        }

        @Override
        public void registerViewFactory(@NotNull ViewFactory factory) {
            ZMenuPlugin.this.inventoryManager.getRegistries().writable(CoreRegistries.VIEW_FACTORY).registerOrReplace(ZMenuPlugin.this, factory);
        }
    }
}
