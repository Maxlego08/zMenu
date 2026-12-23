package fr.maxlego08.menu.api.configuration;

import fr.maxlego08.menu.api.enums.PerformanceFilterMode;
import fr.maxlego08.menu.api.menu.option.OpGrantMethod;
import fr.maxlego08.menu.api.settings.SettingsView;
import org.bukkit.event.inventory.ClickType;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * zMenu's options as static fields, for the code that reads them this way. They are declared in {@link ZMenuSettings}
 * and copied here by {@link #apply(SettingsView)} when {@code config.yml} is read and after every change: change them
 * with the settings ({@code /zm settings}, {@link fr.maxlego08.menu.api.settings.SettingsTransaction}), not by setting a
 * field, which the next reload overwrites.
 */
public class Configuration {

    /**
     * Whether dialogs can be used: the server supports Paper dialogs (1.21.7+) and {@link #enableMiniMessageFormat} is on.
     * Set by zMenu at startup, not read from {@code config.yml}.
     */
    public static boolean HAS_DIALOG_SUPPORT = false;
    /**
     * Whether Bedrock forms can be opened (Floodgate is present); set by zMenu at startup.
     */
    public static boolean HAS_BEDROCK_INVENTORY_SUPPORT = false;

    /**
     * Language code of zMenu's messages, {@link ZMenuSettings#LANGUAGE}.
     */
    public static String language = "en";

    /**
     * Whether the errors normally hidden are logged, {@link ZMenuSettings#DEBUG}.
     */
    public static boolean enableDebug = false;

    /**
     * Whether timing debug messages are logged, {@link ZMenuSettings#DEBUG_TIME}.
     */
    public static boolean enableDebugTime = false;

    /**
     * Whether loaded inventories and commands are reported in the console, {@link ZMenuSettings#INFORMATION_MESSAGE}.
     */
    public static boolean enableInformationMessage = true;

    /**
     * Whether file storage saves are logged, {@link ZMenuSettings#LOG_STORAGE_FILE}.
     */
    public static boolean enableLogStorageFile = false;

    /**
     * Whether the update check is skipped at startup, {@link ZMenuSettings#SKIP_UPDATE_CHECK}.
     */
    public static boolean skipUpdateCheck = false;

    private static volatile SettingsView values;

    /**
     * Default of {@code /zm open}'s message argument, {@link ZMenuSettings#OPEN_MESSAGE}.
     */
    public static boolean enableOpenMessage = true;

    /**
     * Whether dialogs are enabled, {@link ZMenuSettings#MINI_MESSAGE_FORMAT}; MiniMessage itself is always on.
     */
    public static boolean enableMiniMessageFormat = true;

    /**
     * Whether player commands of actions may go through the chat, {@link ZMenuSettings#PLAYER_COMMAND_IN_CHAT}.
     */
    public static boolean enablePlayerCommandInChat = false;

    /**
     * Longest opening or closing animation, in milliseconds, before it is reported, {@link ZMenuSettings#MAX_ANIMATION_DURATION}.
     */
    public static int maxAnimationDuration = 10000;

    /**
     * Number of idle buttons from which a menu drives them from one shared task, {@link ZMenuSettings#SHARED_IDLE_TIMER_THRESHOLD}.
     */
    public static int sharedIdleTimerThreshold = 8;

    /**
     * Unused, {@link ZMenuSettings#SECONDS_SAVE_PLAYER_DATA}.
     */
    public static int secondsSavePlayerData = 600;

    /**
     * Unused, {@link ZMenuSettings#SECONDS_SAVE_PLAYER_INVENTORIES}.
     */
    public static int secondsSavePlayerInventories = 600;

    /**
     * Name of the menu opened when none is given, empty for no main menu, {@link ZMenuSettings#MAIN_MENU}.
     */
    public static String mainMenu = "basic_inventory";

    /**
     * Whether the swap-offhand key opens the main menu, {@link ZMenuSettings#SWAP_KEY_OPENS_MAIN_MENU}.
     */
    public static boolean useSwapItemOffHandKeyToOpenMainMenu = false;

    /**
     * Whether the swap-offhand key must be pressed while sneaking to open the main menu, {@link ZMenuSettings#SWAP_KEY_NEEDS_SHIFT}.
     */
    public static boolean useSwapItemOffHandKeyToOpenMainMenuNeedsShift = false;

    /**
     * Paths of menu files loaded in addition to the {@code inventories} folder, {@link ZMenuSettings#SPECIFY_PATH_MENUS}.
     */
    public static List<String> specifyPathMenus = new ArrayList<>();

    /**
     * Whether menus of sub folders are named by their relative path, {@link ZMenuSettings#INVENTORY_PATHS}.
     */
    public static boolean enableInventoryPaths = false;

    /**
     * Whether a menu is reloaded when its file changes, {@link ZMenuSettings#HOT_RELOAD}.
     */
    public static boolean enableHotReload = false;

    /**
     * Delay in milliseconds before a changed file is hot reloaded, {@link ZMenuSettings#HOT_RELOAD_DELAY}.
     */
    public static long hotReloadDelayMilliseconds = 500;

    /**
     * Whether the default inventories, commands and patterns are created when missing, {@link ZMenuSettings#GENERATE_DEFAULT_FILE}.
     */
    public static boolean generateDefaultFile = true;

    /**
     * Whether double clicks are ignored in menus, {@link ZMenuSettings#DISABLE_DOUBLE_CLICK}.
     */
    public static boolean disableDoubleClickEvent = true;

    /**
     * Whether menu items are marked so copies taken out of a menu are removed, {@link ZMenuSettings#ANTI_DUPE}.
     */
    public static boolean enableAntiDupe = true;
    /**
     * Seconds between two runs of {@code anti-dupe-actions} for the same player; the removals in between are counted
     * in {@code %count%} of the next run.
     */
    public static int antiDupeActionsCooldown = 10;

    /**
     * Click types that run buttons, and the default of requirements, {@link ZMenuSettings#ALL_CLICKS_TYPE}.
     */
    public static List<ClickType> allClicksType = Arrays.asList(ClickType.MIDDLE, ClickType.RIGHT, ClickType.LEFT, ClickType.SHIFT_RIGHT, ClickType.SHIFT_LEFT);
    /**
     * Whether items that never change are built once and cached, {@link ZMenuSettings#CACHE_ITEM_STACK}.
     */
    public static boolean enableCacheItemStack = true;

    /**
     * Whether clicks in menus are rate limited, {@link ZMenuSettings#COOLDOWN_CLICK}.
     */
    public static boolean enableCooldownClick = true;

    /**
     * Minimum delay between two clicks, in milliseconds, {@link ZMenuSettings#COOLDOWN_CLICK_MILLISECONDS}.
     */
    public static long cooldownClickMilliseconds = 250;
    /**
     * How long a PlaceholderAPI result is cached, in milliseconds, {@link ZMenuSettings#CACHE_PLACEHOLDER_API_MILLISECONDS}.
     */
    public static long cachePlaceholderAPI = 20;

    /**
     * Whether PlaceholderAPI results are cached, {@link ZMenuSettings#CACHE_PLACEHOLDER_API}.
     */
    public static boolean enableCachePlaceholderAPI = false;
    /**
     * Whether {@code /zm download} is enabled, {@link ZMenuSettings#DOWNLOAD_COMMAND}.
     */
    public static boolean enableDownloadCommand = false;
    /**
     * Whether the inventories players open are saved in the database, {@link ZMenuSettings#PLAYER_OPEN_INVENTORY_LOGS}.
     */
    public static boolean enablePlayerOpenInventoryLogs = true;

    /**
     * Whether buttons may run player commands as operator, {@link ZMenuSettings#PLAYER_COMMANDS_AS_OP}.
     */
    public static boolean enablePlayerCommandsAsOPAction = false;

    /**
     * Whether click packets are rate limited before the server tick (needs PacketEvents), {@link ZMenuSettings#PACKET_CLICK_LIMITER}.
     */
    public static boolean enablePacketEventClickLimiter = false;

    /**
     * Minimum delay between two click packets, in milliseconds, {@link ZMenuSettings#PACKET_CLICK_LIMITER_MILLISECONDS}.
     */
    public static long packetEventClickLimiterMilliseconds = 150L;

    /**
     * Whether clicks of a type outside {@link #allClicksType} are refused, {@link ZMenuSettings#ENFORCE_CLICK_TYPES}.
     */
    public static boolean enforceClickTypes = true;

    /**
     * Maximum number of cached head textures, 0 for no limit, {@link ZMenuSettings#COMPONENT_CACHE_MAX_SIZE}.
     */
    public static int componentCacheMaxSize = 10000;

    /**
     * Minutes after which unused cached texts and head textures are dropped, 0 to keep them,
     * {@link ZMenuSettings#COMPONENT_CACHE_EXPIRE_MINUTES}.
     */
    public static long componentCacheExpireMinutes = 10L;

    /**
     * How the number modifiers ({@code %price.comma%}, {@code %price.2f%}) read and write separators:
     * {@code auto}, {@code english} or {@code european}.
     */
    public static String numberStyle = "auto";

    /**
     * Whether the text cache keys avoid collisions, {@link ZMenuSettings#FIX_COMPONENT_CACHE_KEY_COLLISIONS}.
     */
    public static boolean fixComponentCacheKeyCollisions = true;

    /**
     * Whether player data is saved when the player quits, {@link ZMenuSettings#FLUSH_STORAGE_ON_QUIT}.
     */
    public static boolean flushStorageOnQuit = true;

    /**
     * Seconds before the same failing button is logged again, 0 to log every time, {@link ZMenuSettings#CLICK_ERROR_LOG_COOLDOWN}.
     */
    public static long clickErrorLogCooldownSeconds = 30L;

    /**
     * Whether the menu closes when the player walks away, {@link ZMenuSettings#CLOSE_ON_MOVE}.
     */
    public static boolean closeInventoryOnMove = true;

    /**
     * Distance in blocks the player may move before the menu closes, {@link ZMenuSettings#MAX_MOVE_DISTANCE}.
     */
    public static double maxMoveDistance = 2.0;

    /**
     * Whether the menu closes when the player takes damage, {@link ZMenuSettings#CLOSE_ON_DAMAGE}.
     */
    public static boolean closeInventoryOnDamage = true;

    /**
     * Maximum nesting depth of dialog lists, at least 1, {@link ZMenuSettings#DIALOG_LIST_MAX_DEPTH}.
     */
    public static int dialogListMaxDepth = 4;

    /**
     * How operator rights are granted for player commands run as OP, {@link ZMenuSettings#OP_GRANT_METHOD}.
     */
    public static OpGrantMethod opGrantMethod = OpGrantMethod.ATTACHMENT;

    /**
     * Whether the {@code toast} actions run, {@link ZMenuSettings#TOAST}.
     */
    public static boolean enableToast = true;

    /**
     * Whether the duration of each step of opening an inventory is logged, {@link ZMenuSettings#PERFORMANCE_DEBUG}.
     */
    public static boolean enablePerformanceDebug = false;

    /**
     * Action types not run as close actions when the player switches to another menu, {@link ZMenuSettings#SKIP_CLOSE_ACTIONS}.
     */
    public static List<String> skipCloseActionsOnInventorySwitch = Arrays.asList("inventory", "inv", "back");

    /**
     * Hosts {@code /zm download} may download from, {@link ZMenuSettings#ALLOWED_DOWNLOADABLE_WEBSITE}.
     */
    public static List<String> allowedDownloadableWebsite = new ArrayList<>(List.of("minecraft-inventory-builder.com"));

    /**
     * Whether the live-sync link with the website is reopened at startup, {@link ZMenuSettings#WEBSITE_AUTO_CONNECT}.
     */
    public static boolean enableWebsiteAutoConnect = true;

    /**
     * How {@link #performanceFilterOperations} filters the performance debug, {@link ZMenuSettings#PERFORMANCE_FILTER_MODE}.
     */
    public static PerformanceFilterMode performanceFilterMode = PerformanceFilterMode.DISABLED;

    /**
     * Operation names (wildcards allowed) filtered by {@link #performanceFilterMode}, {@link ZMenuSettings#PERFORMANCE_FILTER_OPERATIONS}.
     */
    public static List<String> performanceFilterOperations = new ArrayList<>();

    /**
     * Shortest operation, in milliseconds, logged by the performance debug, {@link ZMenuSettings#PERFORMANCE_THRESHOLD}.
     */
    public static long performanceThresholdMs = 10;

    private static final Set<Feature> enabledFeatures = defaultFeatures();

    private Configuration() {
    }

    /**
     * Tells whether {@code config.yml} enables a feature, as of the last {@link #apply(SettingsView)}.
     * zMenu reads features once at startup, use {@link fr.maxlego08.menu.api.MenuPlugin#isFeatureEnabled(Feature)}
     * to know what is actually running.
     *
     * @param feature the feature
     * @return whether the configuration enables it
     */
    public static boolean isEnabled(@NotNull Feature feature) {
        return enabledFeatures.contains(feature);
    }

    private static Set<Feature> defaultFeatures() {
        Set<Feature> features = EnumSet.noneOf(Feature.class);
        for (Feature feature : Feature.values()) {
            if (feature.isEnabledByDefault()) features.add(feature);
        }
        return features;
    }

    /**
     * Returns the current values of zMenu's settings.
     *
     * @return the values of {@link ZMenuSettings#SCHEMA} last given to {@link #apply}, or its defaults before
     * @since 1.2.0.0
     */
    @NotNull
    public static SettingsView values() {
        SettingsView current = values;
        return current == null ? ZMenuSettings.SCHEMA.defaults() : current;
    }

    /**
     * Copies the values of {@link ZMenuSettings} into the static fields of this class. zMenu calls it when it reads
     * {@code config.yml} and after every change of the settings.
     *
     * @param values the values of {@link ZMenuSettings#SCHEMA}
     * @since 1.2.0.0
     */
    public static void apply(@NotNull SettingsView values) {
        Configuration.values = values;
        enabledFeatures.clear();
        for (Feature feature : Feature.values()) {
            if (values.get(ZMenuSettings.feature(feature))) {
                enabledFeatures.add(feature);
            }
        }

        language = values.get(ZMenuSettings.LANGUAGE);
        enableDebug = values.get(ZMenuSettings.DEBUG);
        enableDebugTime = values.get(ZMenuSettings.DEBUG_TIME);
        enableInformationMessage = values.get(ZMenuSettings.INFORMATION_MESSAGE);
        enableLogStorageFile = values.get(ZMenuSettings.LOG_STORAGE_FILE);
        skipUpdateCheck = values.get(ZMenuSettings.SKIP_UPDATE_CHECK);
        enableOpenMessage = values.get(ZMenuSettings.OPEN_MESSAGE);
        enableMiniMessageFormat = values.get(ZMenuSettings.MINI_MESSAGE_FORMAT);
        enablePlayerCommandInChat = values.get(ZMenuSettings.PLAYER_COMMAND_IN_CHAT);

        secondsSavePlayerData = values.get(ZMenuSettings.SECONDS_SAVE_PLAYER_DATA);
        secondsSavePlayerInventories = values.get(ZMenuSettings.SECONDS_SAVE_PLAYER_INVENTORIES);

        mainMenu = values.get(ZMenuSettings.MAIN_MENU);
        useSwapItemOffHandKeyToOpenMainMenu = values.get(ZMenuSettings.SWAP_KEY_OPENS_MAIN_MENU);
        useSwapItemOffHandKeyToOpenMainMenuNeedsShift = values.get(ZMenuSettings.SWAP_KEY_NEEDS_SHIFT);

        specifyPathMenus = new ArrayList<>(values.get(ZMenuSettings.SPECIFY_PATH_MENUS));
        enableInventoryPaths = values.get(ZMenuSettings.INVENTORY_PATHS);
        generateDefaultFile = values.get(ZMenuSettings.GENERATE_DEFAULT_FILE);
        enableHotReload = values.get(ZMenuSettings.HOT_RELOAD);
        hotReloadDelayMilliseconds = values.get(ZMenuSettings.HOT_RELOAD_DELAY).toMillis();
        disableDoubleClickEvent = values.get(ZMenuSettings.DISABLE_DOUBLE_CLICK);

        enableAntiDupe = values.get(ZMenuSettings.ANTI_DUPE);
        antiDupeActionsCooldown = values.get(ZMenuSettings.ANTI_DUPE_ACTIONS_COOLDOWN);

        allClicksType = new ArrayList<>(values.get(ZMenuSettings.ALL_CLICKS_TYPE));

        enableCacheItemStack = values.get(ZMenuSettings.CACHE_ITEM_STACK);
        maxAnimationDuration = values.get(ZMenuSettings.MAX_ANIMATION_DURATION);
        sharedIdleTimerThreshold = Math.max(0, values.get(ZMenuSettings.SHARED_IDLE_TIMER_THRESHOLD));
        enableCooldownClick = values.get(ZMenuSettings.COOLDOWN_CLICK);
        cooldownClickMilliseconds = values.get(ZMenuSettings.COOLDOWN_CLICK_MILLISECONDS);

        cachePlaceholderAPI = values.get(ZMenuSettings.CACHE_PLACEHOLDER_API_MILLISECONDS);
        enableCachePlaceholderAPI = values.get(ZMenuSettings.CACHE_PLACEHOLDER_API);

        enableDownloadCommand = values.get(ZMenuSettings.DOWNLOAD_COMMAND);
        enablePlayerOpenInventoryLogs = values.get(ZMenuSettings.PLAYER_OPEN_INVENTORY_LOGS);

        enablePlayerCommandsAsOPAction = values.get(ZMenuSettings.PLAYER_COMMANDS_AS_OP);
        opGrantMethod = values.get(ZMenuSettings.OP_GRANT_METHOD);
        enableToast = values.get(ZMenuSettings.TOAST);

        enablePacketEventClickLimiter = values.get(ZMenuSettings.PACKET_CLICK_LIMITER);
        packetEventClickLimiterMilliseconds = values.get(ZMenuSettings.PACKET_CLICK_LIMITER_MILLISECONDS);

        enforceClickTypes = values.get(ZMenuSettings.ENFORCE_CLICK_TYPES);
        componentCacheMaxSize = values.get(ZMenuSettings.COMPONENT_CACHE_MAX_SIZE);
        componentCacheExpireMinutes = values.get(ZMenuSettings.COMPONENT_CACHE_EXPIRE_MINUTES);
        numberStyle = values.get(ZMenuSettings.NUMBER_STYLE);
        fixComponentCacheKeyCollisions = values.get(ZMenuSettings.FIX_COMPONENT_CACHE_KEY_COLLISIONS);
        flushStorageOnQuit = values.get(ZMenuSettings.FLUSH_STORAGE_ON_QUIT);
        clickErrorLogCooldownSeconds = values.get(ZMenuSettings.CLICK_ERROR_LOG_COOLDOWN);
        closeInventoryOnMove = values.get(ZMenuSettings.CLOSE_ON_MOVE);
        maxMoveDistance = values.get(ZMenuSettings.MAX_MOVE_DISTANCE);
        closeInventoryOnDamage = values.get(ZMenuSettings.CLOSE_ON_DAMAGE);
        dialogListMaxDepth = Math.max(1, values.get(ZMenuSettings.DIALOG_LIST_MAX_DEPTH));

        enablePerformanceDebug = values.get(ZMenuSettings.PERFORMANCE_DEBUG);
        performanceThresholdMs = values.get(ZMenuSettings.PERFORMANCE_THRESHOLD);
        performanceFilterOperations = new ArrayList<>(values.get(ZMenuSettings.PERFORMANCE_FILTER_OPERATIONS));
        skipCloseActionsOnInventorySwitch = new ArrayList<>(values.get(ZMenuSettings.SKIP_CLOSE_ACTIONS));
        performanceFilterMode = values.get(ZMenuSettings.PERFORMANCE_FILTER_MODE);

        enableWebsiteAutoConnect = values.get(ZMenuSettings.WEBSITE_AUTO_CONNECT);
        allowedDownloadableWebsite = new ArrayList<>(values.get(ZMenuSettings.ALLOWED_DOWNLOADABLE_WEBSITE));
    }
}
