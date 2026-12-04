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

    public static boolean HAS_DIALOG_SUPPORT = false;
    public static boolean HAS_BEDROCK_INVENTORY_SUPPORT = false;

    public static String language = "en";

    public static boolean enableDebug = false;

    public static boolean enableDebugTime = false;

    public static boolean enableInformationMessage = true;

    public static boolean enableLogStorageFile = false;

    public static boolean skipUpdateCheck = false;

    private static volatile SettingsView values;

    public static boolean enableOpenMessage = true;

    public static boolean enableMiniMessageFormat = true;

    public static boolean enablePlayerCommandInChat = false;

    public static int maxAnimationDuration = 10000;

    public static int sharedIdleTimerThreshold = 8;

    public static int secondsSavePlayerData = 600;

    public static int secondsSavePlayerInventories = 600;

    public static String mainMenu = "example";

    public static boolean useSwapItemOffHandKeyToOpenMainMenu = false;

    public static boolean useSwapItemOffHandKeyToOpenMainMenuNeedsShift = false;

    public static List<String> specifyPathMenus = new ArrayList<>();

    public static boolean enableInventoryPaths = false;

    public static boolean enableHotReload = false;

    public static long hotReloadDelayMilliseconds = 500;

    public static boolean generateDefaultFile = true;

    public static boolean disableDoubleClickEvent = true;

    public static boolean enableAntiDupe = true;
    /**
     * Seconds between two runs of {@code anti-dupe-actions} for the same player; the removals in between are counted
     * in {@code %count%} of the next run.
     */
    public static int antiDupeActionsCooldown = 10;

    public static List<ClickType> allClicksType = Arrays.asList(ClickType.MIDDLE, ClickType.RIGHT, ClickType.LEFT, ClickType.SHIFT_RIGHT, ClickType.SHIFT_LEFT);
    public static boolean enableCacheItemStack = true;

    public static boolean enableCooldownClick = true;

    public static long cooldownClickMilliseconds = 250;
    public static long cachePlaceholderAPI = 20;

    public static boolean enableCachePlaceholderAPI = false;
    public static boolean enableDownloadCommand = false;
    public static boolean enablePlayerOpenInventoryLogs = true;

    public static boolean enablePlayerCommandsAsOPAction = false;

    public static boolean enablePacketEventClickLimiter = false;

    public static long packetEventClickLimiterMilliseconds = 150L;

    public static boolean enforceClickTypes = true;

    public static int componentCacheMaxSize = 10000;

    public static long componentCacheExpireMinutes = 10L;

    /**
     * How the number modifiers ({@code %price.comma%}, {@code %price.2f%}) read and write separators:
     * {@code auto}, {@code english} or {@code european}.
     */
    public static String numberStyle = "auto";

    public static boolean fixComponentCacheKeyCollisions = true;

    public static boolean flushStorageOnQuit = true;

    public static long clickErrorLogCooldownSeconds = 30L;

    public static boolean closeInventoryOnMove = true;

    public static double maxMoveDistance = 2.0;

    public static boolean closeInventoryOnDamage = true;

    public static int dialogListMaxDepth = 4;

    public static OpGrantMethod opGrantMethod = OpGrantMethod.ATTACHMENT;

    public static boolean enableToast = true;

    public static boolean enablePerformanceDebug = false;

    public static List<String> skipCloseActionsOnInventorySwitch = Arrays.asList("inventory", "inv", "back");

    public static List<String> allowedDownloadableWebsite = new ArrayList<>(List.of("minecraft-inventory-builder.com"));

    public static boolean enableWebsiteAutoConnect = true;

    public static PerformanceFilterMode performanceFilterMode = PerformanceFilterMode.DISABLED;

    public static List<String> performanceFilterOperations = new ArrayList<>();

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
