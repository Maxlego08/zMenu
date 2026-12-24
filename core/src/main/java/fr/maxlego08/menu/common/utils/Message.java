package fr.maxlego08.menu.common.utils;

import fr.maxlego08.menu.api.text.MessageType;
import fr.maxlego08.menu.api.text.TextService;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * zMenu's messages: the key of each one in {@code messages.yml}, its English text and where it is shown. Immutable:
 * what the server's {@code messages.yml} says is read by {@link fr.maxlego08.menu.save.MessageLoader} into
 * {@link Messages}, which holds the compiled templates, and messages are sent with {@link MessageUtils} and
 * {@link fr.maxlego08.menu.api.text.Placeholders}.
 */
public enum Message {

    PREFIX("&8(&6zMenu&8) "),
    AND("and"),

    VINVENTORY_ERROR("&cUnable to open inventory, internal error occurred. &8(&7Inventory ID: %id%&8)"),

    TIME_YEAR("%years% %year% %months% %month% %days% %day% %hours% %hour% %minutes% %minute% %seconds% %second%"),
    TIME_MONTH("%months% %month% %days% %day% %hours% %hour% %minutes% %minute% %seconds% %second%"),
    TIME_DAY("%days% %day% %hours% %hour% %minutes% %minute% %seconds% %second%"),
    TIME_HOUR("%hours% %hour% %minutes% %minute% %seconds% %second%"),
    TIME_HOUR_SIMPLE("%hours%:%minutes%:%seconds%"),
    TIME_MINUTE("%minutes% %minute% %seconds% %second%"),
    TIME_SECOND("%seconds% %second%"),

    FORMAT_SECOND("second"),
    FORMAT_SECONDS("seconds"),

    FORMAT_MINUTE("minute"),
    FORMAT_MINUTES("minutes"),

    FORMAT_HOUR("hour"),
    FORMAT_HOURS("hours"),

    FORMAT_DAY("d"),
    FORMAT_DAYS("days"),

    FORMAT_MONTH("m"),
    FORMAT_MONTHS("months"),

    FORMAT_YEAR("y"),
    FORMAT_YEARS("years"),

    COMMAND_SYNTAX_ERROR("&cYou must execute the command like this&7: &a%syntax%"),
    COMMAND_NO_PERMISSION("&cYou do not have permission to run this command."),
    COMMAND_NO_CONSOLE("&cOnly one player can execute this command."),
    COMMAND_NO_ARG("&cImpossible to find the command with its arguments."),
    COMMAND_SYNTAX_HELP("&f%syntax% &7» &7%description%"),
    COMMAND_PLAYER_NOT_FOUND("&cUnable to find the player &f%player%&c."),
    COMMAND_PLAYER_NOT_ONLINE("&cThe player you named is not online."),
    DOCUMENTATION_INFORMATION("&7Documentation&8: &fhttps://docs.zmenu.dev/"),
    DOCUMENTATION_INFORMATION_LINK("&7Documentation&8: &f%link%"),
    ADDONS_INFORMATION("&7Official addons :"),
    ADDONS_LINE("<white> - <yellow>%plugin%<white>: made by <red>%author% <click:open_url:'%url%'><green>%url%</green></click><white> (%price%)"),

    INVENTORY_NOT_FOUND("&cUnable to find the &f%toName% &cinventory in the &f%name%&c inventory."),
    INVENTORY_OPEN_OTHER("&aYou have just opened the inventory &f%name%&a to the &3%player%&a."),
    INVENTORY_OPEN_SUCCESS("&aYou have just opened the inventory &f%name%&a."),
    INVENTORY_OPEN_ERROR_INVENTORY("&cImpossible to find the inventory &f%name%&c."),
    INVENTORY_OPEN_ERROR_NO_MAIN_MENU("&cThis server has no main menu."),
    INVENTORY_OPEN_ERROR_COMMAND("&cImpossible to find the command &f%name%&c."),
    INVENTORY_OPEN_ERROR_PLAYER("&cUnable to find the player, please specify."),
    INVENTORY_OPEN_ERROR_CONSOLE("&cOnly one player can open an inventory."),
    INVENTORY_OPEN_ITEM_ERROR("&cInventory &f%name%&c doesn't have open item."),
    INVENTORY_OPEN_ITEM_NO_USES("&cThe open item of &f%name%&c has no limited number of uses."),
    INVENTORY_OPEN_ITEM_SUCCESS("&aYou have just given the open item to the player &f%name%&a."),

