package fr.maxlego08.menu.api.configuration;

import fr.maxlego08.menu.api.enums.PerformanceFilterMode;
import fr.maxlego08.menu.api.menu.option.OpGrantMethod;
import fr.maxlego08.menu.api.settings.ApplyMode;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingCategory;
import fr.maxlego08.menu.api.settings.SettingsSchema;
import org.bukkit.event.inventory.ClickType;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The options of zMenu's {@code config.yml}, declared once. Read them typed with
 * {@code plugin.getSettingsService().get(plugin, "zmenu")}; {@link Configuration}'s static fields are kept in sync with
 * them for the code that reads those.
 * <p>
 * Only the options of zMenu's own engine are here: the storage, multi-server, anti-dupe actions and dialog canvas
 * sections are read by their own services, except {@link #DIALOG_CANVAS_WIDTH_MARKER_ALPHA}.
 *
 * @since 1.2.0.0
 */
public final class ZMenuSettings {

    /**
     * Category of the {@link Feature} toggles, read when the server starts.
     */
    public static final SettingCategory FEATURES = SettingCategory.builder("features").label("<gold>Features")
            .description("<gray>Turn off the parts of zMenu you do not use. Read when the server starts.").build();
    /**
     * Category of the general options: language, console messages, default files.
     */
    public static final SettingCategory GENERAL = SettingCategory.of("general", "<gold>General");
    /**
     * Category of the debug and logging options.
     */
    public static final SettingCategory DEBUG_LOGS = SettingCategory.of("debug", "<gold>Debug & logs");
    /**
     * Category of the player data storage options.
     */
    public static final SettingCategory STORAGE = SettingCategory.of("storage", "<gold>Storage");
    /**
     * Category of the options about loading, opening and animating menus.
     */
    public static final SettingCategory MENUS = SettingCategory.of("menus", "<gold>Menus");
    /**
     * Category of the click handling options.
     */
    public static final SettingCategory CLICKS = SettingCategory.of("clicks", "<gold>Clicks");
    /**
     * Category of the security and anti-dupe options.
     */
    public static final SettingCategory SECURITY = SettingCategory.of("security", "<gold>Security & anti-dupe");
    /**
     * Category of the performance and cache options.
     */
    public static final SettingCategory PERFORMANCE = SettingCategory.of("performance", "<gold>Performance & caches");
    /**
     * Category of the dialog options.
     */
    public static final SettingCategory DIALOGS = SettingCategory.of("dialogs", "<gold>Dialogs");
    /**
     * Category of the website ({@code /zm download}, live-sync) options.
     */
    public static final SettingCategory WEBSITE = SettingCategory.of("website", "<gold>Website");

    /**
     * One setting per {@link Feature}, at {@code features.<path>}, applied at restart.
     */
    public static final Map<Feature, Setting<Boolean>> FEATURE_SETTINGS = features();

    /**
     * {@code language}: code of the language of zMenu's messages, read from the {@code lang} folder; default {@code en}.
     */
    public static final Setting<String> LANGUAGE = Setting.text("language").category(GENERAL).defaultValue("en")
            .matches("(?i)[a-z]{2,3}([_-][a-z0-9]{2,8})?", "a language code such as en or fr").label("Language")
            .description("<gray>Language of zMenu's messages and of <white>/zm settings</white>, read from the <white>lang</white> folder. zMenu has en and fr; another code starts as a copy of the English files, to translate.")
            .build();
    /**
     * {@code enable-information-message}: report loaded inventories and commands in the console.
     */
    public static final Setting<Boolean> INFORMATION_MESSAGE =Setting.bool("enable-information-message").category(GENERAL).defaultValue(true)
            .label("Information messages").description("<gray>Show in the console when an inventory or a command is loaded.").build();
    /**
     * {@code skip-update-check}: do not check for a new version at startup; applied at restart.
     */
    public static final Setting<Boolean> SKIP_UPDATE_CHECK = Setting.bool("skip-update-check").category(GENERAL).defaultValue(false)
            .label("Skip update check").apply(ApplyMode.RESTART).build();
    /**
     * {@code generate-default-file}: create the default inventories, commands and patterns when missing; applied at restart.
     */
    public static final Setting<Boolean> GENERATE_DEFAULT_FILE = Setting.bool("generate-default-file").category(GENERAL).defaultValue(true)
            .label("Generate default files").description("<gray>Create the default inventories, commands and patterns when they do not exist.")
            .apply(ApplyMode.RESTART).build();
    /**
     * {@code enable-mini-message-format}: enables dialogs (Paper 1.21.7+), MiniMessage itself is always on; applied at restart.
     */
    public static final Setting<Boolean> MINI_MESSAGE_FORMAT = Setting.bool("enable-mini-message-format").category(GENERAL).defaultValue(true)
            .label("Dialogs support").description("<gray>Enables dialogs (Paper 1.21.7+). MiniMessage itself is always on.")
            .apply(ApplyMode.RESTART).build();

    /**
     * {@code enable-debug}: log the errors that are normally hidden.
     */
    public static final Setting<Boolean> DEBUG = Setting.bool("enable-debug").category(DEBUG_LOGS).defaultValue(false)
            .label("Debug").description("<gray>Show the errors that are normally hidden.").build();
    /**
     * {@code enable-debug-time}: log timing debug messages.
     */
    public static final Setting<Boolean> DEBUG_TIME = Setting.bool("enable-debug-time").category(DEBUG_LOGS).defaultValue(false)
            .label("Debug time").build();
    /**
     * {@code enable-performance-debug}: log how long each step of opening an inventory takes.
     */
    public static final Setting<Boolean> PERFORMANCE_DEBUG = Setting.bool("enable-performance-debug").category(DEBUG_LOGS).defaultValue(false)
            .label("Performance debug").description("<gray>Log how long each step of opening an inventory takes.").build();
    /**
     * {@code performance-debug.threshold-ms}: shortest operation logged by the performance debug, in milliseconds; 0 logs all.
     */
    public static final Setting<Long> PERFORMANCE_THRESHOLD = Setting.longNumber("performance-debug.threshold-ms").category(DEBUG_LOGS).defaultValue(10L)
            .min(0L).label("Performance threshold (ms)").description("<gray>Shortest operation logged; 0 logs every one.")
            .visibleIf(values -> values.get(ZMenuSettings.PERFORMANCE_DEBUG)).build();
    /**
     * {@code performance-debug.filter.mode}: how {@link #PERFORMANCE_FILTER_OPERATIONS} filters the performance debug.
     */
    public static final Setting<PerformanceFilterMode> PERFORMANCE_FILTER_MODE = Setting.enumeration("performance-debug.filter.mode", PerformanceFilterMode.class)
            .category(DEBUG_LOGS).defaultValue(PerformanceFilterMode.DISABLED).label("Performance filter")
            .visibleIf(values -> values.get(ZMenuSettings.PERFORMANCE_DEBUG)).build();
    /**
     * {@code performance-debug.filter.operations}: operation names filtered by {@link #PERFORMANCE_FILTER_MODE}, wildcards allowed.
     */
    public static final Setting<List<String>> PERFORMANCE_FILTER_OPERATIONS = Setting.textList("performance-debug.filter.operations").category(DEBUG_LOGS)
            .defaultValue(List.of()).label("Performance filter operations").description("<gray>Wildcards allowed: <white>buildButton.*")
            .visibleIf(values -> values.get(ZMenuSettings.PERFORMANCE_DEBUG)).build();
    /**
     * {@code enable-log-storage-file}: log the saves of the file storage.
     */
    public static final Setting<Boolean> LOG_STORAGE_FILE = Setting.bool("enable-log-storage-file").category(DEBUG_LOGS).defaultValue(false)
            .label("Log file saves").build();
    /**
     * {@code click-error-log-cooldown-seconds}: seconds before the same failing button is logged again; 0 logs every time.
     */
    public static final Setting<Long> CLICK_ERROR_LOG_COOLDOWN = Setting.longNumber("click-error-log-cooldown-seconds").category(DEBUG_LOGS).defaultValue(30L)
            .min(0L).label("Failing button log cooldown (s)").description("<gray>Wait before logging the same failing button again; 0 logs every time.").build();

    /**
     * {@code flush-storage-on-quit}: save a player's data when the player quits.
     */
    public static final Setting<Boolean> FLUSH_STORAGE_ON_QUIT = Setting.bool("flush-storage-on-quit").category(STORAGE).defaultValue(true)
            .label("Save player data on quit").build();
    /**
     * {@code seconds-save-player-data}: not used.
     */
    public static final Setting<Integer> SECONDS_SAVE_PLAYER_DATA = Setting.integer("seconds-save-player-data").category(STORAGE).defaultValue(600)
            .min(0).label("Seconds save player data").description("<gray>Not used.").build();
    /**
     * {@code seconds-save-player-inventories}: not used.
     */
    public static final Setting<Integer> SECONDS_SAVE_PLAYER_INVENTORIES = Setting.integer("seconds-save-player-inventories").category(STORAGE).defaultValue(600)
            .min(0).label("Seconds save player inventories").description("<gray>Not used.").build();
    /**
     * {@code enable-player-open-inventory-logs}: save in the database the inventories players open.
     */
    public static final Setting<Boolean> PLAYER_OPEN_INVENTORY_LOGS = Setting.bool("enable-player-open-inventory-logs").category(STORAGE).defaultValue(true)
            .label("Log opened inventories").description("<gray>Save in the database the inventories players open.").build();

    /**
     * {@code main-menu}: name of the menu opened when no specific menu is given, empty for no main menu.
     */
    public static final Setting<String> MAIN_MENU = Setting.text("main-menu").category(MENUS).defaultValue("basic_inventory")
            .label("Main menu").description("<gray>Opened when no specific menu is given. Empty for none.").build();
    /**
     * {@code use-swap-item-off-hand-key-to-open-main-menu}: the swap-offhand key opens {@link #MAIN_MENU}.
     */
    public static final Setting<Boolean> SWAP_KEY_OPENS_MAIN_MENU = Setting.bool("use-swap-item-off-hand-key-to-open-main-menu").category(MENUS).defaultValue(false)
            .label("Swap key opens the main menu").build();
    /**
     * {@code use-swap-item-off-hand-key-to-open-main-menu-needs-shift}: the swap-offhand key opens the main menu only while sneaking.
     */
    public static final Setting<Boolean> SWAP_KEY_NEEDS_SHIFT = Setting.bool("use-swap-item-off-hand-key-to-open-main-menu-needs-shift").category(MENUS).defaultValue(false)
            .label("Swap key needs shift").visibleIf(values -> values.get(ZMenuSettings.SWAP_KEY_OPENS_MAIN_MENU)).build();
    /**
     * {@code specify-path-menus}: paths of menus loaded in addition to the {@code inventories} folder; applied at reload.
     */
    public static final Setting<List<String>> SPECIFY_PATH_MENUS = Setting.textList("specify-path-menus").category(MENUS).defaultValue(List.of())
            .label("Extra menu files").description("<gray>Paths of menus to load in addition to the inventories folder.").apply(ApplyMode.RELOAD).build();
    /**
     * {@code enable-inventory-paths}: name the menus of sub folders by their relative path; applied at reload.
     */
    public static final Setting<Boolean> INVENTORY_PATHS = Setting.bool("enable-inventory-paths").category(MENUS).defaultValue(false)
            .label("Menus by path").description("<gray>Name menus of sub folders by their relative path.").apply(ApplyMode.RELOAD).build();
    /**
     * {@code enable-open-message}: default of {@code /zm open}'s message argument.
     */
    public static final Setting<Boolean> OPEN_MESSAGE = Setting.bool("enable-open-message").category(MENUS).defaultValue(true)
            .label("Open message").description("<gray>Default of <white>/zm open</white>'s message argument.").build();
    /**
     * {@code skip-close-actions-on-inventory-switch}: action types not run as close actions when the player switches menu;
     * a menu can override it.
     */
    public static final Setting<List<String>> SKIP_CLOSE_ACTIONS = Setting.textList("skip-close-actions-on-inventory-switch").category(MENUS)
            .defaultValue(List.of("inventory", "inv", "back")).label("Skip close actions on switch")
            .description("<gray>Action types not run as close actions when the player switches to another menu.").menuOverridable().build();
    /**
     * {@code max-animation-duration}: longest opening or closing animation, in milliseconds, before it is reported in the console.
     */
    public static final Setting<Integer> MAX_ANIMATION_DURATION = Setting.integer("max-animation-duration").category(MENUS).defaultValue(10000)
            .min(0).label("Longest animation (ms)").description("<gray>A longer opening or closing animation is reported in the console.").build();
    /**
     * {@code shared-idle-timer-threshold}: number of idle buttons from which a menu drives them from one task.
     */
    public static final Setting<Integer> SHARED_IDLE_TIMER_THRESHOLD = Setting.integer("shared-idle-timer-threshold").category(MENUS).defaultValue(8)
            .min(0).label("Idle buttons sharing one timer").description("<gray>From how many idle buttons a menu drives them from one task.").build();
    /**
     * {@code hot-reload.enable}: reload a menu when its file changes (needs zMenu+).
     */
    public static final Setting<Boolean> HOT_RELOAD = Setting.bool("hot-reload").path("hot-reload.enable").category(MENUS).defaultValue(false)
            .label("Hot reload").description("<gray>Reload a menu when its file changes (needs zMenu+).").build();
    /**
     * {@code hot-reload.delay-milliseconds}: delay before a changed file is reloaded.
     */
    public static final Setting<Duration> HOT_RELOAD_DELAY = Setting.duration("hot-reload.delay-milliseconds", ChronoUnit.MILLIS).category(MENUS)
            .defaultValue(Duration.ofMillis(500)).min(Duration.ZERO).label("Hot reload delay")
            .visibleIf(values -> values.get(ZMenuSettings.HOT_RELOAD)).build();
    /**
     * {@code enable-toast}: run the {@code toast} actions of menus; a menu can override it.
     */
    public static final Setting<Boolean> TOAST = Setting.bool("enable-toast").category(MENUS).defaultValue(true)
            .label("Toast action").description("<gray>Run the <white>toast</white> actions of menus.").menuOverridable().build();

    /**
     * {@code enforce-click-types}: refuse clicks whose type is not in {@link #ALL_CLICKS_TYPE}; a menu can override it.
     */
    public static final Setting<Boolean> ENFORCE_CLICK_TYPES = Setting.bool("enforce-click-types").category(CLICKS).defaultValue(true)
            .label("Enforce click types").description("<red>Keep this on:</red> <gray>off, exotic clicks run buttons without their requirements.").menuOverridable().build();
    /**
     * {@code all-clicks-type}: click types that run buttons, and the default of requirements; applied at reload.
     */
    public static final Setting<List<ClickType>> ALL_CLICKS_TYPE = Setting.enumList("all-clicks-type", ClickType.class).category(CLICKS)
            .defaultValue(List.of(ClickType.MIDDLE, ClickType.RIGHT, ClickType.LEFT, ClickType.SHIFT_RIGHT, ClickType.SHIFT_LEFT))
            .label("Click types").description("<gray>Click types that run buttons, and the default of requirements.").apply(ApplyMode.RELOAD).menuOverridable().build();
    /**
     * {@code disable-double-click-event}: ignore double clicks in menus.
     */
    public static final Setting<Boolean> DISABLE_DOUBLE_CLICK = Setting.bool("disable-double-click-event").category(CLICKS).defaultValue(true)
            .label("Ignore double clicks").menuOverridable().build();
    /**
     * {@code enable-cooldown-click}: rate limit clicks in menus.
     */
    public static final Setting<Boolean> COOLDOWN_CLICK = Setting.bool("enable-cooldown-click").category(CLICKS).defaultValue(true)
            .label("Click cooldown").menuOverridable().build();
    /**
     * {@code cooldown-click-milliseconds}: minimum delay between two clicks, in milliseconds.
     */
    public static final Setting<Long> COOLDOWN_CLICK_MILLISECONDS = Setting.longNumber("cooldown-click-milliseconds").category(CLICKS).defaultValue(250L)
            .min(0L).label("Click cooldown (ms)").description("<gray>Below ~150, scripted clients can buy twice before the economy commits.")
            .visibleIf(values -> values.get(ZMenuSettings.COOLDOWN_CLICK)).menuOverridable().build();
    /**
     * {@code enable-packet-event-click-limiter}: limit click packets before they reach the server tick (needs PacketEvents).
     */
    public static final Setting<Boolean> PACKET_CLICK_LIMITER = Setting.bool("enable-packet-event-click-limiter").category(CLICKS).defaultValue(false)
            .label("Packet click limiter").description("<gray>Limit click packets before they reach the server tick (needs PacketEvents).").menuOverridable().build();
    /**
     * {@code packet-event-click-limiter-milliseconds}: minimum delay between two click packets, in milliseconds.
     */
    public static final Setting<Long> PACKET_CLICK_LIMITER_MILLISECONDS = Setting.longNumber("packet-event-click-limiter-milliseconds").category(CLICKS)
            .defaultValue(150L).min(0L).label("Packet click limiter (ms)")
            .visibleIf(values -> values.get(ZMenuSettings.PACKET_CLICK_LIMITER)).menuOverridable().build();

    /**
     * {@code enable-anti-dupe}: mark menu items so a copy taken out of a menu is removed; applies to menus opened afterwards.
     */
    public static final Setting<Boolean> ANTI_DUPE = Setting.bool("enable-anti-dupe").category(SECURITY).defaultValue(true)
            .label("Anti-dupe").description("<gray>Mark menu items so a copy taken out of a menu is removed. Applies to the menus opened after the change.").build();
    /**
     * {@code anti-dupe-actions-cooldown}: seconds between two runs of the anti-dupe actions for the same player.
     */
    public static final Setting<Integer> ANTI_DUPE_ACTIONS_COOLDOWN = Setting.integer("anti-dupe-actions-cooldown").category(SECURITY).defaultValue(10)
            .min(0).label("Anti-dupe actions cooldown (s)").build();
    /**
     * {@code close-on-move}: close the menu when the player walks away (ghost GUI protection).
     */
    public static final Setting<Boolean> CLOSE_ON_MOVE = Setting.bool("close-on-move").category(SECURITY).defaultValue(true)
            .label("Close on move").description("<gray>Close the menu when the player walks away (ghost GUI protection).").menuOverridable().build();
    /**
     * {@code max-move-distance}: distance in blocks the player may move before {@link #CLOSE_ON_MOVE} closes the menu.
     */
    public static final Setting<Double> MAX_MOVE_DISTANCE = Setting.decimal("max-move-distance").category(SECURITY).defaultValue(2.0)
            .min(0.0).label("Max move distance").visibleIf(values -> values.get(ZMenuSettings.CLOSE_ON_MOVE)).menuOverridable().build();
    /**
     * {@code close-on-damage}: close the menu when the player takes damage.
     */
    public static final Setting<Boolean> CLOSE_ON_DAMAGE = Setting.bool("close-on-damage").category(SECURITY).defaultValue(true)
            .label("Close on damage").menuOverridable().build();
    /**
     * {@code enable-player-command-in-chat}: send player commands through the chat, for fake commands not registered on the server.
     */
    public static final Setting<Boolean> PLAYER_COMMAND_IN_CHAT = Setting.bool("enable-player-command-in-chat").category(SECURITY).defaultValue(false)
            .label("Player commands through the chat").description("<gray>For fake commands not registered on the server.").build();
    /**
     * {@code enable-player-commands-as-op-action}: let buttons run player commands with every permission; sensitive, applied at restart.
     */
    public static final Setting<Boolean> PLAYER_COMMANDS_AS_OP = Setting.bool("enable-player-commands-as-op-action").category(SECURITY).defaultValue(false)
            .label("Player commands as OP").description("<red>Lets buttons run player commands with every permission.")
            .sensitive().apply(ApplyMode.RESTART).build();
    /**
     * {@code op-grant-method}: how operator rights are granted to player commands run as OP; sensitive.
     */
    public static final Setting<OpGrantMethod> OP_GRANT_METHOD = Setting.enumeration("op-grant-method", OpGrantMethod.class).category(SECURITY)
            .defaultValue(OpGrantMethod.ATTACHMENT).label("OP grant method").sensitive()
            .visibleIf(values -> values.get(ZMenuSettings.PLAYER_COMMANDS_AS_OP)).build();
    /**
     * {@code settings.allow-sensitive-in-game}: let players with the permission change the sensitive settings in game; sensitive.
     */
    public static final Setting<Boolean> ALLOW_SENSITIVE_IN_GAME = Setting.bool("settings.allow-sensitive-in-game").category(SECURITY).defaultValue(false)
            .label("Sensitive settings in game").description("<gray>Let players with the permission change the sensitive settings in game.")
            .sensitive().build();

    /**
     * {@code enable-cache-item-stack}: build the items that never change once, instead of at each opening.
     */
    public static final Setting<Boolean> CACHE_ITEM_STACK = Setting.bool("enable-cache-item-stack").category(PERFORMANCE).defaultValue(true)
            .label("Cache items").description("<gray>Build the items that never change once, instead of at each opening.").build();
    /**
     * {@code component-cache.max-size}: how many player head textures are cached; 0 for no limit.
     */
    public static final Setting<Integer> COMPONENT_CACHE_MAX_SIZE = Setting.integer("component-cache.max-size").category(PERFORMANCE).defaultValue(10000)
            .min(0).label("Head texture cache size").description("<gray>How many player head textures zMenu keeps; 0 for no limit.").build();
    /**
     * {@code component-cache.expire-minutes}: minutes after which unused cached texts and head textures are dropped; 0 never drops them.
     */
    public static final Setting<Long> COMPONENT_CACHE_EXPIRE_MINUTES = Setting.longNumber("component-cache.expire-minutes").category(PERFORMANCE).defaultValue(10L)
            .min(0L).label("Cache expiry (min)").description("<gray>Drop the cached texts and head textures unused for this long; 0 never drops them.").build();
    /**
     * {@code component-cache.fix-key-collisions}: build text cache keys that cannot collide.
     */
    public static final Setting<Boolean> FIX_COMPONENT_CACHE_KEY_COLLISIONS = Setting.bool("component-cache.fix-key-collisions").category(PERFORMANCE)
            .defaultValue(true).label("Fix text cache collisions").build();
    /**
     * {@code number-style}: how the number modifiers read and write separators: {@code auto}, {@code english} or {@code european}.
     */
    public static final Setting<String> NUMBER_STYLE = Setting.text("number-style").category(PERFORMANCE).defaultValue("auto")
            .matches("(?i)auto|english|european", "auto, english or european").label("Number style")
            .description("<gray>How <white>%price.comma%</white> reads and writes separators.").build();
    /**
     * {@code enable-cache-placeholder-api}: cache PlaceholderAPI results for {@link #CACHE_PLACEHOLDER_API_MILLISECONDS}.
     */
    public static final Setting<Boolean> CACHE_PLACEHOLDER_API = Setting.bool("enable-cache-placeholder-api").category(PERFORMANCE).defaultValue(false)
            .label("Cache PlaceholderAPI").build();
    /**
     * {@code cache-placeholder-api}: how long a PlaceholderAPI result is cached, in milliseconds.
     */
    public static final Setting<Long> CACHE_PLACEHOLDER_API_MILLISECONDS = Setting.longNumber("cache-placeholder-api").category(PERFORMANCE).defaultValue(20L)
            .min(0L).label("PlaceholderAPI cache (ms)").visibleIf(values -> values.get(ZMenuSettings.CACHE_PLACEHOLDER_API)).build();

    /**
     * {@code dialog-list-max-depth}: maximum nesting of dialog lists, at least 1; deeper lists can disconnect the player.
     */
    public static final Setting<Integer> DIALOG_LIST_MAX_DEPTH = Setting.integer("dialog-list-max-depth").category(DIALOGS).defaultValue(4)
            .min(1).label("Nested dialog lists").description("<gray>Deeper lists make the packet bigger and can disconnect the player.").build();
    /**
     * {@code dialog-canvas.resource-pack.width-marker-alpha}: alpha of the pixel that makes the client measure an image of a
     * dialog canvas by its full width; from 26 the client would draw it. Applied at reload.
     */
    public static final Setting<Integer> DIALOG_CANVAS_WIDTH_MARKER_ALPHA = Setting.integer("dialog-canvas.resource-pack.width-marker-alpha").category(DIALOGS)
            .defaultValue(16).range(1, 25).label("Canvas width marker alpha")
            .description("<gray>Alpha of the invisible pixel that marks the width of canvas images. Change it when the text shader of another pack uses the same one, then rebuild the pack.")
            .apply(ApplyMode.RELOAD).build();

    /**
     * {@code enable-download-command}: enable {@code /zm download}; sensitive.
     */
    public static final Setting<Boolean> DOWNLOAD_COMMAND = Setting.bool("enable-download-command").category(WEBSITE).defaultValue(false)
            .label("Download command").sensitive().build();
    /**
     * {@code allowed-downloadable-website}: hosts {@code /zm download} may download from; sensitive.
     */
    public static final Setting<List<String>> ALLOWED_DOWNLOADABLE_WEBSITE = Setting.textList("allowed-downloadable-website").category(WEBSITE)
            .defaultValue(List.of("minecraft-inventory-builder.com")).label("Allowed download hosts").sensitive().build();
    /**
     * {@code enable-website-auto-connect}: reopen the live-sync link at startup when the server is linked; applied at restart.
     */
    public static final Setting<Boolean> WEBSITE_AUTO_CONNECT = Setting.bool("enable-website-auto-connect").category(WEBSITE).defaultValue(true)
            .label("Website auto connect").description("<gray>Reopen the live-sync link at startup when the server is linked.")
            .apply(ApplyMode.RESTART).build();

    /**
     * Every option of zMenu's {@code config.yml}, in display order.
     */
    public static final SettingsSchema SCHEMA = SettingsSchema.builder("zmenu")
            .title("<gold>zMenu settings")
            .categories(FEATURES, GENERAL, DEBUG_LOGS, STORAGE, MENUS, CLICKS, SECURITY, PERFORMANCE, DIALOGS, WEBSITE)
            .settings(FEATURE_SETTINGS.values())
            .settings(LANGUAGE, INFORMATION_MESSAGE, SKIP_UPDATE_CHECK, GENERATE_DEFAULT_FILE, MINI_MESSAGE_FORMAT)
            .settings(DEBUG, DEBUG_TIME, PERFORMANCE_DEBUG, PERFORMANCE_THRESHOLD, PERFORMANCE_FILTER_MODE, PERFORMANCE_FILTER_OPERATIONS,
                    LOG_STORAGE_FILE, CLICK_ERROR_LOG_COOLDOWN)
            .settings(FLUSH_STORAGE_ON_QUIT, SECONDS_SAVE_PLAYER_DATA, SECONDS_SAVE_PLAYER_INVENTORIES, PLAYER_OPEN_INVENTORY_LOGS)
            .settings(MAIN_MENU, SWAP_KEY_OPENS_MAIN_MENU, SWAP_KEY_NEEDS_SHIFT, SPECIFY_PATH_MENUS, INVENTORY_PATHS, OPEN_MESSAGE,
                    SKIP_CLOSE_ACTIONS, MAX_ANIMATION_DURATION, SHARED_IDLE_TIMER_THRESHOLD, HOT_RELOAD, HOT_RELOAD_DELAY, TOAST)
            .settings(ENFORCE_CLICK_TYPES, ALL_CLICKS_TYPE, DISABLE_DOUBLE_CLICK, COOLDOWN_CLICK, COOLDOWN_CLICK_MILLISECONDS,
                    PACKET_CLICK_LIMITER, PACKET_CLICK_LIMITER_MILLISECONDS)
            .settings(ANTI_DUPE, ANTI_DUPE_ACTIONS_COOLDOWN, CLOSE_ON_MOVE, MAX_MOVE_DISTANCE, CLOSE_ON_DAMAGE, PLAYER_COMMAND_IN_CHAT,
                    PLAYER_COMMANDS_AS_OP, OP_GRANT_METHOD, ALLOW_SENSITIVE_IN_GAME)
            .settings(CACHE_ITEM_STACK, COMPONENT_CACHE_MAX_SIZE, COMPONENT_CACHE_EXPIRE_MINUTES, FIX_COMPONENT_CACHE_KEY_COLLISIONS, NUMBER_STYLE,
                    CACHE_PLACEHOLDER_API, CACHE_PLACEHOLDER_API_MILLISECONDS)
            .settings(DIALOG_LIST_MAX_DEPTH, DIALOG_CANVAS_WIDTH_MARKER_ALPHA)
            .settings(DOWNLOAD_COMMAND, ALLOWED_DOWNLOADABLE_WEBSITE, WEBSITE_AUTO_CONNECT)
            .build();

    private ZMenuSettings() {
    }

    private static Map<Feature, Setting<Boolean>> features() {
        Map<Feature, Setting<Boolean>> settings = new EnumMap<>(Feature.class);
        for (Feature feature : Feature.values()) {
            settings.put(feature, Setting.bool("features." + feature.getPath()).category(FEATURES).defaultValue(feature.isEnabledByDefault())
                    .apply(ApplyMode.RESTART).build());
        }
        return Collections.unmodifiableMap(settings);
    }

    /**
     * Returns the setting that turns a feature on or off.
     *
     * @param feature a feature
     * @return its setting, from {@link #FEATURE_SETTINGS}
     */
    @NotNull
    public static Setting<Boolean> feature(@NotNull Feature feature) {
        return FEATURE_SETTINGS.get(feature);
    }

}
