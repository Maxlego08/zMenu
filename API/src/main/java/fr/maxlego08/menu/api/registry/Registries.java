package fr.maxlego08.menu.api.registry;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.action.ActionLoader;
import fr.maxlego08.menu.api.animation.slot.Animation;
import fr.maxlego08.menu.api.animation.slot.SlotAnimationLoader;
import fr.maxlego08.menu.api.animation.title.TitleAnimationLoader;
import fr.maxlego08.menu.api.button.ButtonLoader;
import fr.maxlego08.menu.api.button.ButtonOptionType;
import fr.maxlego08.menu.api.command.argument.CommandArgumentType;
import fr.maxlego08.menu.api.bedrock.inventory.BedrockInventory;
import fr.maxlego08.menu.api.dialog.DialogActionLoader;
import fr.maxlego08.menu.api.dialog.canvas.CanvasElementLoader;
import fr.maxlego08.menu.api.dialog.canvas.CanvasPackTarget;
import fr.maxlego08.menu.api.dialog.canvas.GlyphProvider;
import fr.maxlego08.menu.api.dialog.canvas.source.CanvasSource;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.item.ItemStackSimilar;
import fr.maxlego08.menu.api.item.MaterialLoader;
import fr.maxlego08.menu.api.item.component.ItemComponentLoader;
import fr.maxlego08.menu.api.item.custom.mechanic.MechanicFactory;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuOption;
import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import fr.maxlego08.menu.api.menu.type.MenuType;
import fr.maxlego08.menu.api.menu.pattern.ActionPattern;
import fr.maxlego08.menu.api.menu.pattern.Pattern;
import fr.maxlego08.menu.api.requirement.PermissibleLoader;
import fr.maxlego08.menu.api.rule.MaterialTag;
import fr.maxlego08.menu.api.rule.RuleLoader;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.storage.spi.StorageProvider;
import fr.maxlego08.menu.api.text.TextTag;
import fr.maxlego08.menu.api.text.placeholder.ZMenuPlaceholder;

/**
 * The registries of zMenu, by {@link RegistryType}. Read them with {@link RegistryAccess#registry(RegistryType)};
 * write in the open ones through {@link RegistrationContext#registry(RegistryType)}.
 */
public final class Registries {
    /**
     * The slot animation types a button can use, by their {@code type}.
     */
    public static final RegistryType<SlotAnimationLoader> SLOT_ANIMATION = RegistryType.createOpen(ZMenuKeys.key("slot_animation"), SlotAnimationLoader.class);

    /**
     * The menus loaded by zMenu and its addons, by key. Reloaded with zMenu.
     */
    public static final RegistryType<Menu> INVENTORY = RegistryType.createReloadable(ZMenuKeys.key("inventory"), Menu.class);

    /**
     * The named animations of menus, by key. Reloaded with zMenu.
     */
    public static final RegistryType<Animation> ANIMATION = RegistryType.createReloadable(ZMenuKeys.key("animation"), Animation.class);

    /**
     * The requirement types a menu can use, by their {@code type}: {@code permission}, {@code placeholder}...
     */
    public static final RegistryType<PermissibleLoader> PERMISSIBLE = RegistryType.createOpen(ZMenuKeys.key("permissible"), PermissibleLoader.class);

    /**
     * The action types a menu can run, by their {@code type}: {@code message}, {@code console_command}...
     */
    public static final RegistryType<ActionLoader> ACTION = RegistryType.createOpen(ZMenuKeys.key("action"), ActionLoader.class);

    /**
     * The button types a menu can use, by their {@code type}: {@code next}, {@code inventory}...
     */
    public static final RegistryType<ButtonLoader> BUTTON = RegistryType.createOpen(ZMenuKeys.key("button"), ButtonLoader.class);

    /**
     * The item rule types, by their {@code type}: {@code material}, {@code tag}, {@code and}...
     */
    public static final RegistryType<RuleLoader> RULE = RegistryType.createOpen(ZMenuKeys.key("rule"), RuleLoader.class);

    /**
     * The ways to compare two items, by name: {@code full}, {@code material}, {@code lore}...
     */
    public static final RegistryType<ItemStackSimilar> ITEM_VERIFICATION = RegistryType.createOpen(ZMenuKeys.key("item_verification"), ItemStackSimilar.class);