    DIALOG_OPEN_SUCCESS("&aYou have just opened the dialog &f%name%&a."),
    DIALOG_OPEN_SUCCESS_OTHER("&aYou have just opened the dialog &f%name%&a to the &3%player%&a."),
    DIALOG_OPEN_ERROR_NOT_FOUND("&cImpossible to find the dialog &f%name%&c."),
    DIALOG_OPEN_ERROR_CONSOLE("&cOnly one player can open a dialog."),
    DIALOG_NOT_SUPPORTED("&cYour Minecraft version does not support this menu, you need at least &f%version%&c."),
    DIALOG_CANVAS_DISABLED("&cDialog canvases are not enabled on this server."),
    DIALOG_CANVAS_INFO(
            "&fDialog canvases",
            "&7Pack target: &f%target%",
            "&7Pack: &f%pack%",
            "&7Canvases: &f%canvases% &7in &f%dialogs% &7dialogs, &f%static% &7drawn once for every player",
            "&7Problems: &f%problems%"
    ),
    DIALOG_CANVAS_PROBLEM("&e%dialog% &8» &7%problem%"),
    DIALOG_CANVAS_PLAYER(
            "&fPlayer &b%player%",
            "&7Client: &f%version%&7, Bedrock: &f%bedrock%",
            "&7Resource pack: &f%pack%",
            "&7Sees canvases: &f%canvas%",
            "&7Canvas state: &f%state%"
    ),

    BEDROCK_OPEN_SUCCESS("&aYou have just opened the bedrock inventory &f%name%&a."),
    BEDROCK_OPEN_SUCCESS_OTHER("&aYou have just opened the bedrock inventory &f%name%&a to the &3%player%&a."),
    BEDROCK_OPEN_ERROR_NOT_FOUND("&cImpossible to find the bedrock inventory &f%name%&c."),
    BEDROCK_OPEN_ERROR_NOT_BEDROCK_PLAYER("&cOnly one bedrock player can open a bedrock inventory."),
    BEDROCK_OPEN_ERROR_CONSOLE("&cOnly one player can open a bedrock inventory."),

    RELOAD("&aYou have just reloaded the configuration files. &8(&7%inventories% inventories&8)"),
    RELOAD_INVENTORY("&aYou have just reloaded the inventories files. &8(&7%inventories% inventories&8)"),
    RELOAD_DIALOGS("&aYou have just reloaded the dialogs files. &8(&7%dialogs% dialogs&8)"),
    RELOAD_BEDROCK("&aYou have just reloaded the bedrock inventory files. &8(&7%bedrock% bedrocks&8)"),
    RELOAD_INVENTORY_FILE("&aYou have just reloaded the inventory &f%name%&a."),
    RELOAD_COMMAND("&aYou have just reloaded the commands files."),
    RELOAD_COMMAND_FILE("&aYou have just reloaded the command &f%name%&a."),
    RELOAD_COMMAND_ERROR("&cIt is not possible to reload the command &f%name%&c."),
    RELOAD_FILES("&aYou have just reloaded config.json and messages.yml files."),

    DUMPLOG_SUCCESS("&aYou have just generated a dumplog file, please send this link to support: <click:open_url:'%url%'><green>%url%</green></click>"),
    DUMPLOG_ERROR("&cAn error occurred while generating the dumplog file, %error%."),

    GIVE_ITEM_NOT_FOUND("&cItem with ID &f%itemId%&c does not exist."),
    GIVE_ITEM_SUCCESS_SELF("&aYou have received the item &f%itemId%&a."),
    GIVE_ITEM_SUCCESS_OTHER("&aYou have given the item &f%itemId%&a to &3%player%&a."),

