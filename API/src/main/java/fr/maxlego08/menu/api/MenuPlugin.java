package fr.maxlego08.menu.api;

import fr.maxlego08.menu.api.animation.title.TitleAnimationService;
import fr.maxlego08.menu.api.bedrock.BedrockService;
import fr.maxlego08.menu.api.button.ButtonService;
import fr.maxlego08.menu.api.command.CommandManager;
import fr.maxlego08.menu.api.configuration.Feature;
import fr.maxlego08.menu.api.dialog.DialogService;
import fr.maxlego08.menu.api.dialog.canvas.CanvasManager;
import fr.maxlego08.menu.api.item.dupe.DupeManager;
import fr.maxlego08.menu.api.item.enchantment.Enchantments;
import fr.maxlego08.menu.api.item.ItemStackService;
import fr.maxlego08.menu.api.item.attribute.AttributApplier;
import fr.maxlego08.menu.api.item.component.ItemComponentService;
import fr.maxlego08.menu.api.item.click.ClickItemService;
import fr.maxlego08.menu.api.item.custom.CustomItemService;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.packet.PacketManager;
import fr.maxlego08.menu.api.registry.AutoRegistration;
import fr.maxlego08.menu.api.registry.RegistrationContext;
import fr.maxlego08.menu.api.text.font.FontImage;
import fr.maxlego08.menu.api.menu.pattern.PatternManager;
import fr.maxlego08.menu.api.menu.saved.ClearedInventoryService;
import fr.maxlego08.menu.api.settings.SettingsService;
import fr.maxlego08.menu.api.scheduler.MenuScheduler;
import fr.maxlego08.menu.api.sound.SoundService;
import fr.maxlego08.menu.api.storage.StorageManager;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.variable.VariableService;
import fr.maxlego08.menu.api.version.ClientVersionManager;
import fr.maxlego08.menu.api.text.toast.ToastHelper;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Consumer;

/**
 * The zMenu plugin, entry point of the API: gives access to zMenu's services and lets addons register what they add.
 */
public interface MenuPlugin extends Plugin {

    /**
     * Retrieves the scheduler associated with this plugin.
     * This scheduler is responsible for running tasks asynchronously.
     *
     * @return the scheduler.
     */
    MenuScheduler getScheduler();

    /**
     * Retrieves the manager responsible for handling inventory-related operations.
     * This manager provides methods for creating, managing and retrieving inventories.
     *
     * @return the inventory manager.
     */
    MenuService getInventoryManager();

    /**
     * Retrieves the manager responsible for handling button-related operations.
     * This manager provides methods for managing button states and interactions.
     *
     * @return the button manager.
     */
    ButtonService getButtonManager();

    /**
     * Returns the instance of the pattern manager.
     *
     * @return the pattern manager.
     */
    PatternManager getPatternManager();

    /**
     * Tells whether zMenu runs on a MockBukkit server, as in unit tests.
     *
     * @return true on a MockBukkit server
     */
    boolean isMockBukkitServer();

    /**
     * Retrieves a service provider of the specified class type.
     *
     * @param classPath the class type of the provider to retrieve.
     * @param <T>       the type of the service provider.
     * @return the provider registered for that type
     */
    <T> T getProvider(Class<T> classPath);

    /**
     * Replaces placeholders in the given string with actual values for the given player.
     * Placeholders are specified in the format %placeholder% and are replaced with actual values.
     * If the placeholder does not exist, the placeholder is kept as is.
     *
     * @param player the player to substitute placeholders for.
     * @param string the string to replace placeholders in.
     * @return a string with placeholders replaced.
     */
    String parse(Player player, String string);

    /**
     * Replaces placeholders in the given string with actual values for the given offline player.
     * Placeholders are specified in the format %placeholder% and are replaced with actual values.
     * If the placeholder does not exist, the placeholder is kept as is.
     *
     * @param offlinePlayer the offline player to substitute placeholders for.
     * @param string        the string to replace placeholders in.
     * @return a string with placeholders replaced.
     */
    String parse(OfflinePlayer offlinePlayer, String string);

    /**
     * Replaces placeholders in a list of strings with actual values for the given player.
     * Placeholders are specified in the format %placeholder% and are replaced with actual values.
     * If the placeholder does not exist, the placeholder is kept as is.
     *
     * @param player  the player to substitute placeholders for.
     * @param strings the list of strings to replace placeholders in.
     * @return a list of strings with placeholders replaced.
     */
    List<String> parse(Player player, List<String> strings);

    /**
     * Replaces placeholders in a list of strings with actual values for the given offline player.
     * Placeholders are specified in the format %placeholder% and are replaced with actual values.
     * If the placeholder does not exist, the placeholder is kept as is.
     *
     * @param offlinePlayer the player to substitute placeholders for.
     * @param strings       the list of strings to replace placeholders in.
     * @return a list of strings with placeholders replaced.
     */
    List<String> parse(OfflinePlayer offlinePlayer, List<String> strings);