    /**
     * The loaders of items from other plugins, by the prefix of a material: {@code itemsadder},
     * {@code hdb}, {@code base64}...
     */
    public static final RegistryType<MaterialLoader> MATERIAL_LOADER = RegistryType.createOpen(ZMenuKeys.key("material_loader"), MaterialLoader.class);

    /**
     * The item components an item can set, by name: {@code minecraft:lore} (also {@code lore}),
     * {@code myplugin:glow}...
     */
    public static final RegistryType<ItemComponentLoader> ITEM_COMPONENT = RegistryType.createOpen(ZMenuKeys.key("item_component"), ItemComponentLoader.class);

    /**
     * The Brigadier argument types a custom command argument can have, by their {@code type}: {@code player},
     * {@code integer}, {@code location}...
     */
    public static final RegistryType<CommandArgumentType> COMMAND_ARGUMENT_TYPE = RegistryType.createOpen(ZMenuKeys.key("command_argument_type"), CommandArgumentType.class);

    /**
     * The mechanics a custom item can have, by their id: {@code itemjoin}, {@code on-click}...
     */
    public static final RegistryType<MechanicFactory<?>> MECHANIC = RegistryType.<MechanicFactory<?>>createOpen(ZMenuKeys.key("mechanic"), MechanicFactory.class);

    /**
     * The options added to every button, such as zMenuPlus's {@code error-item}.
     */
    public static final RegistryType<ButtonOptionType> BUTTON_OPTION = RegistryType.createOpen(ZMenuKeys.key("button_option"), ButtonOptionType.class);

    /**
     * The options read from every menu file (chest menus, dialogs, Bedrock forms), such as zMenuPlus's conditional
     * names and slot animations.
     */
    public static final RegistryType<MenuOption> MENU_OPTION = RegistryType.createOpen(ZMenuKeys.key("menu_option"), MenuOption.class);

    /**
     * The kinds of chest-like menus, {@code zmenu:chest} and {@code zmenu:anvil} built in, chosen by a menu file's
     * {@code menu-type} or its inventory {@code type}.
     */
    /**
     * How a menu with {@code clear-inventory} empties the player inventory: {@code zmenu:default} built in,
     * {@code zmenu:packet_event} with PacketEvents. Chosen by a menu file's {@code clear-inventory-type}.
     */
    public static final RegistryType<ClearInventoryMode> CLEAR_INVENTORY_MODE = RegistryType.createOpen(ZMenuKeys.key("clear_inventory_mode"), ClearInventoryMode.class);

    /**
     * The menu types an inventory file can name, each shown in a Bukkit inventory type.
     */
    public static final RegistryType<MenuType> MENU_TYPE = RegistryType.createOpen(ZMenuKeys.key("menu_type"), MenuType.class);

    /**
     * The sources of the images a dialog canvas can draw, by the prefix of a glyph reference:
     * {@code zmenu}, {@code minecraft}, {@code nexo}, {@code itemsadder}, {@code craftengine}...
     */
    public static final RegistryType<GlyphProvider> GLYPH_PROVIDER = RegistryType.createOpen(ZMenuKeys.key("glyph_provider"), GlyphProvider.class);

    /**
     * The ways to deliver the resource pack of dialog canvases, by name: {@code nexo},
     * {@code itemsadder}, {@code craftengine}...
     */
    public static final RegistryType<CanvasPackTarget> CANVAS_PACK_TARGET = RegistryType.createOpen(ZMenuKeys.key("canvas_pack_target"), CanvasPackTarget.class);

    /**
     * The element types a dialog canvas can draw, by their {@code type}: {@code image}, {@code text}...
     */
    public static final RegistryType<CanvasElementLoader> CANVAS_ELEMENT = RegistryType.createOpen(ZMenuKeys.key("canvas_element"), CanvasElementLoader.class);

    /**
     * The entries plugins give to canvas lists, by key: {@code entries: { source: "myhomes:homes" }}.
     */
    public static final RegistryType<CanvasSource> CANVAS_SOURCE = RegistryType.createOpen(ZMenuKeys.key("canvas_source"), CanvasSource.class);