    ANIMATION_RESET_ALL("&aThe animations of &f%player% &awill all play again."),
    ANIMATION_RESET_ONE("&aThe animation of &f%menu% &awill play again for &f%player%&a."),

    PLAYERS_DATA_CLEAR_ALL("&aYou have just deleted the datas of all the players."),
    PLAYERS_DATA_CLEAR_PLAYER("&aYou have just deleted the player's data &f%player%&a."),

    PLAYERS_DATA_SET("&aYou have just added a data for the &b%player% &a with the &f%key%&a."),
    PLAYERS_DATA_ADD("&aYou have just added a data for the &b%player% &a with the &f%key%&a."),
    PLAYERS_DATA_SUBTRACT("&aYou have just subtract a data for the &b%player% &a with the &f%key%&a."),
    PLAYERS_DATA_KEYS_SUCCESS("&aPlayer's Key &f%player%&8: &7%keys%"),
    PLAYERS_DATA_KEYS_EMPTY("&cThe &f%player% &chas no key."),
    PLAYERS_DATA_GET_SUCCESS(
            "&fKey&8: &7%key%",
            "&fExpired at (timestamp)&8: &7%expiredAt%",
            "&fValue&8: &7%value%"
    ),
    PLAYERS_DATA_GET_ERROR("&cCannot find the key &f%key%&c."),
    VARIABLES_GET_SUCCESS("&f%scope% &7%key%&8: &f%value% &8(&7expires&8: &f%expiredAt%&8)"),
    VARIABLES_GET_ERROR("&cThe %scope% variable &f%key% &cdoes not exist."),
    VARIABLES_SET("&aThe %scope% variable &f%key% &ais now &f%value%&a."),
    VARIABLES_CHANGED("&aThe %scope% variable &f%key% &ais now &f%value%&a."),
    VARIABLES_REMOVE("&aThe %scope% variable &f%key% &awas removed."),
    VARIABLES_KEYS_SUCCESS("&a%scope% variables&8: &7%keys%"),
    VARIABLES_KEYS_EMPTY("&cThere is no %scope% variable."),
    VARIABLES_SCOPE_ERROR("&cUnknown scope &f%scope%&c, use &fserver &cor &fglobal&c."),
    VARIABLES_NUMBER_ERROR("&f%value% &cis not a number."),
    STORAGE_MIGRATE_CONFIRM("&cThis copies every zMenu data to &f%target%&c, over the values it already has. Do it with no player online. Run the command again within 30 seconds to confirm."),
    STORAGE_MIGRATE_START("&7Copying the zMenu data to &f%target%&7..."),
    STORAGE_MIGRATE_PROGRESS("&8- &7%step%"),
    STORAGE_MIGRATE_DONE("&aCopied &f%variables% &avariables, &f%inventories% &asaved inventories, &f%worlds% &avisited worlds and &f%animations% &aplayed animations to &f%target%&a. Set &fstorage-type: %target% &ain config.yml and restart to use it."),
    STORAGE_MIGRATE_ERROR("&cUnable to copy the data to &f%target%&c: &f%error%"),
    INVENTORY_INSPECT_HEADER("&7What zMenu keeps for &f%player%&7:"),
    INVENTORY_INSPECT_EMPTIED("&8- &7Inventory emptied by &f%mode% &7on &f%server% &7%age% minutes ago: &f%slots% &7items stored, &f%stash% &7set aside"),
    INVENTORY_INSPECT_NOT_EMPTIED("&8- &7Inventory not emptied"),
    INVENTORY_INSPECT_PENDING("&8- &7Pending (no room yet): &f%amount% &7stacks"),
    INVENTORY_INSPECT_QUARANTINED("&8- &7Unreadable items: &f%amount%"),
    INVENTORY_INSPECT_SET_ASIDE("&8- &7Kept aside as &f%key%&7: &f%amount% &7stacks"),
    INVENTORY_INSPECT_SET_ASIDE_UNREADABLE("&8- &7Kept aside as &f%key%&7: cannot be read by this version of zMenu"),
    INVENTORY_RESTORE_CONFIRM("&cRecords kept aside as suspected duplicates may give items a second time. Check &f/zm inventory inspect %player% &cand the files of &fplugins/zMenu/recovery&c, then run the command again within 30 seconds to confirm."),
    INVENTORY_RESTORE_DONE("&aGave &f%given% &astacks back to &f%player%&a; &f%pending% &adid not fit and are pending, &f%unreadable% &astill cannot be read."),
    INVENTORY_RESTORE_UNKNOWN("&cUnknown kind &f%what%&c, use &faside&c, &fquarantine &cor &fpending&c."),
    INVENTORY_CLAIM_DONE("&aYou got back &f%given% &astacks; &f%pending% &aare still kept until you have room."),
    INVENTORY_CLAIM_NOTHING("&7Nothing is kept for you."),
    CLEAR_INVENTORY_PENDING("&7Your inventory is full: &f%amount% &7items are kept for you and given back as soon as you have room."),
    CLEAR_INVENTORY_PENDING_GIVEN("&aYou got back &f%amount% &aitems kept for you."),
    CLEAR_INVENTORY_QUARANTINED("&c%amount% of your items could not be read back. They are kept safe in your data, contact a staff member."),
    PLAYERS_DATA_LOAD_ERROR("&cYour zMenu data could not be loaded. Please reconnect."),
    PLAYERS_DATA_LOAD_FAILED("&cUnable to load the data of &b%player%&c, check the console."),
    PLAYERS_DATA_REMOVE_SUCCESS("&aYou have just deleted the key &f%key% &ffor &b%player%&a."),
    PLAYERS_DATA_REMOVE_ALL_SUCCESS("&aYou have just deleted all key's &b%key%&a."),
    PLAYERS_DATA_REMOVE_ERROR("&cCannot find the key &f%key%&c."),
    PLAYERS_DATA_CONVERT_SUCCESS("&aYou have just converted the datas&a."),
    PLAYERS_DATA_CONVERT_CONFIRM("&cAre you sure you want to convert the datas ? Re-run the command to confirm."),