    /**
     * Returns the service emptying the player inventory for {@code clear-inventory} menus and giving it back.
     *
     * @return the service emptying the player inventory for {@code clear-inventory} menus and giving it back
     * @since 1.2.0.0
     */
    ClearedInventoryService getClearedInventoryService();

    /**
     * Returns the settings service.
     *
     * @return the service registering the settings of plugins and checking who may change them
     * @since 1.2.0.0
     */
    SettingsService getSettingsService();

    /**
     * Retrieves a map of global placeholders.
     * This method returns a map where the keys are placeholder strings
     * and the values are the corresponding objects.
     * These placeholders are used for dynamic content replacement
     * throughout the plugin.
     *
     * @return A map containing global placeholders and their values, unmodifiable: copy it to add
     * values of your own.
     */
    Map<String, Object> getGlobalPlaceholders();

    /**
     * Retrieves the font image utility for managing custom fonts.
     *
     * @return An instance of {@link FontImage} for handling font images.
     */
    FontImage getFontImage();

    /**
     * Returns the packet manager, present when a packet library hook (such as PacketEvents) is loaded.
     *
     * @return the packet manager, or empty
     */
    Optional<PacketManager> getPacketManager();

    /**
     * Returns the dupe manager.
     * This method returns the dupe manager, which is responsible for managing
     * the duplication detection and protection logic within the plugin.
     * The dupe manager can be used to check if items are duplicated and to
     * apply protection against duplication exploits.
     *
     * @return the dupe manager
     */
    DupeManager getDupeManager();

    /**
     * Returns the enchantments manager.
     * This method returns the enchantments manager, which is used for managing custom enchantments.
     * The enchantments manager is used for managing custom enchantments.
     *
     * @return the enchantments manager
     */
    Enchantments getEnchantments();

    /**
     * Returns the meta updater.
     * This method returns the meta updater, which is used for updating the item meta.
     * The meta updater is used for updating the item meta.
     *
     * @return the meta updater
     */
    MetaUpdater getMetaUpdater();

    /**
     * Returns the command manager.
     * This method returns the command manager, which is used for registering and
     * executing commands.
     * The command manager is used for registering and executing commands.
     *
     * @return the command manager
     */
    CommandManager getCommandManager();

    /**
     * Returns the service loading and opening the Bedrock forms.
     *
     * @return the Bedrock service
     */
    BedrockService getBedrockManager();

    /**
     * Returns the storage manager.
     * This method returns the storage manager, which is used for storing and retrieving data.
     * The storage manager is used for storing and retrieving data from the database or other
     * storage systems.
     *
     * @return the storage manager
     */
    StorageManager getStorageManager();

    /**
     * Returns the variable service.
     *
     * @return the variables of every scope: player data, per-server values and values shared by
     * every server
     */
    @ApiStatus.Experimental
    VariableService getVariableService();

    /**
     * Checks if the plugin is a Folia plugin.
     * This method returns a boolean indicating whether the plugin is a Folia plugin.
     * This method is useful for checking if the plugin is a Folia plugin before using any
     * methods that require a Folia plugin.
     *
     * @return true if the plugin is a Folia plugin, false otherwise
     */
    boolean isFolia();

    /**
     * Registers a {@code %zmenu_<startWith>…%} placeholder of the first shape: a
     * {@link fr.maxlego08.menu.api.text.placeholder.ZMenuPlaceholder.Match#PREFIX prefix} whose function gets the
     * player (null when there is none) and the rest of the key, and gives formatted text, or null to leave the
     * placeholder as written. A name already registered keeps its first placeholder.
     *
     * <p>The placeholder is owned by zMenu, so it stays when your plugin disables. New code registers a
     * {@link fr.maxlego08.menu.api.text.placeholder.ZMenuPlaceholder} (built with {@code ZMenuPlaceholder.exact} or
     * {@code prefix}) in {@link fr.maxlego08.menu.api.registry.Registries#PLACEHOLDER} through
     * {@link #registerAddon}, which also says whether it needs a player and whether its value is shown as written.</p>
     *
     * @param startWith  the name, written after {@code zmenu_}
     * @param biConsumer gives the value from the player and the argument
     */
    void registerPlaceholder(String startWith, BiFunction<OfflinePlayer, String, String> biConsumer);

    /**
     * Gets the service that reads, converts and compares the items of zMenu.
     *
     * @return the item stack service
     */
    ItemStackService getItemStackService();

    /**
     * Gets the service that creates the sounds of zMenu and reads them from files.
     *
     * @return the sound service
     */
    SoundService getSoundService();

    /**
     * Reads a YAML file through zMenu's file cache: a file read by several menus is parsed once, and
     * read again when it changes on disk.
     *
     * @param path the file
     * @return the configuration, or empty if the file does not exist
     */
    @NotNull
    Optional<YamlConfiguration> readYamlFile(@NotNull Path path);

    /**
     * Returns the ToastHelper object for this plugin.
     * The ToastHelper allows you to create and send toasts to players.
     *
     * @return the ToastHelper object.
     */
    ToastHelper getToastHelper();