    /**
     * The action types a dialog can run, by their {@code type}.
     */
    public static final RegistryType<DialogActionLoader> DIALOG_ACTION = RegistryType.createOpen(ZMenuKeys.key("dialog_action"), DialogActionLoader.class);

    /**
     * The backends zMenu can keep its data in, by the key {@code storage-type} names: {@code zmenu:sql},
     * {@code zmenu:memory}, or a backend an addon registers in {@code onLoad}.
     */
    public static final RegistryType<StorageProvider> STORAGE_PROVIDER = RegistryType.createOpen(ZMenuKeys.key("storage_provider"), StorageProvider.class);

    /**
     * The providers of animated inventory titles, by the {@code title-animation.plugin} of a menu:
     * {@code packet-events} ({@code zmenu:packet_events}). A menu that names none uses the first one.
     */
    public static final RegistryType<TitleAnimationLoader> TITLE_ANIMATION = RegistryType.createOpen(ZMenuKeys.key("title_animation"), TitleAnimationLoader.class);

    /**
     * The material tags the {@code tag} rule can check, by name: {@code WOOL} ({@code zmenu:wool}),
     * {@code logs}... zMenu registers every material tag of {@link org.bukkit.Tag}.
     */
    public static final RegistryType<MaterialTag> MATERIAL_TAG = RegistryType.createOpen(ZMenuKeys.key("material_tag"), MaterialTag.class);

    /**
     * MiniMessage tags added to zMenu's text engine ({@link TextTag}): they work in every text zMenu formats while they
     * are registered, and go when their owner disables.
     */
    public static final RegistryType<TextTag> TEXT_TAG =RegistryType.createOpen(ZMenuKeys.key("text_tag"), TextTag.class);

    /**
     * The {@code %zmenu_<name>...%} placeholders, by name ({@code zmenu:player_}): zMenu's, and the ones addons
     * register. {@link fr.maxlego08.menu.api.text.placeholder.PlaceholderService} resolves them.
     */
    public static final RegistryType<ZMenuPlaceholder> PLACEHOLDER = RegistryType.createOpen(ZMenuKeys.key("placeholder"), ZMenuPlaceholder.class);

    /**
     * The patterns menus can use, by their {@code name}: zMenu's {@code patterns} folder and the ones registered from
     * code with {@link fr.maxlego08.menu.api.menu.pattern.PatternManager#registerPattern}. Reloaded with zMenu.
     */
    public static final RegistryType<Pattern> PATTERN =RegistryType.createReloadable(ZMenuKeys.key("pattern"), Pattern.class);

    /**
     * The action patterns, by their {@code name}: zMenu's {@code actions_patterns} folder and the ones registered from
     * code with {@link fr.maxlego08.menu.api.menu.pattern.PatternManager#registerActionPattern}. Reloaded with zMenu.
     */
    public static final RegistryType<ActionPattern> ACTION_PATTERN = RegistryType.createReloadable(ZMenuKeys.key("action_pattern"), ActionPattern.class);

    /**
     * The dialogs of zMenu's {@code dialogs} folder, by key: {@code zmenu:<file>}, or {@code zmenu:<path>} for a file of a
     * sub folder. Empty on a server without dialogs. Dialogs other plugins load are not in it. Reloaded with zMenu.
     */
    public static final RegistryType<DialogInventory> DIALOG = RegistryType.createReloadable(ZMenuKeys.key("dialog"), DialogInventory.class);

    /**
     * The Bedrock forms of zMenu's {@code bedrock} folder, by key, as {@link #DIALOG}. Empty without Geyser or
     * Floodgate. Forms other plugins load are not in it. Reloaded with zMenu.
     */
    public static final RegistryType<BedrockInventory<?, ?, ?>> BEDROCK_INVENTORY =
            RegistryType.<BedrockInventory<?, ?, ?>>createReloadable(ZMenuKeys.key("bedrock_inventory"), BedrockInventory.class);

    /**
     * The settings plugins registered with {@link fr.maxlego08.menu.api.settings.SettingsService#register}, by
     * {@code <plugin>:<schema id>}. Removed when their plugin disables.
     */
    public static final RegistryType<Settings> SETTINGS = RegistryType.createOpen(ZMenuKeys.key("settings"), Settings.class);

    private Registries() {
    }
}