    WEBSITE_LOGIN_ERROR_TOKEN("&cYour token seems invalid, please try again."),
    WEBSITE_LOGIN_ERROR_ALREADY("&cYou are already connected to the site."),
    WEBSITE_LOGIN_ERROR_INFO("&cAn error occurred during your connection, please try again."),
    WEBSITE_LOGIN_PROCESS("&7Connection in progress, please wait."),
    WEBSITE_LOGIN_SUCCESS("&aYou have successfully connected to the site.", "&aYou can now access your purchased resources and the inventory editor."),
    WEBSITE_NOT_CONNECT("&cYou need to log into the site before you can do that."),
    WEBSITE_ALREADY_INVENTORY("&cYou are already performing this action, please wait."),
    WEBSITE_MARKETPLACE_WAIT("&7Download resources, please wait before opening inventory."),
    WEBSITE_INVENTORY_WAIT("&7Download inventory &f%name%&7, please wait before opening inventory."),
    WEBSITE_INVENTORY_EXIST("&cThe inventory already exists. Unable to download."),
    WEBSITE_INVENTORY_SUCCESS("&aInventory &f%name%&a download successfully. &8(&7use /zm reload to load this inventory&8)"),
    WEBSITE_INVENTORY_ERROR("&cAn error occurred while downloading the file."),
    WEBSITE_MARKETPLACE_ERROR("&cUnable to retrieve data from the site, please try again."),
    WEBSITE_DISCONNECT_SUCCESS("&cYou have just deleted the link to the site."),
    WEBSITE_DISCONNECT_ERROR("&cYou are not connected to the site."),