    /**
     * Returns the service loading and opening the Paper dialogs.
     *
     * @return the dialog service
     */
    DialogService getDialogManager();

    /**
     * Returns the manager of dialog canvases, which draws images and text at pixel positions inside
     * dialogs. Null when the server cannot show dialogs.
     *
     * @return the canvas manager, or null
     */
    default @Nullable CanvasManager getCanvasManager() {
        return null;
    }

    /**
     * Returns the client version manager, used to know which Minecraft version a player's
     * client is running. Never null, but may have no provider registered, in which case it
     * reports the server version for every player.
     *
     * @return the client version manager
     */
    default ClientVersionManager getClientVersionManager() {
        return ClientVersionManager.SERVER_VERSION_ONLY;
    }

    /**
     * Returns the custom item manager. Never null: when {@link Feature#CUSTOM_ITEMS} is disabled it is
     * a manager that knows no item and ignores every registration.
     *
     * @return the item manager
     */
    CustomItemService getItemManager();

    /**
     * Returns the service of the items that open a menu ({@code open-with-item}).
     *
     * @return the click item service
     * @since 1.2.0.0
     */
    @NotNull ClickItemService getClickItemService();

    /**
     * Tells whether a feature is running. Features are read from {@code config.yml} once when zMenu
     * enables, a change made afterwards only applies after a restart.
     *
     * @param feature the feature
     * @return whether the feature is enabled
     */
    boolean isFeatureEnabled(@NotNull Feature feature);

    /**
     * Returns the helper applying attribute modifiers to items.
     *
     * @return the attribute applier
     */
    AttributApplier getAttributApplier();

    /**
     * Returns the service playing the animated titles of menus.
     *
     * @return the title animation service
     */
    TitleAnimationService getTitleAnimationManager();

    /**
     * Returns the service reading item components from the configuration.
     *
     * @return the item component service
     */
    ItemComponentService getComponentsManager();

    /**
     * Returns the configuration path prefixes accepted for the click requirements of a button, such as
     * {@code click_requirement.} or {@code click-requirements.}.
     *
     * @return the accepted prefixes, each ending with a dot
     */
    String[] getClickRequirementKeys();

    /**
     * Registers the {@code @Auto*} classes of an addon, as zMenu registers its own: each class of the addon's
     * compile-time index that passes its {@code @RequiresPlugin}, {@code @SinceVersion}, {@code @UntilVersion} and
     * {@code @RequireSupport} filters is built and registered. Call it from your {@code onEnable}:
     *
     * <pre>
     * AutoRegistration result = menuPlugin.registerAutoClasses(this);
     * </pre>
     *
     * <p>The index is written by zMenu's annotation processor, so your build needs
     * {@code annotationProcessor("fr.maxlego08.menu:zmenu-processor:<version>")}. Only your own jar's index is read,
     * never zMenu's or another addon's.</p>
     *
     * <p>A class is built with its constructor taking the {@link MenuPlugin}, your plugin's own class, a
     * {@link Plugin}, or none, plus the constructors zMenu allows for its own classes of that annotation (for
     * example a {@link ButtonService} for a permissible loader).</p>
     *
     * <p>The entries are owned by your plugin and removed when it disables. {@code @AutoListener} classes are
     * registered as Bukkit listeners of your plugin, so Bukkit unregisters them when it disables.
     * {@code @AutoHook} and {@code @AutoFontImage} are not supported for addons, since zMenu's startup phases are
     * over: they are reported in {@link AutoRegistration#failures()} and ignored, as
     * are the name clashes; nothing is thrown for a class.</p>
     *
     * @param addon your plugin
     * @return what was registered and what failed
     * @throws IllegalArgumentException if {@code addon} is zMenu
     */
    @NotNull AutoRegistration registerAutoClasses(@NotNull Plugin addon);

    /**
     * Registers what an addon adds to zMenu through a {@link RegistrationContext} owned by the addon.
     * <p>
     * Called from the addon's {@code onLoad}, the callback runs once zMenu has registered its own types and before it reads
     * its patterns, inventories, dialogs, Bedrock forms and commands, so those can use what the addon adds from their
     * first load. Called later (from {@code onEnable}), it runs at once and the registries the addon gave a provider to
     * are reloaded. Everything registered through the context is removed or undone when the addon disables.
     * <pre>{@code
     * @Override
     * public void onLoad() {
     *     MenuPlugin zMenu = (MenuPlugin) getServer().getPluginManager().getPlugin("zMenu");
     *     zMenu.registerAddon(this, context -> {
     *         context.registry(Registries.BUTTON).register(new MyButtonLoader(this));
     *         context.registerAutoClasses();
     *     });
     * }
     * }</pre>
     *
     * @param addon    your plugin
     * @param callback what to register
     * @throws IllegalArgumentException if {@code addon} is zMenu
     */
    void registerAddon(@NotNull Plugin addon, @NotNull Consumer<RegistrationContext> callback);
}