    WEBSITE_SYNC_PAIR_START("&7Linking your server, please wait..."),
    WEBSITE_SYNC_PAIR_CODE("&aOpen &f<click:open_url:'%url%'>%url%</click>&a and enter the code &f&l<click:copy_to_clipboard:'%code%'>%code%</click>&a to authorize this server.", "&7Once approved, run &f<hover:show_text:'&7Run this command'><click:run_command:'/zmenu website login'>/zmenu website login</click></hover>&7 to open the live link."),
    WEBSITE_SYNC_PAIR_PENDING("&7A pairing is already in progress, please wait."),
    WEBSITE_SYNC_PAIR_SUCCESS("&aServer linked successfully!"),
    WEBSITE_SYNC_PAIR_EXPIRED("&cThe pairing code expired or was already used. Run &f<hover:show_text:'&7Run this command'><click:run_command:'/zmenu website login'>/zmenu website login</click></hover>&c again."),
    WEBSITE_SYNC_PAIR_ERROR("&cAn error occurred while linking your server, please try again."),
    WEBSITE_SYNC_ALREADY_LINKED("&cThis server is already linked. Use &f<hover:show_text:'&7Run this command'><click:run_command:'/zmenu website connect'>/zmenu website connect</click></hover>&c."),
    WEBSITE_SYNC_NOT_LINKED("&cThis server is not linked yet. Run &f<hover:show_text:'&7Run this command'><click:run_command:'/zmenu website login'>/zmenu website login</click></hover>&c first."),
    WEBSITE_SYNC_NO_RELAY("&eServer linked, but the website has no live relay configured yet.", "&7Live sync will work once the site admin sets up the realtime server (Pusher/Soketi)."),
    WEBSITE_SYNC_CONNECTING("&7Opening the live connection, please wait..."),
    WEBSITE_SYNC_CONNECTED("&aLive sync connected. Inventories pushed from the website will reload automatically."),
    WEBSITE_SYNC_ALREADY_CONNECTED("&cThe live connection is already open."),
    WEBSITE_SYNC_CONNECT_ERROR("&cCould not open the live connection, please try again."),
    WEBSITE_SYNC_AUTH_FAILED("&cThe live channel could not be authenticated. Try re-linking with &f<hover:show_text:'&7Run this command'><click:run_command:'/zmenu website login'>/zmenu website login</click></hover>&c."),
    WEBSITE_SYNC_DISCONNECTED("&cLive sync disconnected."),
    WEBSITE_SYNC_UNLINKED("&aThis server was unlinked from the website. Run &f<hover:show_text:'&7Run this command'><click:run_command:'/zmenu website login'>/zmenu website login</click></hover>&a to link again."),
    WEBSITE_SYNC_NOT_CONNECTED("&cThe live sync is not active."),
    WEBSITE_SYNC_APPLIED("&aInventory &f%name%&a was synced and reloaded from the website."),
    WEBSITE_SYNC_APPLY_ERROR("&cFailed to apply the synced inventory &f%name%&c (rolled back)."),
    WEBSITE_SYNC_OPENED("&aInventory &f%name%&a was opened for &f%player%&a."),
    WEBSITE_SYNC_OPEN_OFFLINE("&e%player%&e is not online, the synced inventory &f%name%&e was not opened."),
    WEBSITE_DOWNLOAD_ERROR_TYPE("&cThe link is not a yml file."),
    WEBSITE_DOWNLOAD_ERROR_NAME("&cCannot find file name."),
    WEBSITE_DOWNLOAD_ERROR_CONSOLE("&cAn error has occurred, look at the console."),
    WEBSITE_DOWNLOAD_START("&7Start downloading inventory, please wait."),
    WEBSITE_DOWNLOAD_ERROR_HOST("&cDownload rejected: &7%host% &cis not allowed. &8(&7Allowed: &f%allowed%&8)"),
    WEBSITE_COMMANDS(
            "&7/zm website login &8- &fLogin to the website",
            "&7/zm website connect &8- &fConnect to the website",
            "&7/zm website unlink &8- &fUnlink from the website",
            "&7/zm website download &8- &fDownload an inventory"
    ),

    PLACEHOLDER_NEVER("never"),

    LIST_EMPTY("&cNo inventory of available."),
    LIST_INFO("&fInventories of &a%plugin% &8(&7%amount%&8): &7%inventories%"),

    INVENTORY_CREATE_ERROR_SIZE("&cThe inventory size should be included in 9 and 54."),
    INVENTORY_CREATE_ERROR_ALREADY("&cThe file &f%name%&c already exist."),
    INVENTORY_CREATE_ERROR_EXCEPTION("&cAn error has occurred&8: &f%error%"),
    INVENTORY_CREATE_ERROR_PATH("&cThe file &f%name%&c must be inside the &finventories&c folder."),
    INVENTORY_CREATE_SUCCESS("&aYou have just created the inventory &f%name%&a."),

    SAVE_ERROR_EMPTY("&cYou must have an item in hand to save this item."),
    SAVE_ERROR_NAME("&cThe name already exists for this item, please select another one."),
    SAVE_ERROR_TYPE("&cCannot find save type."),
    SAVE_SUCCESS("&aYou just saved the item &f%name%&a."),
    SAVE_BASE64_FALLBACK("&eThe item &f%name%&e was saved as base64, because these components cannot be written as YAML yet: &f%components%&e."),
    CLICK_COOLDOWN(MessageType.ACTION, "&cPlease wait a little between two clicks."),
    CURRENCY_NOT_ENOUGH("&cYou cannot afford this."),
    CURRENCY_ERROR("&cThe transaction could not be completed, nothing was taken."),


    GLOBAL_PLACEHOLDER_NOT_FOUND("&cGlobal placeholder not found."),

    SETTINGS_EDITOR_OTHER("Other"),
    SETTINGS_EDITOR_FILE("<gray>File: <white>%file%"),
    SETTINGS_EDITOR_PENDING("<aqua>%count% pending change(s), not applied yet."),
    SETTINGS_EDITOR_FILE_PROBLEMS("<gold>%count% problem(s) in the file:"),
    SETTINGS_EDITOR_FILE_PROBLEM("<gold> - %problem%"),
    SETTINGS_EDITOR_FILE_PROBLEMS_MORE("<gold> - and %count% more, see the console"),
    SETTINGS_EDITOR_CATEGORY_PENDING("%label% <aqua>(%count%)"),
    SETTINGS_EDITOR_REVIEW_COUNT("<green>Review changes (%count%)"),
    SETTINGS_EDITOR_REVIEW("<green>Review changes"),
    SETTINGS_EDITOR_REVIEW_TOOLTIP("See and apply the pending changes"),
    SETTINGS_EDITOR_CLOSE("Close"),
    SETTINGS_EDITOR_CLOSE_TOOLTIP("Pending changes are kept until you leave the server"),
    SETTINGS_EDITOR_PREVIOUS("◀ Previous"),
    SETTINGS_EDITOR_NEXT("Next ▶"),
    SETTINGS_EDITOR_RESET("<yellow>Reset to defaults"),
    SETTINGS_EDITOR_RESET_TOOLTIP("Puts the settings of this page back to their default value"),
    SETTINGS_EDITOR_BACK("Back"),
    SETTINGS_EDITOR_BACK_TOOLTIP("Keeps your changes as pending"),
    SETTINGS_EDITOR_PAGE_TITLE("%title% <dark_gray>›</dark_gray> %category%"),
    SETTINGS_EDITOR_PAGE_NUMBER("%title% <gray>%page%/%pages%"),
    SETTINGS_EDITOR_HOVER_HINT("<dark_gray>Hover the name of a setting for what it does."),
    SETTINGS_EDITOR_CHANGED(" <aqua>[changed]</aqua>"),
    SETTINGS_EDITOR_RELOAD(" <gold>[reload]</gold>"),
    SETTINGS_EDITOR_RESTART(" <red>[restart]</red>"),
    SETTINGS_EDITOR_LABEL("<white>%label%</white>%badges%"),
    SETTINGS_EDITOR_LABEL_ERROR(" <red>✘ %problem%</red>"),
    SETTINGS_EDITOR_LABEL_FILE_PROBLEM(" <gold>⚠ in the file: %problem%</gold>"),
    SETTINGS_EDITOR_LOCKED("<white>%label%</white>%badges% <dark_gray>[locked]</dark_gray> <gray>%value%"),
    SETTINGS_EDITOR_SENSITIVE("<dark_gray>Sensitive: change it in the file or from the console."),
    SETTINGS_EDITOR_TOOLTIP_HINT("<gray>%hint%"),
    SETTINGS_EDITOR_TOOLTIP_ERROR("<red>✘ %problem%"),
    SETTINGS_EDITOR_TOOLTIP_FILE_PROBLEM("<gold>⚠ In the file: %problem%"),
    SETTINGS_EDITOR_TOOLTIP_RELOAD("<gold>Takes effect after /zm reload."),
    SETTINGS_EDITOR_TOOLTIP_RESTART("<red>Takes effect after a restart."),
    SETTINGS_EDITOR_TOOLTIP_MENUS("<aqua>Menus can change it in their settings section: %count% do."),
    SETTINGS_EDITOR_TOOLTIP_PATH("<dark_gray>%path%, default %default%"),
    SETTINGS_EDITOR_REVIEW_TITLE("%title% <dark_gray>›</dark_gray> Review"),
    SETTINGS_EDITOR_NO_CHANGE("<gray>No pending change."),
    SETTINGS_EDITOR_CHANGE("<white>%label%</white> <dark_gray>%path%</dark_gray>: <red>%old%</red> → <green>%new%</green>%badges%"),
    SETTINGS_EDITOR_NOT_ALLOWED(" <red>[not allowed]</red>"),
    SETTINGS_EDITOR_APPLY("<green>Apply"),
    SETTINGS_EDITOR_APPLY_TOOLTIP("Writes the changes in the file and applies them"),
    SETTINGS_EDITOR_DISCARD("<red>Discard all"),
    SETTINGS_EDITOR_DISCARD_TOOLTIP("Forgets every pending change"),
    SETTINGS_EDITOR_SAVED("<green>%count% setting(s) saved to the file."),
    SETTINGS_EDITOR_AFTER_RELOAD("<gold>%label%: takes effect after a reload."),
    SETTINGS_EDITOR_AFTER_RESTART("<red>%label%: takes effect after a restart."),
    SETTINGS_EDITOR_RELOAD_NOW("<gold>Reload now"),
    SETTINGS_EDITOR_BACK_TO_SETTINGS("Back to the settings"),
    SETTINGS_EDITOR_BACK_TO_REVIEW("Back to the review"),
    SETTINGS_EDITOR_ERROR("<red>%message%"),
    SETTINGS_EDITOR_CONFLICT_KEPT("<gray>Your changes are kept: read the file again, then review them against the current values."),
    SETTINGS_EDITOR_READ_AND_REVIEW("<yellow>Read the file and review"),

    SETTINGS_COMMAND_UNKNOWN_SETTINGS("<red>No settings named %name%. <gray>Known: %known%"),
    SETTINGS_COMMAND_UNKNOWN_SETTING("<red>%settings% has no setting %name%."),
    SETTINGS_COMMAND_NOT_VISIBLE("<red>You may not see this setting."),
    SETTINGS_COMMAND_CHANGED("<green>%path%</green>: <red>%old%</red> → <green>%new%</green>%effect%"),
    SETTINGS_COMMAND_AFTER_RELOAD(" <gold>(takes effect after /zm reload)"),
    SETTINGS_COMMAND_AFTER_RESTART(" <red>(takes effect after a restart)"),
    SETTINGS_COMMAND_NO_CHANGE("<gray>Nothing changed: it already has this value."),
    SETTINGS_COMMAND_ERROR("<red>%message%"),
    SETTINGS_COMMAND_PROBLEM("<red>%path%: %problem%"),
    SETTINGS_COMMAND_LIST_HINT("<gray>Separate the entries of a list with \\n, or use add and remove."),
    SETTINGS_COMMAND_NOT_A_LIST("<red>%path% is not a list: use set."),
    SETTINGS_COMMAND_ALREADY_HAS("<red>%path% already has %value%."),
    SETTINGS_COMMAND_DOES_NOT_HAVE("<red>%path% has no %value%."),
    SETTINGS_COMMAND_HEADER("<gold>%settings%</gold> <gray>(%file%)"),
    SETTINGS_COMMAND_CATEGORY("<yellow>%category%"),
    SETTINGS_COMMAND_VALUE(" <white>%path%</white> <gray>=</gray> %value%%badges%"),
    SETTINGS_COMMAND_FILE_PROBLEM_MARK(" <gold>⚠"),
    SETTINGS_COMMAND_DETAILS("<white>%label%</white> <dark_gray>%path%"),
    SETTINGS_COMMAND_DETAILS_VALUE("<gray>Value: <white>%value%</white>, default: <white>%default%</white>, type: %type%%badges%"),
    SETTINGS_COMMAND_SENSITIVE(" <red>[sensitive]"),
    SETTINGS_COMMAND_FILE_PROBLEM("<gold>⚠ In the file: %problem%"),
    SETTINGS_COMMAND_RELOADED("<green>%file% read again."),
    SETTINGS_COMMAND_RELOADED_PROBLEMS("<green>%file% read again, <gold>%count% problem(s):"),
    SETTINGS_COMMAND_RELOAD_PROBLEM("<gold> - %problem%"),
    SETTINGS_COMMAND_MENU_HEADER("<gold>Settings of %menu%</gold> <gray>(%file%)"),
    SETTINGS_COMMAND_MENU_VALUE(" <white>%path%</white> <gray>=</gray> %value% %source%"),
    SETTINGS_COMMAND_MENU_FROM_MENU("<aqua>[menu]"),
    SETTINGS_COMMAND_MENU_FROM_SERVER("<dark_gray>[%file%]"),
    SETTINGS_COMMAND_MENU_UNKNOWN("<red>No menu named %name%."),
    SETTINGS_COMMAND_MENU_FROM_PATTERN("<light_purple>[pattern %pattern%]"),
    SETTINGS_COMMAND_MENU_NO_OPEN("<red>Give the name of a menu, or open one."),
    SETTINGS_COMMAND_MENUS("<aqua>Menus can change it in their settings section: %count% do."),
    SETTINGS_COMMAND_EXPORTED("<green>%count% texts written to %file%."),
    SETTINGS_COMMAND_EXPORT_FAILED("<red>Cannot write %file%: %reason%"),
    SETTINGS_COMMAND_PLAYER_ONLY("<red>Only a player can open the settings editor. From the console: /zm settings get|set|add|remove|reset|reload."),
    SETTINGS_COMMAND_NO_DIALOGS("<red>The settings editor needs dialogs: Paper 1.21.7+ and enable-mini-message-format: true."),
    SETTINGS_COMMAND_CLIENT_NO_DIALOGS("<red>%player%'s client cannot show dialogs: edit %file% instead."),
    SETTINGS_COMMAND_NOT_ALLOWED("<red>%player% may not see these settings (%permission%)."),
    SETTINGS_COMMAND_DIALOG_CONFIG_REPLACED("<gray>/zm dialog config is replaced by <white>/zm settings</white> and will be removed."),
    ;

    private final List<String> defaultLines;
    private final MessageType defaultType;
    private volatile Set<String> placeholders;

    Message(String message) {
        this(MessageType.TCHAT, message);
    }

    Message(String... message) {
        this(MessageType.TCHAT, message);
    }

    Message(MessageType type, String... message) {
        this.defaultLines = List.of(message);
        this.defaultType = type;
    }

    /**
     * @return the key of the message in {@code messages.yml}, such as {@code inventory-not-found}
     */
    public @NonNull String path() {
        return this.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /**
     * @return the text of the message in English, one entry per line
     */
    public @NonNull List<String> defaultLines() {
        return this.defaultLines;
    }

    /**
     * @return where the message is shown when {@code messages.yml} does not say
     */
    public @NonNull MessageType defaultType() {
        return this.defaultType;
    }

    /**
     * @return the names of the placeholders the English text uses, read from its compiled template; a caller sets
     * these and only these
     */
    public @NonNull Set<String> placeholders() {
        Set<String> current = this.placeholders;
        if (current == null) {
            Set<String> names = new TreeSet<>();
            for (String line : this.defaultLines) {
                names.addAll(TextService.get().flow().compile(line).placeholders());
            }
            current = Set.copyOf(names);
            this.placeholders = current;
        }
        return current;
    }
}
