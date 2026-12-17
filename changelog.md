# Unreleased

# 1.2.0.0

## Changes

* `fr.maxlego08.menu:zmenu-processor`, the annotation processor addons use for `@Auto*` registration, is published with `zmenu-api`: it was described to addon developers but never published.
* A menu that still waits once the server has started (a typo in a button, action or requirement type, or a plugin that is not installed) is reported as an error with the names it waits for, also after `/zm reload`, even without `enable-information-message`. Before, it stayed unloaded without a word.
* `zmenu.antidupe.bypass` is declared in `paper-plugin.yml` with `default: false`: operators no longer have it without being given it, so a removed item of an operator runs `anti-dupe-actions` too.
* `messaging-type` is `NONE` when it is missing from `config.yml`, as in the shipped file: it was `AUTO` in the code, so removing the key turned database messaging on.
* The shipped dialogs use MiniMessage instead of `&` codes, and `confirmation-dialog.yml` the `confirmation.yes` / `confirmation.no` sections (`text`, `tooltip`, `width`, `actions`). Existing files are not changed, and the old layout still loads.
* Console messages: a message containing `%` (a placeholder, a percentage) is printed as written, without a trailing `[]`. A canvas progress bar whose value is empty, such as a canvas state not set yet, counts as 0 without a warning. "Cannot draw the real item …" is reported once, not again on every generation. "zMenuPlus is not active, hot-reload will not be enabled" is printed once at startup.
* With ItemsAdder, the shield is drawn in dialog canvases again (`minecraft-item:shield`, list entries) instead of the barrier: ItemsAdder writes `minecraft:item/shield` with the legacy parent `builtin/entity`, which the client drops and zMenu took for a missing model.
* The dialog canvas pack is generated off the server thread (`/zm reload`, dialogs loaded, ItemsAdder or CraftEngine loading, vanilla files downloaded): the server no longer freezes while it is built, and canvases keep the previous pack until the new one is ready. Requests made during a generation are merged into one more generation. "The dialog canvas files changed: run …" (or the rebuild with `auto-rebuild`) is given once for each set of files, no longer on every reload while the pack plugin has not rebuilt. API: `CanvasManager#regenerate` returns at once.
* Generating the dialog canvas pack again without any change (a `/zm reload`, ItemsAdder or CraftEngine loading) no longer writes its folders and zip, and the zip is hashed while it is written instead of read back. A canvas item drawn as a real item is built once per opening instead of twice, and the pack reads each model file once per client version while it writes the real items, instead of once per item. A canvas is sent as fewer text components: each row of an image, with the cursor moves around it, and each click area are one text, so a dialog with images and buttons is about half as large and twice as fast to serialize.
* Fewer item copies: the anti-dupe marker is written and read in the item's data container directly, without copying its whole meta, and a static item no longer copies itself into its cache on every build once the cache is up to date. Opening a menu is about 35% faster in the benchmark, and building a static item about 45% faster.
* Refreshing a button (`update: true`, `refresh-requirement`) no longer copies the item's meta when its name and lore render the same as last time: a refresh tick of 20 players on 45 updated slots whose values did not change went from 29 ms to under 1 ms in the benchmark. A menu item is copied to be placed or refreshed only when it is marked (anti-dupe, player inventory buttons), since the inventory keeps its own copy.
* Dialog canvases draw items as the inventory does: the new glyph `minecraft-item:<id>` is an icon baked from the item's model in the client (blocks, stairs, beds in 3D, with the inventory's lighting and default tints). It is the default icon of `item` elements and of list entries. `dialog-canvas.item-icons: texture` keeps the flat textures. Items with an `item-model` (Nexo, ItemsAdder, CraftEngine…) get the icon of that model, read from the target pack (`minecraft-item:<namespace>:<id>`); list entries use it when their source declares that glyph. With CraftEngine, the item definitions and models it builds from its configuration are read from memory while it builds its pack (a new item gets its icon in the same `/ce reload pack`), and from the zip it last built (the path of its `zip` workflow) for the rest. Items with their own inventory model (spyglass, trident, spears) use it. Grayscale textures (stone, bucket, gunpowder, chainmail…) are no longer drawn too bright in canvases. Chests (normal, trapped, ender, copper), shulker boxes, shields, heads (skeleton, wither skeleton, zombie, creeper, dragon, piglin, player as Steve), banners (base color, without patterns), the conduit, the decorated pot (without sherds) and the copper golem statue (standing, every oxidation) are drawn from their entity models. Baked icons and their PNG files are kept between generations: only the items whose models or textures changed are drawn again. The downloaded client now also keeps its models, item definitions, color maps and entity textures, so it is downloaded once more.
* A menu can change some settings of `config.yml` for itself, in a `settings` section of its file with the same paths: `close-on-move`, `max-move-distance`, `close-on-damage`, `enable-cooldown-click`, `cooldown-click-milliseconds`, `disable-double-click-event`, `enforce-click-types`, `skip-close-actions-on-inventory-switch`, `enable-toast`, `enable-packet-event-click-limiter`, `packet-event-click-limiter-milliseconds` and `all-clicks-type`. A setting the menu does not change keeps the value of `config.yml`, and `/zm reload` still changes it. A wrong value, or a key that is not one of these settings, fails the menu with an error. Addons add their own settings the same way, under the name of their plugin (`settings.myaddon.max-claims`); a menu using them waits for the addon. API: `Setting` builders take `menuOverridable()`, `MenuSettings` (`api.menu.option`), `ContainerMenu#getSettings()`, `ContainerMenu.Builder#settings(…)`, `MenuView#setting(Setting)`, `Configuration.values()` (see `MIGRATION.md`).
* The menu key `click-limiter-enabled` is replaced by `settings.enable-packet-event-click-limiter`, and a menu can set its own `packet-event-click-limiter-milliseconds`. The old key still works, with a warning. API: `isClickLimiterEnabled()` and `ContainerMenu.Builder#clickLimiter(boolean)` are removed (see `MIGRATION.md`).
* `/zm settings menu [menu]` lists every setting a menu can change, with the value that applies to it and where it comes from: `[menu]` for its `settings` section, `[pattern <name>]` for one of its patterns, else the file of the plugin declaring the setting (`zMenu/config.yml`). Without a menu, it shows the menu the player has open. Permission `zmenu.settings.get`.
* A pattern can have a `settings` section too: a menu using the pattern takes its settings, and the menu's own section wins. A pattern using the settings of an addon waits for the addon, like a menu. When the addon is disabled, the patterns and menus using its settings wait for it again, so that its settings apply again once it is back (a reload of the addon no longer needs `/zm reload`).
* `all-clicks-type` in the `settings` section of a menu, or of one of its patterns, decides which clicks run its buttons, and what `ALL` means in its click requirements.
* Dialogs and Bedrock forms read a `settings` section with the settings that apply to them: `enable-toast` for their actions. Any other key fails the dialog or form.
* The settings editor (`/zm settings`) and `/zm settings get <setting>` say when a menu can change a setting, and how many menus do.
* The click cooldown (`enable-cooldown-click`, `cooldown-click-milliseconds`) is now counted per menu: a click in a menu no longer delays the clicks in another menu, so a menu with a long cooldown does not slow down the next one.
* The dialog canvas pack declares the resource pack format of the server's version as the client jar gives it, `[major, minor]` included (26.3 is 97.1), and knows 26.4 (format 104).
* `dialog-canvas.resource-pack.versions` (`min: server`, `max: newest` by default): the dialog canvas pack is declared for this range of client versions, so players joining with a newer client (ViaVersion) are no longer told the pack is incompatible. With `hide-focus-outline`, the pack stays made for the server's version only.
* Dialog canvases copy the client textures they draw (`minecraft:item/...`) into their pack by default, so a texture missing from the player's version (26.3 removed `item/light`) no longer breaks the whole pack. `dialog-canvas.resource-pack.vanilla-textures`: `auto` (default), `reference` (point at the client's texture when every version of `versions` has it) or `copy`. `texture-paths` draws another texture instead of one, such as `"minecraft:item/light": "zmenu:canvas/light"`.
* API: `GeneratedPack#packFolder()` (the whole pack, `pack.mcmeta` and overlays included, in `plugins/zMenu/resource-pack/pack`) and `CanvasPackTarget#supportsOverlays()`.
* API: `GeneratedPack#overlays()` (new `PackOverlay`: directory, oldest and newest format with their minor numbers, folder) and `GeneratedPack#mcmeta()` give the pack overlays of the dialog canvas pack, files only some client versions load, so a pack plugin can add them to its own pack. They are written to `plugins/zMenu/resource-pack/overlays/<directory>` and into `zmenu-pack.zip`.
* `hide-focus-outline` works on every client version of `resource-pack.versions` with the standalone or none target, Nexo, ItemsAdder 4.0.18+ (added to its zip) and CraftEngine (with a `merge_pack_mcmeta` resolution): each version gets the gui shaders of its own client, patched, in an overlay. The shaders of 26.3 and later (`layout(location)`, SPIR-V) are supported; before, a 26.3 client failed to compile them and dropped every resource pack.
* API: `ContainerMenu.Builder#buttons()` returns the buttons set so far, so a `MenuOption` can check them while it loads.
* zMenu 1.2.0.0 is a major version: the API changes in ways that break addons built for 1.1.x. Every such change, and what to write instead, is listed in `MIGRATION.md`.
* The `zmenu-api` jar no longer bundles Sarah, paper-dispatch, exp4j, faststats and slf4j, which the API does not use (see `MIGRATION.md`).
* API: everything deprecated in 1.1.x is removed (about 140 methods and types), except the text accessors deprecated for the new text engine. The list, and what to use instead, is in `MIGRATION.md`. Registering a button, action, requirement, rule, item component, mechanic, material loader, item comparison or command argument type now goes through the registries; a name already taken throws instead of being logged. `ActionPlayerData#execute(Player, Placeholders)` replaces the `DataManager` overloads. The player data API (`DataManager`, `PlayerData`, `Data`, `getDataManager()`) is removed in favour of `VariableService`, and `DataManager` is no longer a Bukkit service.
* API: `Button` keeps its `messages` and `player-head` only as compiled templates: `Button#getMessages()` is removed (see `MIGRATION.md`), and `getPlayerHead()` reads the template's source.
* API: `PaperMetaUpdater` is merged into `MetaUpdater`, which now has every Component method; the text getters that returned the text as written (`getLore()`, `getDisplayName()`, `label()`…) and the old `Placeholder` API are removed. Read the source from the compiled template or render it (see `MIGRATION.md`). The API no longer has any deprecated method.
* API: the packages are grouped by feature (`api.menu`, `api.button`, `api.item`, `api.action`, `api.text`, `api.dialog`…) and the main types renamed (`Inventory` → `Menu`, `InventoryManager` → `MenuService`, `MenuItemStack` → `MenuItem`, the `*Manager` services → `*Service`). An OpenRewrite recipe, `rewrite.yml`, migrates an addon's imports; the full list is in `MIGRATION.md`. zMenu's implementation classes (`Message`, `ColorUtils`, `VersionFilter`, caches, `zcore` logger and performance debug…) are no longer in the API.
* zMenu no longer uses FoliaLib: its tasks run on Paper's own schedulers (global region, entity, region, async) on Paper and Folia. API: `MenuPlugin#getScheduler()` returns `MenuScheduler` (tasks are `MenuTask`); the API no longer exposes XSeries (`SoundOption#getSound()`), BungeeCord chat (`OpenLink#getAction()` is Adventure's `ClickEvent.Action`) or Currencies (`CurrencyPermissible#getCurrencyName()`), and the API jar no longer bundles FoliaLib, XSeries and Currencies (see `MIGRATION.md`).
* The `enable-fast-event` option is removed: zMenu always fires its Bukkit events (`ButtonLoadEvent`, `InventoryLoadEvent`, `PlayerOpenInventoryEvent`). API: `FastEvent` and `MenuService#registerFastEvent`, `#unregisterListener(Plugin)`, `#getFastEvents()` are removed (see `MIGRATION.md`).
* zMenu finds its loaders, listeners and hooks from an index written when it is built, instead of scanning its whole jar at startup, and no longer downloads the Reflections library.
* The commands of `commands/*.yml` have a new format and are real Brigadier commands, like `/zm`: the client checks and completes every argument as you type, and `/zm reload` updates them for online players without reflection on the server's command map. Command files of the previous format keep working: zMenu converts them when it loads them, rewrites the file in the new format and keeps the original as `<name>.yml.old`, and the console lists what could not be kept exactly (a `location` is now three numbers, an unknown argument type takes any text). `MIGRATION.md` shows the conversion. The new format:
  * Every command and sub-command has the same keys: `name` (default: the section name), `aliases`, `description`, `permission`, `deny-message`, `sender` (`any`, `player`, `console`; replaces `console-can-use`), `arguments`, `flags`, `executes` (`inventory`, `actions`, `requirements`; replaces the top-level `inventory`, `actions` and `actions-requirements`), `sub-commands` and `usage`. A node with only `sub-commands` sends their usage.
  * Arguments are typed Brigadier arguments (`type: player`, `integer` with `min`/`max`, `choice` with `values`, `location`, `item`…; see the `COMMAND_ARGUMENT_TYPE` entry below), required unless `optional: true`, with a `default` and `suggestions` (a list, or `value: tooltip`). A wrong value is refused by Brigadier with the vanilla error, so the argument messages (`COMMAND_ARGUMENT_INTEGER`, `COMMAND_ARGUMENT_PLAYER`…) are removed. An argument can have its own `executes`, run when it is the last argument given (its inventory replaces the command's), and `main-executes: false` to skip the command's `executes` then. They replace `is-required`, `default-value`, `auto-completion`, `perform-main-action`, the arguments' `inventory` and `actions`, and the `"name,required,inventory"` form.
  * Flags (`flags`, `--name`, switches or typed values, with `aliases`, `default` and, for typed values, `suggestions`) come after the arguments, or before them when the last argument is `greedy` or `message`. Arguments and flags are placeholders (`%target%`) and player arguments for menus, as before.
  * `executes.requirements` work like `actions-requirements` did: each runs its `success` or `deny` actions, and the command goes on either way.
  * Unknown keys are errors instead of being ignored, so a typo such as `permision` is reported, and so are two arguments or flags with the same name and a `deny-message` without `permission`. In a file of the new format, an old key is an error naming the key replacing it.
  * Command names, aliases and sub-commands are lower case and matched with their case: `/shop BUY` no longer runs `buy`.
  * A player without the `permission` of a command that has no `deny-message` gets "Unknown or incomplete command" and does not see the command; with a `deny-message` the command stays visible and the message is sent, for its sub-commands too.
  * A command named `zm` or `zmenu` is refused instead of replacing `/zm`; with two commands of the same name, the last one loaded wins. The "Loading N commands" startup line is gone.
  * API: `CommandManager` works on `CommandNodeDefinition` (`api.command.node`) and `RegisteredCommand`; addons register commands from code with `CommandManager#register(plugin, definition)` and build them with `CommandNodeDefinition.builder(name)`, and add argument types with `CommandArgumentType.of(type, factory, reader)`. `Command`, `CommandArgument`, `CommandArgumentValidator`, `@AutoCommandArgumentValidator` and `Registries.COMMAND_ARGUMENT_VALIDATOR` are removed (see `MIGRATION.md`).
* API: loaders read a `LoadContext` (`api.config.load`) instead of `YamlConfiguration, String path, Object...`: the file, its owner, the menu being loaded, the button defaults (`ButtonDefaults`, immutable) and a `LoadReporter` that logs with the file and the path. `Loader<T>#load(LoadContext)` replaces the old signature; `ButtonLoader#load(LoadContext)` is what zMenu calls, and `ButtonLoader#buttonDefaults(ButtonDefaults)` is where a button type changes its defaults (see `MIGRATION.md`).
* API: menus open through a typed `MenuOpenRequest` (`MenuService#open`) instead of `Object...` arguments, and each player has a `MenuSession` holding the menu they see, its page and their `MenuHistory` (immutable, each entry with its page), emptied when they leave the menus. `openFromCurrent`, `openPage`, `back`, `home` and `reopen` replace the `openInventory` overloads, `openInventoryWithOldInventories`, `updateInventory*` and the hand-made lists of old inventories; `OpenCause` is an open set (`OPEN`, `REFRESH`, `PAGE`, `BACK`, `HOME`, `RELOAD`) and `PlayerOpenInventoryEvent` holds the request (see `MIGRATION.md`).
* API: chest-like menus are immutable `ContainerMenu`s (`ChestMenu`, `AnvilMenu`; were `ContainerInventory`, `ChestInventory`, `AnvilInventory`) built with `ContainerMenu.Builder` (`MenuService#newContainerMenu`, `toBuilder()`); the setters are removed. The buttons, patterns, pages and open-with-item moved from `Menu` to `ContainerMenu`, so dialogs and Bedrock forms no longer stub them. Kinds of menus are a registry, `Registries.MENU_TYPE` (`zmenu:chest`, `zmenu:anvil`), chosen with the new `menu-type` key, which replaces loading a custom class by reflection. Menu options are registered as instances in `Registries.MENU_OPTION`, read a `LoadContext` and keep their data in `MenuAttribute`s (see `MIGRATION.md`).
* A DeluxeMenus menu file keeps its `inventory_type` (it was always opened as a chest).
* API: the open menu is one `MenuView` (`api.menu.view`; was `InventoryEngine` and `BaseInventory`, `ItemButton` is `PlacedItem`) with a `ViewState` and a single `close(CloseReason)` that runs once. The view reads its title animation, clear inventory type and click limiter from its menu instead of being given them, and the views of each menu type come from a view factory registry instead of a cloned inventory id (see `MIGRATION.md`).
* A player dying with a menu open now runs its close actions, and a player quitting no longer risks closing it twice.
* API: actions, permissibles and requirements take a `MenuContext` (player, plugin, placeholders, menu, the view when there is one, history, button, `MenuTrigger`) instead of `(Player, Button, InventoryEngine, Placeholders)`. Dialogs, Bedrock forms, commands, item mechanics and canvases give them a context without a view instead of a fake inventory; `MenuService#getFakeInventory()` is replaced by `context(…)` (see `MIGRATION.md`). Rename requirements of anvil menus run with `MenuTrigger.ANVIL_TEXT`.
* A button refreshed by `update` or a refresh requirement no longer changes the cached item other players see (with `use-cache`), is written back in the player inventory when it is a player inventory button (it was written in the menu slot of the same number), and keeps its anti-dupe protection.
* A menu slot and the player inventory slot of the same number no longer share their refresh timer: refreshing one no longer stopped the other.
* The `refresh` action no longer stops the refresh timer of the button it rebuilds.
* A double click on a button is cancelled instead of reaching the window, a button whose item cannot be built is skipped with an error instead of failing the whole menu, a player head of a button follows the `target-player-name-placeholder` like the rest of the item, and a closing menu stops its running slot animation at once. API: `MenuView#cancel(SlotRef)` (`SlotRef.menu(n)`, `SlotRef.player(n)`).
* The `close`, `back` and `inventory` actions now work in a dialog or a Bedrock form (`close` closes, `back` returns to the menu the dialog was opened from), and `refresh`, `refresh-slot` and `set-item` do nothing there instead of failing.
* API: `MenuItem` is read-only: its 48 setters are removed. Items are built from code with `ItemStackService#newItem()` and `MenuItemBuilder`, and changed as copies with `MenuItem#toBuilder()` and `with(ItemComponent)` (see `MIGRATION.md`). An item component built in code without a loader is now applied instead of failing silently.
* zMenu now needs Paper 1.21.4 or newer. The code for older servers is removed: the item components written with the old item meta, the old toast format and the anvil version check. API: `ItemComponentLoader#fromItemMeta` and `CompatibilityUtil` are removed (see `MIGRATION.md`).
* `Potion#getEffects()` now returns the effects of the potion instead of failing.
* API (registries): an addon can replace or wrap any entry, zMenu's included, with `WritableRegistry#replace`, `registerOrReplace` and `compose`; the replaced entry comes back when the addon disables. Addons create their own registries with `RegistryManager#create` and listen to the changes of a registry with `RegistryManager#listen` and `RegistryListener`. The slot animation registry no longer freezes once the server has loaded, so an addon enabled later can still register animations.
* API (registries): title animation providers are in `Registries.TITLE_ANIMATION` (`TitleAnimationLoader` is now `Keyed`, `TitleAnimationService#registerLoader` and `getLoader` are removed) and the material tags of the `tag` rule in `Registries.MATERIAL_TAG` (`MaterialTag`), so addons register, replace and wrap them like any other entry. Tag names in rules are now read without case (`wool` works like `WOOL`).
* API: `MenuPlugin#registerAutoClasses(Plugin)` registers an addon's `@Auto*` classes (actions, buttons, rules, permissibles, components, listeners…) from the index its build writes with the new `fr.maxlego08.menu:zmenu-processor` annotation processor, owned by the addon and removed when it disables; it returns an `AutoRegistration` with the counts and the failures.
* Patterns, action patterns, dialogs and Bedrock forms are kept in reloadable registries (`Registries.PATTERN`, `ACTION_PATTERN`, `DIALOG`, `BEDROCK_INVENTORY`), like inventories: a dialog or Bedrock form file that cannot be read on reload keeps its previous version instead of disappearing, two dialogs or forms with the same file name in different sub folders both load, and a pattern registered from code stays after `/zm reload`. The container, dialog and Bedrock form type loaders are registries too, so an addon can replace or wrap them. MiniMessage tags added to the text engine (`Registries.TEXT_TAG`, `TextTag`) and the `%zmenu_...%` placeholders (`Registries.PLACEHOLDER`) are registries as well, removed with the plugin that registered them. API: `Pattern` and `ActionPattern` are `Keyed`; `MenuPlugin#registerAddon(Plugin, Consumer<RegistrationContext>)` gives an addon a context owned by it (`registry(type)` as an `OwnedRegistry`, `createRegistry`, `reloadable`, `validator`, `registerAutoClasses`), run before zMenu reads its files when called from `onLoad`; the providers and validators of a plugin are removed when it disables (see `MIGRATION.md`).

* zMenu formats item names, lore, inventory titles, messages, action bars, titles and books with MiniMessageFlow instead of converting legacy codes to MiniMessage with regular expressions and parsing the result with MiniMessage. They show the same: every text of the bundled menus, dialogs, commands, patterns and items is checked by a test against the previous conversion, as a message and as an item line. `ComponentMeta` sets names and lore through Paper's API instead of reflection and no longer keeps its own component cache (`component-cache.fix-key-collisions` has no effect any more). API: `PaperMetaUpdater#render(String, Placeholders, Player)`, `updateDisplayName(ItemMeta, Component)`, `updateLoreComponents(ItemMeta, List<Component>, LoreType)`, `getTextService()`.

* An item's name and lore (and their translations) are compiled when they are set, and rendered for each player from the menu's values, instead of being rebuilt as text, run through PlaceholderAPI and parsed again each time. A line of lore holding `\n` still gives several lines. A refreshed item (`update: true`, `refresh-requirement`) is only sent again when its name or lore changed. Font image codes now also apply to refreshed items, and the player's language is kept on refresh. Buttons that override `buildLore` or `buildDisplayName`, and menus with `target-player`, keep the previous path. API: `MenuItemStackContext#getDisplayNameTemplate(String locale)` and `#getLoreTemplate(String locale)`, `MenuItemStack#setDisplayNameTemplate(Template)` and `#setLoreTemplate(TemplateList)`, `TextService.itemLineStyle(String)`, `compileItemLine(String)`, `compileItemLines(List<String>)`. Deprecated (they keep working): `getLore()`, `getDisplayName()`, `getTranslatedLore()`, `getTranslatedDisplayName()`; the string setters stay the way to set configured text. Changing the list or map these getters return no longer changes the item: call the setter.

* When ItemsAdder has loaded its data, the texts compiled before it was ready are compiled again on their next use, so their font images (`:name:`) show as glyphs. Menus, patterns and dialogs are no longer loaded again for it, and open menus stay open. Needs MiniMessageFlow 1.5.1.
* A button's messages and commands are compiled again when their list is changed in place (`getMessages().add(...)`, `getCommands().add(...)`). Adding an item component with `addItemComponent` refreshes a kept item. A value a player typed keeps its `%` when it is saved for an offline player. The developer config dialog shows its options again.

* An inventory's names (its name, each translation, each conditional name) are compiled once and rendered with the menu's values; font images come from the text engine. API: `Inventory#getNameTemplate(Player, InventoryEngine, Placeholders)` (by default it compiles `getName(...)` at each call). The target player name placeholder of inventories, dialogs and Bedrock forms is compiled once too: `Inventory#getTargetPlayerNameTemplate()`.
* An inventory title is rendered from the configured text with the menu's values, so it is compiled once for every player instead of once per player after PlaceholderAPI. `BaseInventory#getGuiName()` still gives the title as text, now built the first time it is asked for. API: `PaperMetaUpdater#createInventory(Component, int, InventoryHolder)` and `#createInventory(Component, InventoryType, InventoryHolder)`.

* The `message`, `actionbar`, `title`, `broadcast`, `broadcast message`, `broadcast_title` and `book` actions compile their text when they are loaded and render it with the menu's values, instead of replacing the values in the text, running PlaceholderAPI and parsing the result each time. With `minimessage: false` they still send the text with legacy colours as before. In a broadcast, `%sender%` and `%receiver%` are values of the message, and a `book` now also reads the menu's values (`%page%`…). Several lines from one `\n` are sent as one message holding a line break. API: `ActionHelper#compile`, `render`, `title`.

* Dialog titles, external titles, plain message and item bodies, the canvas fallback text, input labels, single option displays, and the confirmation and back buttons are rendered from the configured text with the dialog's values, so each text is compiled once instead of once per player after PlaceholderAPI.

* Canvas texts (text and button elements, hovers, widgets) are compiled once and rendered with the canvas's values (`CanvasRenderContext#format`). With `escape-placeholders` (the default), every value, PlaceholderAPI's included, is shown as written: MiniMessage tags and legacy colour codes in a value no longer apply, where before only MiniMessage tags were escaped.

* zMenu's own `%zmenu_...%` placeholders are asked directly by the text engine, with or without PlaceholderAPI installed (without it they were left as written in items, titles and messages since the move to MiniMessageFlow).
* Text a player types is now registered as raw: the anvil's `%old_text%`, `%new_text%` and `%char%`, dialog inputs without `enable-placeholders`, canvas widgets' `%value%` and `%previous%`, and Bedrock text inputs. In menus and messages it is shown exactly as typed: its colour codes, MiniMessage tags and placeholders are not read, so a player can no longer colour a menu or add a click to it. In commands and other text built with `Placeholders#parse`, its `%` stays hidden from PlaceholderAPI, as dialog inputs already were. The same now applies to the arguments of custom commands (`%<argument>%`) and to canvas state values (`%canvas_<key>%`), which may hold what a player typed. API: `Placeholders#registerRawLookup`.
* The `lore`, `custom_name` and `sign_text` item components with placeholders compile their configured text once when they are loaded and render it with the item's values, instead of compiling it again for each player after PlaceholderAPI.
* Bedrock forms: the texts of buttons, labels, inputs, sliders, toggles and dropdown options are compiled once when loaded; titles and contents are rendered from their configured text. They are then sent as legacy text as before. API: `TextService.legacy(Template, Placeholders, Pointered)`.
* The action buttons of `notice`, `multi_action`, `server_links` and `dialog_list` dialogs are rendered from their configured label and tooltip with the dialog's values: zMenu's own placeholders (`%page%`, inputs…) now work there too, not only PlaceholderAPI's.
* A button's `messages` (sent on click, without `open-link`), the `toast` message and the `change-title` action (PacketEvents) compile their text once when loaded and render it with the menu's values.
* `open-link` messages are built with Adventure instead of the BungeeCord chat API: the clickable text and its hover are compiled once and now read MiniMessage and colour codes like any message (before they only read `&` codes), and the parts around it are formatted too.
* Dialog and Bedrock inputs compile their texts once when loaded: labels, body lines and option displays as formatted text, and the values shown as written (`on-true`/`on-false` texts, `label-format`, initial and default values, option ids, Bedrock button image paths) as plain text, whose placeholders only are read. They are rendered from the dialog's values. API: `VanillaDialogInput#getLabelTemplate()`, `VanillaBedrockInput#getTextTemplate()`; `getLabel()` is deprecated.
* Dialog names and external titles are compiled once; the Bedrock title, the confirmation and notice button getters, the target player name of inventories, dialogs and Bedrock forms and the dynamic loaders' numbers read their text through the text engine instead of a PlaceholderAPI string pass. The code paths kept for a non-Paper text formatter are removed (zMenu runs on Paper only). These texts now also read the menu's or dialog's own values (`%page%`, inputs...), not only PlaceholderAPI: dialog names and external titles, the confirmation dialog's buttons, the dialog list's back button, a button's `open-link` messages, an inventory's target player name, the dynamic buttons' start and end, an item's `data` and player data `seconds`. API: `OpenLink#send(Player, List, Placeholders)`. Deprecated for removal (`since 1.1.2.2`), they keep working: `DialogInventory#getBuild(Player)`, `ConfirmationDialogInventory#getYesText/getNoText/getYesTooltip/getNoTooltip(Player)` and `NoticeDialogInventory#getLabel/getLabelTooltip(Player)`, which give text already filled in for a player; render the compiled texts instead (`getYesActionButtonRecord().labelTemplate()`...).
* Commands (`console-commands`, `player-command`, `player-command-as-op`, `chat`, and a button's `commands`/`console-commands`...), currency amounts and reasons, the inventory, dialog and Bedrock names of their actions, the `message-to` target and the toast material and model id compile their text once and read it from the menu's values, instead of replacing zMenu's placeholders and running PlaceholderAPI on the string at each click. A value a player typed is placed in a command as written: placeholders in it are never read. The same for player data actions (key, value, seconds; for a player who is not online the old path is kept), the dialog click actions (`open-url`, `run-command`, `suggest-command`, `copy-to-clipboard`, `open-file`), canvas state actions, inventory arguments, Discord webhooks, `reset-pagination` context ids and the Shopkeepers shop name. A player data key and seconds now also read the menu's values.
* Title animation frames are compiled once per menu and rendered for the player at each frame, instead of running PlaceholderAPI on the text and parsing it on every frame; the PacketEvents animation sends the formatted frame directly. Canvas values with placeholders (sizes, positions, glyphs...) are compiled once and read from the canvas's values. API: `PlayerTitleAnimation#sendTitle(Player, Component)`; `TitleAnimationSettings` is now a class holding the compiled frames (`frames()`), same constructor and accessors, `titles()` deprecated.
* A placeholder written inside a PlaceholderAPI placeholder works again with the new text engine, as in `%changeoutput_equals_input:%page%_matcher:1_ifmatch:<glyph:first>_else:x%` or `%math_0_%amount%+1%`: zMenu's values are written in first, then PlaceholderAPI reads the completed placeholder, tags in its arguments included.
* Fixed the built-item cache (`enable-cache-item-stack`) giving a wrong item. An item was kept as soon as its name and lore had no `%`, so these were kept too, and shown to every player: an item component or a value with placeholders (`custom-name: '%player%'`, `amount: '%amount%'`, a dyed colour, a potion...), a nested item that depends on the player (bundle contents, charged projectiles...), `<papi:...>` and the viewer tags, an item with translations (the first player's language), and an item built before Nexo's glyphs or the font images were loaded. An item is now kept only when everything in it is static, and its kept build is made again when the text engine changes (tags, value tags, font images) or when the item is changed. A text such as `50%` no longer stops an item from being kept. API: `MenuItemStackContext#isStatic()`, `Resolvable#isStatic()`, `ItemComponent#isStatic()` (zMenu's own answer from their fields; another plugin's resolvable or component is dynamic unless it overrides it), `StaticCheck`, `PaperMetaUpdater#withValueTag(String, ValueTag)` for tags whose output changes with the viewer or with time (`withTagResolver` is for tags that always give the same output). `isNeedPlaceholderAPI()` is deprecated.
* Item component values with placeholders (`ResolvableString`, numbers, booleans, keys, enums... every `ParsableResolvable`) compile their expression once as text and read it from the item's values, instead of replacing zMenu's placeholders and then PlaceholderAPI's in the string at each build.
* An item's material, amount, durability, data, skull URL, item model and target player, a button's `player-head`, the `placeholder`, `regex`, `permission`, `currency`, `player-name` and `job` requirements and the switch button's placeholder compile their text once and read it from the menu's values, instead of replacing zMenu's placeholders and running PlaceholderAPI on the string each time. A text without `%` is used as it is. `player-head`, `player-name` and `data` now also read the menu's values. API: `TextService.text(String)`, `TextService.render(TextTemplate, Placeholders, Pointered)`, `TextService.source(TextTemplate)`, `Button#getPlayerHeadTemplate()`. Outside the API, `ZMenuItemStack` and these requirements keep only the compiled texts; their getters give the text as written.
* `DialogListBackButton` is a class like the ones below: `labelTemplate()`/`tooltipTemplate()`, `label()`/`tooltip()` deprecated.
* `SingleOption`, `ActionButtonRecord` and `BedrockSimpleOption` are now classes that compile their texts once, instead of records: same constructors and accessors, new `idTemplate()`/`displayTemplate()`, `labelTemplate()`/`tooltipTemplate()`, `optionNameTemplate()`, and `ActionButtonRecord#withLabel`/`withTooltip`/`withWidth`. The text accessors (`id()`, `display()`, `label()`, `tooltip()`, `optionName()`) and `ActionButtonRecord#parse(Player)` are deprecated and keep working. Code using them as records (record patterns, record reflection) must be updated.
* Font images (ItemsAdder, Nexo... `:name:` codes) are applied by the text engine when it compiles text, so they now work in every text it formats (messages, actions, dialogs, canvas, Bedrock forms, toasts), not only item names, lore and inventory titles. A text keeps its source as written: an item's name and lore are stored only as their compiled templates, and `getLore()`, `getDisplayName()` and the saved YAML read their source.
* zMenu's own messages (`messages.yml`) are formatted as written, their `%key%` arguments given as values, so each message is compiled once instead of once per set of arguments. The canvas resource-pack prompt is formatted by the text engine (it used MiniMessage directly, without legacy colour codes or zMenu's tags).
* Deprecated (`since 1.1.2.2`, they keep working): `Placeholder` and its `Api`, `Local` and `Placeholders` classes. Render text with `TextService.get().flow()` (`format(text, placeholders.values(), player)`, `formatText(...)` for a `String`) or `PaperMetaUpdater#render`; the zMenu PlaceholderAPI expansion is still registered at enable.

* zMenu now bundles MiniMessageFlow (relocated to `fr.maxlego08.menu.hooks.minimessageflow`, in the plugin and the API jar), the text engine that will replace the MiniMessage parse. API: `TextService` (interface, `TextService.get()`, also a Bukkit service) gives the one instance zMenu formats with (`flow()`), with the extra tags of `withTagResolver` (Nexo…); `AbstractTextService` to implement it. zMenu builds its own (`PaperTextService`, Hooks/Paper) when the plugin is created, through MiniMessageFlow's Paper integration, which adds the viewer and server placeholders (`%viewer_name%`, `%viewer_world%`, `%server_online%`, `<viewer_item>`…) and logs a failing placeholder once. PlaceholderAPI is asked by the engine itself (`%vault_eco_balance%`, `<papi:...>`, zMenu's `%zmenu_…%` expansion, `%player%`), its values kept per player for `cache-placeholder-api` milliseconds when `enable-cache-placeholder-api` is on; a reload of these options applies at once. API: `Placeholders` now keeps its values in MiniMessageFlow `Values` (one layer per scope, `Placeholders#values()`), so a compiled template renders from it directly; `registerRaw` (text a player typed, never read as colours or tags in a template), `isRaw`, `Placeholders.of(Values)`; a modifier registered with `registerModifier` also works in compiled templates registered after it. Small breaking changes: `new Placeholders(Map)` copies the map instead of keeping it live, and the deprecated `placeholders()` always returns a copy. New `number-style` option in `config.yml` (`auto`, `english`, `european`) for how number modifiers such as `%price.comma%` read and write separators.

* Reorganized the default `config.yml`: the options are grouped into 10 sections (General, Debug & logs, Storage, Multi-server, Menus, Clicks, Security & anti-dupe, Performance & caches, Dialogs, Website) with clearer, more spaced comments. No key or default value changed, and existing `config.yml` files keep working as they are. Fixed comments: `cache-placeholder-api` is in milliseconds, not ticks; `messaging-type` also accepts `SQL`; `messaging-poll-interval` accepts decimals (minimum 0.25); `MONGODB` also needs a restart before `/zm storage migrate`; `enable-player-command-in-chat` sends the commands through the chat; `seconds-save-player-data` and `seconds-save-player-inventories` are not used.
* The ItemsAdder hook now targets ItemsAdder 4 (`beer.devs:itemsadder-api` 4.0.17). ItemsAdder 3 is no longer supported.
* `storage-type: NONE` now keeps player data, saved inventories, visited worlds and played animations in memory until the server stops, instead of not storing them at all. MockBukkit test servers use the same memory storage.
* A value of `database-configuration.yml` (the file shared by every plugin of the server) that is not set now falls back to `config.yml` and then to the defaults of `config.yml`, as documented; a missing value was read as empty when the shared file did not exist.
* The MySQL and MariaDB connection pool is now closed when zMenu disables, after the queued writes are stored.
* Removed the internal `GlobalDatabaseConfiguration` class, replaced by `StorageConfiguration`.
* Fixed items looking like they disappeared when `enable-packet-event-click-limiter` blocked a fast click: the player's inventory is now sent again after a blocked click. The limiter also no longer stays active after switching to a menu with `click-limiter-enabled: false`, after dying with a menu open, or after disconnecting.
* Fixed `clear-inventory-type: PACKET_EVENT` showing the real player inventory again after a shift-click, a blocked click or any inventory resync. Every packet that carries a player slot is now rewritten while the menu is open.
* Fixed slot animations (open, close and idle animations) not showing on player inventory buttons with `clear-inventory-type: PACKET_EVENT`: their frames are now drawn with packets over the hidden slot, and the real item stays untouched. API: new `MenuListener#onAnimatePlayerSlot` (default method).
* Fixed `show-items-after-animation` in title animations: the items were shown as soon as the menu opened instead of at the end of the animation.
* `DataManager#getPlayer` now only returns players whose data is in memory: online players, and offline players looked up in the last minutes. Added `DataManager#loadPlayer(UUID)` to read an offline player first. `DataManager#loadPlayers` now reads the players already online. `StorageManager#loadPlayers` and `#loadInventories` still read everything, but zMenu no longer calls them.
* Storage SPI: added `SavedInventoryStore#load`. `VariableStore` (`StorageProvider#variables`) replaces `PlayerDataStore` and `PlayerDataEntry`, and the new `ATOMIC_INCREMENT` capability says a provider adds to values atomically.
* Player data now lives in the new `variables` table, next to the server and global variables. On the first start, zMenu copies the values of `player_datas` into it in one transaction; the old table is left untouched. zMenu now needs Sarah 1.27.
* Numeric values are stored as numbers: `add` and `subtract` accept decimals (`2.5`) instead of cutting them to whole numbers, and a `math` result keeps its decimals. Adding to a value that is not a number replaces it with the amount instead of failing.
* Saved inventories (menus with `clear-inventory`) are now kept per server, in the new `saved_inventories` table: items taken on one server are only given back on that server. The rows of the old `player_inventories` table are copied once, to the first server that starts with this version.
* Deprecated for removal (`since 1.1.2.2`), in favour of `VariableService`: `DataManager`, `PlayerData`, `Data`, `MenuPlugin#getDataManager`, the player data methods of `StorageManager` (`upsertData`, `clearData`, `removeData`, `loadPlayers`) and `loadInventories`, the `storage.dto` records, and `Tables.PLAYER_DATAS` / `PLAYER_INVENTORIES`. They keep working.
* Storage SPI: added the `EXPORT` capability and `VariableStore#owners`, `WorldVisitStore#players` and `AnimationStore#players` to list a store's content; they fail by default, so providers that do not list their content still compile.
* Storage SPI: added `StorageContext#serverId`, `StorageProvider#broker` and `#sessions`, `MessageBroker` (with `pollSoon`, for brokers that read events every few seconds), `SessionStore`, `StorageEvent` (with `SessionFlushRequested` and `SessionFlushed`, the server switch handshake) and `VariableStore#load`.
* Added `ActionPlayerData#getScope`. `ZActionPlayerData` now takes the `MenuPlugin` and a `VariableScope`.
* Removed the legacy `ClassicMeta` formatter. zMenu always formats items, messages and titles with MiniMessage through `ComponentMeta`. If it cannot start, zMenu logs an error and disables itself. `enable-mini-message-format` now only controls Dialogs support.
* You must use zMenu+ to be able to use the hot reload.
* Fixed `clear-inventory` menus not giving the player's inventory back when they open an inventory without holder, such as an InvUI window or `Bukkit.createInventory(null, ...)`, from a menu: the player kept the `player-inventory` buttons as real items in place of their own items, until they reconnected or closed another menu with `clear-inventory`.
* API: `ClearInvType` is replaced by the `ClearInventoryMode` registry (`Registries.CLEAR_INVENTORY_MODE`, `zmenu:default`, `zmenu:packet_event` with PacketEvents); addons can add their own way of emptying the player inventory, chosen by `clear-inventory-type`. The PacketEvents hook no longer changes a shared enum constant (see `MIGRATION.md`).
* New `clear-inventory-type: nms`: like `packet_event`, the real items stay in the player inventory and the player is shown an empty one with the `player-inventory` buttons, but through zMenu's own packet handler, without PacketEvents. It works on every supported server (Paper 1.21.4 to 26.x, and Folia). On a server where it cannot work, menus using it take the items out instead (`default`), with a warning at startup. It is the recommended `clear-inventory-type`: nothing is taken out, so nothing has to be given back. New example menu `inventories/examples/hidden_inventory.yml`.
* API: `PlayerOpenInventoryEvent` is renamed `MenuOpenEvent`; new `MenuOpenedEvent` (the menu is shown) and `MenuCloseEvent` (the view closed, with its `CloseReason`), each fired once. `MenuListener` methods take the view and the close reason (`onPlaceItem`, `onUpdateItem`, `onPreOpen`, `onOpened`, `onClose`, `onButtonClick`, `onSwitch`), and `onClose` now runs for every close, death and quit included (see `MIGRATION.md`).

## New Features

* Dialog canvases: a real item (`render: item`) can be drawn from 8 to 64 px with `height`, scaled around its centre so its top left corner stays at `x` and `y`, and seen from another angle with `rotation: [x, y, z]` (the gui rotation in degrees; `[0, 0, 0]` shows a player head face on, lit from the front like a flat item). The canvas check now reports a `render: item` element inside a widget (a tabs page...), which only draws its glyph: put it in the canvas's elements with `visible`. API: `RealItemPose`, `RealItemElement#realItemPose()`, `CanvasVariants#realItem(Key, int, int, RealItemPose)` and `CanvasManager#realItemModel(Key, int, int, RealItemPose)`.
* Dialog canvases: every widget (tabs, radio, toggle, checklist, slider, stepper, dropdown, modal, confirm, rating, list and pages buttons) takes `texture-values` and `texture-default`, like a panel: its textures may hold one placeholder, such as `journal%canvas_look%/tab_on`, and each listed value is added to the pack. One canvas state can then change the look of the whole dialog, widgets included. A result outside the list draws the default. API: `CanvasTextureValues`, `CanvasWidgetSettings#textures()` (the old constructor stays), and `AbstractCanvasWidget#resolveGlyph` for addon widgets to measure what is drawn.
* API: typed settings (`api.settings`), to replace `@ConfigOption` and `ConfigDialogBuilder`. `@ConfigOption`, `@ConfigUpdate`, `ConfigDialogBuilder`, `ConfigFieldProcessor`, `ConfigManagerInt` and `DialogService#getConfigManager()` are removed (see `MIGRATION.md`). A `Setting<T>` declares an option once (id, path in the file, type, default, category, label, description, `ApplyMode`, sensitive, permission, validators, editor hints) with a builder per type (`Setting.bool`, `integer`, `longNumber`, `decimal`, `text`, `enumeration`, `enumList`, `textList`, `list`, `duration`, `of` for an addon's `SettingType`). A `SettingsSchema` groups settings in `SettingCategory`s and reads a file into an immutable `SettingsSnapshot` with the problems found: a value outside its range is kept and reported instead of clamped, numbers are read exactly, lists are typed one entry per line. It writes back only the settings asked for, leaving the other keys and the comments as they are. `SettingsService` (`MenuPlugin#getSettingsService()`, also a Bukkit service) registers a plugin's schema and gives its live `Settings`: typed reads, `edit()` transactions committed together (`setText` for typed values, `revert`, `reset`), listeners per setting or per change, `reload()`. A commit checks the values and the permissions (`zmenu.settings.<plugin>.<schema>`, `.<category>`, `.sensitive`), fires the cancellable `SettingsChangeEvent`, writes the file at once without touching other keys or comments (and refuses when the file was edited by hand since it was read), logs who changed what, then applies the values. Registered settings are in `Registries.SETTINGS` and removed when their plugin disables.
* New in-game settings editor, `/zm settings [settings] [category]` (alias `/zm config`, permission `zmenu.settings`; `/zm dialog config zMenu` opens it too), on Paper 1.21.7+ with dialogs. It replaces the single dialog of 53 inputs: a home page with the categories of `config.yml` (and of addons' settings), one page per category (8 settings a page), each setting with its description, `[reload]`/`[restart]` when it does not apply at once, and the problem `config.yml` has with it. Toggles for booleans, choices for enums, sliders only for bounded numbers (an out-of-range value is shown as text, never clamped), text checked as you type it for the rest, one entry per line for lists. Invalid values come back with their reason and what was typed. Changes stay pending across pages (and if you close the editor, until you leave the server) and are applied together from a review page showing each `old → new`; only the changed keys are written to the file, at once, and a "Reload now" button is offered when a change needs one. A player sees the categories allowed by `zmenu.settings.zmenu.zmenu` (all) or `zmenu.settings.zmenu.zmenu.<category>` (one); sensitive settings are shown locked unless `settings.allow-sensitive-in-game` is true and the player has `zmenu.settings.zmenu.zmenu.sensitive`. Opening the editor for another player uses that player's permissions. Most options apply at once: turning `hot-reload.enable` on now starts the hot reload with its periodic check (it used to need a restart, `/zm reload` only started the watcher), and `number-style` and the `component-cache` bounds apply without a reload. Only `specify-path-menus`, `enable-inventory-paths` and `all-clicks-type` need `/zm reload`, and the options read at startup a restart; the editor says which.
* Settings from the chat or the console, checked like in the editor and written to the file at once: `/zm settings get <settings> [setting]` (every value, or one with its default and problems), `set <settings> <setting> <value>` (list entries separated by `\n`), `add` and `remove` (one entry of a list), `reset` (back to the default) and `reload [settings]` (reads the file again without reloading the menus). Settings are named `<plugin>:<schema>` (`zmenu:zmenu`) or by plugin name, settings by id or path, all with suggestions. Permissions `zmenu.settings.get`, `zmenu.settings.set`, `zmenu.settings.reload`, plus the permissions of the settings for players. `/zm dialog config` now says it is replaced by `/zm settings` and will be removed.
* zMenu's messages (`messages.yml`) are compiled once into templates and rendered with their values, instead of being formatted again at each sending; `/zm reload` compiles them all again and swaps them at once. The values a message gets (player names, menu names, file names, errors…) are shown as written: a `<red>` or `&c` in a name no longer colours the message. A number value takes number modifiers (`%amount.comma%`). The `time-*` messages use named placeholders instead of `%02d %s`: `%years% %year% %months% %month% %days% %day% %hours% %hour% %minutes% %minute% %seconds% %second%` (two digits, then the unit word); a `time-*` message still written with `%02d` is reset to its new text with a warning in the console. `time-hour` now says `minute`/`minutes` like the others instead of `minute(s)`. `dumplog-success` puts the link in the message (`<click:open_url:'%url%'>`), so an edited `dumplog-success` shows the link as text until `%url%` is placed in a click tag; the `/zm addons` line is the new `addons-line` message. API: `Placeholders#registerNumber`, `#registerComponent`, `Placeholders.raw(key, value)` and the chained `withRaw`, `withFormatted`, `withNumber`, `withComponent`.
* The settings editor and the settings can be translated. The texts of the editor and of `/zm settings` are messages (`settings-editor-*`, `settings-command-*`). The titles, category and setting labels and descriptions, enum choices and problem messages ("must be between %min% and %max%"…) of zMenu's and addons' settings are in `lang/<language>/settings-texts.yml`, one section per settings (`zmenu:zmenu`) and a `problems` section; missing keys keep the English text, unknown keys (a typo in an id) are reported in the console. `/zm settings texts export [settings]` (permission `zmenu.settings.texts`) writes every current text into the file for translators, keeping what is already translated; `/zm reload` and `/zm settings reload` read it again. API: `SettingsService#texts()` (`SettingsTexts`) gives the translated texts; problems are `SettingMessage`s (key, English text, arguments) built from `SettingMessages`, and `SettingValidator#check` returns one.
* zMenu has languages: `language: en` or `fr` in `config.yml` (or in `/zm settings`, it applies at once). Every message and every text of `/zm settings` (labels, descriptions, choices and problems of zMenu's settings) is read from `plugins/zMenu/lang/<language>/messages.yml` and `settings-texts.yml`, copied from the jar and versioned with `config-version` like `config.yml`: change the texts there, a new version of zMenu adds its new keys to them. Another code (`de`, `pt_br`…) starts as a copy of the English files, to translate. The `messages.yml` of zMenu 1.1 moves to `lang/en/messages.yml` at the first start (and a `settings-texts.yml` of the 1.2 previews to `lang/en/settings-texts.yml`). For contributors: the files of the jar are in `core/src/main/resources/lang/<code>/`; `./gradlew :core:test --tests '*LanguageFilesTest*' -Dzmenu.generateLanguages=true` writes `en` from the code and brings every other language up to date (new keys in English marked `# TODO translate`, keys whose English changed marked `# TODO translate again`, `config-version` raised); the tests fail when a language is out of date or a translation loses a placeholder. API: `ZMenuSettings.LANGUAGE`, `Configuration.language`.
* `component-cache.max-size` only bounds the cache of player head textures since the text engine changed; its comment in `config.yml` says so now.
* zMenu's `config.yml` options go through the settings API (`ZMenuSettings`, schema `zmenu:zmenu`): `/zm reload` reports an option it cannot read or that is out of range with its path and the reason, and an option missing from the file takes its default (`main-menu` read `null` and `seconds-save-player-data` `0` when their key was missing). `config.yml` is no longer written on `/zm reload` and at shutdown: only a change of a setting writes it, at once, so an edit made by hand is never overwritten. A setting written back after its key was removed from the file comes back with its comments from the jar. The default `config.yml` now lists `enable-toast` and `allowed-downloadable-website`, and the new `settings.allow-sensitive-in-game` (default `false`) decides whether players with `zmenu.settings.zmenu.zmenu.sensitive` may change the sensitive options in game. An empty `allowed-downloadable-website` now allows no website (it used to fall back to the default one). API: `Configuration#getInstance()`, `#load`, `#save` and `updated` are removed, `Configuration.apply(SettingsView)` fills the static fields (see `MIGRATION.md`).
* `anti-dupe-actions` in `config.yml`: zMenu actions run when a player uses or moves an item that comes from a zMenu menu outside of it (zMenu removes it first): a `discord` action for a Discord alert, `console_command`, `message`, anything. Placeholders `%player%`, `%uuid%`, `%item_name%`, `%material%`, `%amount%`, `%source%` (interact, interact_entity, place, consume, drop, pickup, swap, click), `%menu%` (the menu the item comes from), `%world%`, `%x%`, `%y%`, `%z%`, `%count%`. They run at most once every `anti-dupe-actions-cooldown` seconds per player (default 10); the removals in between are added up in `%count%` of one more run. Not run for a click on a button of the open menu (only cancelled), nor when zMenu cleans up its own items; players with `zmenu.antidupe.bypass` are skipped. This brings back the Discord notification, which did nothing since its code was commented out: `enable-anti-dupe-discord-notification`, `anti-dupe-discord-webhook-url` and `anti-dupe-message` still work while `anti-dupe-actions` is empty (zMenu logs how to write them as an action) and are no longer in the default `config.yml`. API: `MenuItemRemovedEvent` (cancel it to skip the actions), `RemovalSource`, `MenuTrigger.ANTI_DUPE` (see `MIGRATION.md`).
* `/zm inventory` shows and gives back what zMenu keeps for a player whose inventory a `clear-inventory` menu emptied: `inspect <player>` (the emptied inventory, the items waiting for room, the items that could not be read, the copies kept aside), `restore <player> <aside|quarantine|pending>` (`aside` gives back copies kept aside as suspected duplicates after a crash, after a second run to confirm; `quarantine` tries the unreadable items again) and `claim` (the sender's own items waiting for room; they also come back by themselves on join and when a menu closes). Permissions `zmenu.inventory`, `zmenu.inventory.inspect`, `zmenu.inventory.restore`, `zmenu.inventory.claim`.
* Whenever something out of the ordinary happens to an emptied inventory (given back after a crash, a copy kept aside, items or a record that cannot be read, an inventory saved by zMenu 1.1), zMenu writes what it kept to a YAML file in `plugins/zMenu/recovery/`, with the items in base64, so nothing depends on the player data alone. Normal menus write nothing.
* Added dialog canvases: the `dialog-canvas` body draws images and text at pixel positions inside a dialog (Paper 1.21.6+). Images come from zMenu's `resource-pack/textures` folder, from the vanilla client (`minecraft:item/diamond`), or from Nexo glyphs, ItemsAdder font images and CraftEngine images; text uses the vanilla font or the TrueType and bitmap fonts of `resource-pack/fonts.yml`, can be aligned in a box and is cut with `...` when too long. The `button` element adds a click area with an optional image, label and tooltip; it runs zMenu actions, checks `click-requirement` and `view-requirement` like inventory buttons, and can open the dialog again with `refresh: true`. A dialog whose canvas has a button stays open after a click unless it sets `after-action`, and button clicks expire after `dialog-canvas.click-lifetime-seconds`. The `panel` element stretches a texture to any size by nine-slice, the `progress` element draws the filled part of a bar from a value and a maximum, and every position can be a placeholder (a placeholder `y` lists its possible values in `y-values`). The `row` and `column` elements lay their children out for you, with `fit`, `grow`, fixed or percentage sizes, padding, gap, alignment and `justify`. Placeholders (zMenu's and PlaceholderAPI's) also work in the canvas `width` and `height`, a text's `width` and `align`, a head's `texture` and `hat`, and a sprite's `atlas` and `sprite`. A `text` with `max-lines` (or `height`) becomes a box: its text, placeholders included, is broken into lines that fit its `width` (`wrap: word` or `char`), placed with `vertical-align`, and cut with `...` when too long (`overflow`); in a `column`, `layout-height: grow-text` makes the box as tall as its lines and moves what follows. Images of `resource-pack/textures`, panels and progress bars larger than 256 pixels in either direction are cut into a grid of tiles and drawn as one image, so a panel can be as high as the canvas. Multi-row Nexo glyphs and CraftEngine grid images are drawn whole, row under row, and the `head` and `sprite` elements draw a player head or a client atlas sprite (8×8, on a text line, Minecraft 1.21.9+). zMenu generates the fonts the canvases need into `plugins/zMenu/resource-pack` and adds them to the resource pack of Nexo, ItemsAdder or CraftEngine, or sends its own pack from a URL you upload it to (`standalone`), chosen with the new `dialog-canvas` section of `config.yml`. Players without the pack see the body's `fallback` text instead, chosen by `dialog-canvas.require-pack`: `auto` (default) waits for the standalone pack to load, but only shows the fallback after a failure for packs of Nexo, ItemsAdder, CraftEngine or `server.properties`, which are sent while the player joins; zMenu also sees the packs declined or failed at that moment, without needing PacketEvents. zMenu keeps the answer for each pack, so their order does not matter: with `standalone` only zMenu's pack counts, otherwise one pack declined or failed shows the fallback. The keys that choose what the pack holds (`glyph` of images and buttons, `font` of texts and buttons, `texture` of panels, `texture` and `background` of progress bars) accept a placeholder with the list of values it can give (`glyph-values: [default, vip, mvp]` for `glyph: "ranks/%luckperms_primary_group_name%"`, or the full values), and an optional `glyph-default` drawn for any other result; zMenu warns when one element needs more than 256 copies in the pack, and the generation message lists how many each dialog needs. In canvas text, button labels and tooltips, the MiniMessage tags a placeholder gives are shown as text, so a nickname or a suffix a player writes cannot add colors, fonts or clicks; `escape-placeholders: false` reads them as tags. A placeholder used by several keys of a canvas is resolved once per opening. Canvases can keep values while the player clicks, in memory only (never in player data): the new actions `canvas-set`, `canvas-toggle`, `canvas-cycle`, `canvas-add`, `canvas-remove` and `canvas-refresh` change them (`keep: open`, the default, forgets them when the dialog is opened again from outside; `keep: session` keeps them until the player leaves), `%canvas_<key>%` reads them anywhere in the dialog (canvas, inputs, footer buttons; empty when unset, so `%canvas_tab.default:shop%` works) and `%zmenu_canvas_<dialog>:<key>%` anywhere else; `/zmenu dialogs canvas <player>` lists them. New canvas widgets keep their value in that state and re-open the dialog after each click: `toggle` (true/false with two glyphs and a label), `tabs` (options drawn as stretched panels, with `pages` of elements shown only for the selected option), `radio` (options drawn as a glyph and a label), `stepper` (a number with minus and plus, grey at its limits) and `slider` (a number chosen by clicking along a track, the knob costs nothing in the pack); every widget takes `key`, `default`, `keep`, `enabled`, `hover` and `on-change` (with `%value%` and `%previous%`). Two more widgets are drawn over every other element and take the clicks first: `dropdown` (a box that opens a list of options under it, with pages when there are more than `max-visible`; a click outside closes it) and `modal` (a window shown while its key is `true`, over an optional dark layer, with its own elements; nothing behind it can be clicked, a click outside closes it). Addon elements can draw over the others with `CanvasElement#renderOverlay` (and must answer `true` to `CanvasElement#hasOverlay`; the canvas skips the overlay pass of every other element). The click areas of a player's canvases are kept in one table per player, which opening a dialog again replaces (`CanvasManager#resetClicks`): the clicks of an older copy of a dialog stop working at once, and a player clicking widgets no longer piles up click callbacks on the server. Inside widgets and lists, the placeholders a canvas has already resolved are reused for every value, entry and page. Each canvas element is now drawn on the text line its highest image or text falls on, so the pack only holds the y inside that line: the same image 9 pixels lower, or two elements at y 10 and y 19, share one copy instead of two. The lines never go back, so the drawing order stays the order of the elements, and the overlay pass (dropdown lists, windows) stays above everything; click areas stay on the first line. Addon elements that draw in `renderOverlay` mark it with `CanvasVariants#beginOverlay` and `#endOverlay` in `collectVariants`. Every piece a widget draws can now be moved and styled: a part is still written as a value (`label: "<white>Music"`) or as a section with `text` or `glyph` (and `glyph-disabled`), `x` and `y` relative to the widget, `width`, `align`, `font` and its own `hover`. The parts are the toggle's `label`, `label-on` and `label-off`; the stepper's `minus`, `plus`, `text`, `text-min` and `text-max`; the slider's `knob`, `text`, `text-min` and `text-max`; the confirm button's `text` and `text-armed`; the dropdown's `text` (with `%label%`), `arrow`, `list` (where the open list appears) and `option-text`; and the `label` and `label-selected` (`label-checked`) of tabs, radio and checklist, placed inside each option. The options of tabs, radio and checklist take their own `x` and `y` (they then leave the row or column, so options can form any shape), their own looks (`panel-selected` / `panel-idle`, `glyph-selected` / `glyph-idle`, `glyph-on` / `glyph-off`), a `label-selected` (`label-checked`) and a `hover`; dropdown options take `{ label, hover }`; the rating takes `star-hover` and `stars` (each star at its own position). Without these keys every widget looks as before. When the dialogs load, zMenu also warns about widgets going past the canvas, options or list rows closer than 9 pixels (older clients find clicks by lines of 9 pixels), text that does not fit inside tab pages and windows, and a `canvas-refresh` in the button Escape runs (the only button of a notice, the "no" of a confirmation, an exit button), which would open the dialog again instead of closing it. Experimental `dialog-canvas.hide-focus-outline` (off by default) adds to the pack the client's `gui` shaders, patched to skip white 1 pixel lines exactly as long as the outline of a canvas, which hides the white outline a click draws around a canvas body and leaves the rest of the client's screens alone. The `list` widget shows entries (a YAML list, or a placeholder giving a list) a page at a time, each drawn with a template element placed in a slot with `%entry%`, `%index%` and `%number%`, and `pages` shows hand-written pages of elements one at a time; both have previous and next buttons and a page text with `%page%` and `%pages%`. The `item` element draws an item (its glyph, `minecraft:item/<material>` by default, and its amount) with the item's real tooltip on hover, built with the zMenu item format, and runs actions like a button; a `list` lays its slots out in a grid with `columns` and keeps only the entries containing a text with `filter` (a search typed in a dialog input, for example); the new `checklist` widget checks several options at once (its value is a comma list such as `pvp,shop`, with an optional `max`), `confirm` asks for a second click before running its actions, `rating` fills a row of stars up to the one clicked, and `pages` becomes a wizard with `next-requirement`, a condition per page to go further; `visible` also accepts `has` / `!has` (a comma list holds a value) and `contains` / `!contains` (a text holds another, any case). A value a player typed and stored with `canvas-set` is never resolved by PlaceholderAPI. `visible` also accepts comparisons such as `"%canvas_tab% == shop"` or `"%player_level% >= 10"`. Canvases now see the placeholders of the dialog opening (`%player%`, input values). Every canvas element can be hidden per player with `visible` (a placeholder giving `true`, `yes` or `1`) or `view-requirement` (zMenu requirements, as on inventory buttons); inside a `row` or `column`, a hidden child keeps its space unless it sets `collapse: true`, and then the children after it take its place (at most 6 such children per layout, since the pack holds every combination). A canvas without placeholders, buttons, heads or sprites is drawn once and reused for every player until the pack is generated again; addon elements opt in with `CanvasElement#isStatic`. Bedrock players (Geyser and Floodgate) always get the fallback. When the dialogs load, zMenu warns once per dialog about canvas mistakes: missing glyphs, unknown fonts, images, text or buttons outside the canvas, and fixed text cut because it does not fit its `width` or `max-lines`. The new `/zmenu dialogs canvas [player]` command (permission `zmenu.dialog.canvas`) shows the pack target, the pack, how many canvases are drawn once for every player, these problems, and for a player their client version, Bedrock or not, their resource pack status and whether they see canvases. The vanilla client's font and textures (`dialog-canvas.download-vanilla-assets`) are only downloaded once a loaded canvas needs them: text in the default font, a `minecraft:` image or `hide-focus-outline`.
* Dialog canvases measure the vanilla font and `minecraft:` images from the pack of Nexo, ItemsAdder or CraftEngine when that pack replaces them (a custom `font/ascii.png`, for example), so text and images line up with what players see. A Nexo glyph, ItemsAdder font image or CraftEngine image whose texture cannot be read is reported and skipped instead of being measured as a square.
* Added `CanvasPackTarget#readPackFile`, so a pack target can give the files its pack puts over the client's own.
* Added the `COMMAND_ARGUMENT_TYPE` registry (`fr.maxlego08.menu.api.command.argument.CommandArgumentType`, `@AutoCommandArgumentType`): the Brigadier types of YAML command arguments, building the client-side parser from the argument's options and reading the parsed value back as a `CommandArgumentValue`. Built-in types: `word`, `string`, `greedy`, `message`, `integer`, `long`, `double`, `float` (with `min` and `max`), `bool`, `choice` (`values`), `player`, `players`, `offline-player`, `bedrock-player` (an online Geyser or Floodgate player, completing only them), `entity`, `entities`, `world`, `location`, `block-position`, `item`, `resource` (`registry`: `enchantment`, `entity-type`, `effect`, `sound`, `biome`, `item`, `block`, `attribute`), `component`, `time` and `uuid`.
* Added the canvas API (`fr.maxlego08.menu.api.dialog.canvas`, `MenuPlugin#getCanvasManager()`) and the `GLYPH_PROVIDER`, `CANVAS_PACK_TARGET` and `CANVAS_ELEMENT` registries, so addons can add glyph sources, resource pack plugins and element types.
* Added server and global variables. The `data` action (and button `datas`) takes `scope: player` (default), `scope: server` (one value per server, named by the new `server-id` of `config.yml`) or `scope: global` (one value shared by every server using the same database). They are read with `%zmenu_server_value_<key>%` and `%zmenu_global_value_<key>%`, along with `_key_exist_`, `_expire_`, `_expire_format_` and `_is_expired_` like the `player_` placeholders, and managed with `/zm variables <get|set|add|subtract|remove|keys> <server|global> <key> ...` (permissions `zmenu.variables.<action>`). Server and global variables are kept in memory and written at once. Addons use them through the experimental `VariableService` (`MenuPlugin#getVariableService`).
* Servers sharing a MySQL or MariaDB database now keep each other up to date. A change to a player or global variable is announced to the other servers through a table of the database, read every `messaging-poll-interval` seconds (default 2), and they read the new value (`messaging-type: AUTO`, or `NONE` to turn it off). When a player moves to another server, the new server asks the old one to store the player's changes and reads them once it answers, so nothing done just before the switch is lost or read twice. A proxy (Velocity, BungeeCord) lets the player in on the new server before it disconnects them from the old one: until 10 seconds after the switch (or 3 times `session-handoff-timeout`), the changes the old server still makes for that player (delayed actions, close actions, console commands) are written and announced at once instead of waiting for the next batch. The new server waits at most `session-handoff-timeout` milliseconds (default 3000, raised to `messaging-poll-interval` + 1.5 seconds with a polled `messaging-type`) for an old server that does not answer: one that crashed, cannot reach the database or runs an older zMenu; it then reads anyway and logs a warning. `session-handoff-timeout: 0` reads at once. With a polled `messaging-type` (a table of the database), a switch takes about one `messaging-poll-interval`, and a change the old server makes after answering reaches the new one within one poll; `messaging-type: REDIS` makes both instant and is the setup to use for a network. zMenu reports another running server with the same `server-id`.
* Added `/zm storage migrate <type>` (permission `zmenu.storage.migrate`), which copies every zMenu data (player, server and global variables, this server's saved inventories, visited worlds and played animations) from the storage in use to another one: `SQLITE`, `MYSQL`, `MARIADB`, `POSTGRESQL` or `REDIS`, opened with the settings of `config.yml`. Run it twice within 30 seconds to confirm, with no player online, then set `storage-type` and restart. A type whose driver zMenu does not have yet is downloaded after setting `migration-target` and restarting once. `/zm storage status` (permission `zmenu.storage.status`) shows the storage in use, the server id, how changes reach the other servers, and what is in memory.
* Added MongoDB: `storage-type: MONGODB` keeps every zMenu data in MongoDB (settings in the new `mongodb` section of `config.yml`). Additions to a value are done by MongoDB itself (`$inc`), changes reach the other servers through an events collection read every `messaging-poll-interval` seconds (or Redis with `messaging-type: REDIS`), and players are handed over between servers like with MySQL. zMenu downloads the MongoDB driver on the next start. `/zm storage migrate MONGODB` copies an existing storage into it.
* Added `database-configuration.properties`: driver properties sent with every MySQL, MariaDB or PostgreSQL connection, for example `allowPublicKeyRetrieval: "true"` for MySQL 8 without TLS or `sslmode: "disable"` for PostgreSQL. In `database-configuration.yml`, each property replaces the one of the same name in `config.yml`. A failed `/zm storage migrate` caused by the database now logs the error message once instead of a second stack trace.
* Added `migration-database-configuration`: the connection settings `/zm storage migrate` uses for the target, value by value over `database-configuration` and `database-configuration.yml`, so data can be copied between two SQL databases, such as MariaDB to PostgreSQL, without changing the connection of the storage in use.
* zMenu no longer throws a second error while enabling when it cannot connect to its database.
* zMenu removes its packetevents listeners when it is disabled. packetevents used to keep calling them after a reload or a jar replacement, logging a "zip file closed" error on every packet.
* Added PostgreSQL: `storage-type: POSTGRESQL` uses `database-configuration`, and zMenu downloads the PostgreSQL driver on the next start.
* Added Redis. `storage-type: REDIS` keeps every zMenu data in Redis (standalone or Cluster, settings in the new `redis` section of `config.yml`): additions to a value are done by Redis itself, changes reach the other servers at once through pub/sub, and players are handed over between servers like with MySQL. `messaging-type: REDIS` uses Redis only to send the changes, with MySQL or MariaDB as storage. zMenu downloads the Redis client (Jedis) on the next start after one of them is set, and warns when Redis does not write its data to disk (`redis.require-aof: true` refuses to start then).
* Added storage providers (experimental API, `fr.maxlego08.menu.api.storage.spi`): zMenu now keeps its data through a `StorageProvider` chosen by `storage-type`. The built-in `zmenu:sql` provider serves `SQLITE`, `MYSQL` and `MARIADB` and `zmenu:memory` serves `NONE`. An addon can add its own backend by registering a provider in the new `STORAGE_PROVIDER` registry during `onLoad` and setting `storage-type` to its key, such as `myaddon:redis`. A `storage-type` that names no provider now disables zMenu with an error.
* Added the slot animation engine: an inventory can reveal its items one after the other when it opens and take them away when it closes, buttons can cycle their items while the menu stays open (idle animations), and an animation can be played on an open menu at any time. Built-in reveal orders: `sequential` (also `rows`), `horizontal_snake`, `vertical_snake`, `spiral`, `random`, `from_center`, `wave`, `checkerboard`, `columns`, `matrix` and `custom`. Menus configure them in YAML with zMenuPlus, which reads `open-animation`, `close-animation`, the button `animation` and `idle-animation`, the `animation` action and the files of zMenu's new `animations` folder (`fancy_open`, `glint`, `heartbeat`, `pulse`, `sparkle`, `wave_in`).
* Added the `features` section to `config.yml`, to turn off parts of zMenu a server does not use. A disabled feature registers nothing; a change applies after a restart, `/zm reload` only warns about it. First feature: `custom-items`, which turns off the `items` folder, its mechanics (`itemjoin`, `on-click`), the item update on join and `/zm giveitem`.
* Added `/zm resetanimation <player> [menu]` (permission `zmenu.animation.reset`) so an animation that plays once, or has a cooldown, plays again.
* Added the `max-animation-duration` (default 10000 ms) and `shared-idle-timer-threshold` (default 8) options to `config.yml`.
* Added the `enable-inventory-paths` option to `config.yml` (default `false`, nothing changes while it is off). When it is on, an inventory of zMenu is named by its path inside the `inventories` folder, without `.yml`: `inventories/shop.yml` is `shop` and `inventories/admin/shop.yml` is `admin/shop`, in `/zm open`, `/zm giveopenitem`, `/zm reload inventory`, the `inventory` action and button, commands and the API. The file name alone no longer opens an inventory of a sub folder, so several files with the same name in different folders are all loaded. A name without a plugin no longer opens an inventory of another plugin, which needs `plugin:name` (`zEssentials:baltop`), and the warning about a name provided by several plugins is no longer logged. The option applies when the inventories are loaded: `/zm reload` and `/zm reload config` load them again when it changed. The `zMenu:` prefix also takes a path (`zMenu:admin/shop`), as does `plugin: zMenu` in the `inventory` action and button, `fallback-inventory` of a dialog and the `chest` mode of `inventory-replacement`. Dialogs and bedrock inventories follow the same rule inside the `dialogs` and `bedrock` folders (`/zm dialog open admin/info`, `/zm bedrock open admin/form`, the `dialog` and `bedrock` actions, `dialog_list` entries, canvas refreshes and states), and keep opening by their declared `name`; as for the inventories, a name without a plugin then only names one of zMenu, and one of another plugin is suggested and opened as `plugin:name`. `/zm list` and the play-once animation history name a menu of a sub folder by its path too. `/zm resetanimation` now reads its menu and suggests it as `/zm open` does, so a menu of another plugin (`zEssentials:baltop`) can be reset, whatever the option. Patterns and action patterns are named by their `name` key, so their folders never mattered.
* Dialogs run their `open-actions` when they are shown and their `close-actions` when they leave the screen: a button that runs actions closes the dialog (`after-action: CLOSE`, Escape included when it presses such a button), another dialog or a menu opens over it, or the player leaves. Showing a dialog again while it is on the screen (a canvas refresh, a button with `after-action: NONE`) runs neither. `DialogInventory#getOpenActions()`/`getCloseActions()` return them (they were always empty). The server is not told when a button with only a static action (`open-url`, `run-command`...) or Escape on a dialog with no exit button closes it, so close actions do not run then.
* Values for one opening of a menu or a dialog: the `inventory` and `dialog` actions take `data: { target: "%player_name%" }`, and the menu reads them as `%open_<key>%` (title, items, actions; in a dialog its canvas, bodies, inputs and buttons). They are shown as written, never read as colours, MiniMessage tags or placeholders, so a home or a player name is safe there. They stay through pages, refreshes and canvas clicks, and `back` and `home` give a menu back the values it was opened with. `%zmenu_open_<key>%` reads them for the menu the player sees from anywhere else (a scoreboard, another plugin). Unlike `arguments`, which set values of the player for every menu, they belong to that opening only. API: `OpenData`, `MenuOpenRequest.Builder#data(key, value)` / `#data(OpenData)`, `MenuSession#data()`, `MenuHistory.Entry#data()`, `DialogService#open(MenuOpenRequest)` (returns an `OpenResult`; `OpenData#state` gives a dialog its initial canvas values, written when it is opened, not when a click draws it again).
* Canvas lists and dropdowns can take their entries from a plugin: `entries: { source: "myhomes:homes" }` on a `list`, `options-source: "myplugin:languages"` on a `dropdown`. A source is asked once per drawing, with the player, the values of the opening (`%open_<key>%`), the filter text and the page; a large source can give one page at a time and filter itself (then the list cannot set `filter-on`, and a dropdown cannot use it). In the list template, `%entry%` is the id of an entry, `%entry_<field>%` its fields, and `%entry_material%`, `%entry_amount%` and `%entry_item_name%` its item, all shown as written; an `item` element with `item: entry` draws the entry's item with its real tooltip, its icon being the entry's own, the element's `glyph`, `minecraft:item/<material>`, `minecraft:block/<material>`, then a barrier. The pack holds every vanilla item icon by default, once per row a list shows (a copy is a pointer to the client's texture, not an image), and zMenu warns about lists drawing icons at more than 8 heights. Dropdown options take the entry's `label` and `hover` fields, shown as written. An unknown source is listed in `/zmenu dialogs canvas` and shows nothing; a source that fails is logged once and its list shows `empty-text`. API: `CanvasSource`, `CanvasListSource`, `CanvasPagedSource`, `CanvasEntry`, `CanvasListQuery`, `CanvasPage`, `CanvasIcons` (`api.dialog.canvas.source`), `Registries.CANVAS_SOURCE`, `CanvasRenderContext#withEntry`, `#data` and `#scope` (`CanvasScope`, a cache for one drawing), `CanvasVariants#entryIcons` / `#entryIcon`, `CanvasBuilder#hasGlyph`.
* Plugins can react in Java to what players do in dialogs, written in YAML or not. Handlers are bound by the dialog's name (`<plugin>:<name>`, the plugin's own without a prefix) and the element, state key or button name, read in any case. They survive `/zm reload` and are removed when their plugin disables. Through `DialogService#handlers(plugin)`:
  * `onClick` runs on a click on a canvas `button`, `item` or the second click of a `confirm`, with the list and entry the element is drawn for and the open data. A button or item with a click handler is clickable without YAML actions.
  * `onChange` runs before a widget or a `canvas-*` action changes a value, and can refuse it.
  * `onResponse` runs on a dialog button running zMenu actions, with the values of the inputs.

  Each kind has a cancellable event that runs first: `CanvasClickEvent`, `CanvasStateChangeEvent` and `DialogResponseEvent`. Then come the handlers, then the YAML actions. A handler can skip the actions, refuse the change, or ask for a redraw, which keeps the data, the history and the page of the opening. API: `api.dialog.handler` (`DialogHandlers`, `CanvasClick`, `CanvasChange`, `DialogResponse`), `DialogService#name` and `#handlers`, `CanvasManager#click`, `#hasClickHandlers` and `#change`, `CanvasRenderContext#click` and `#hasClickHandlers` (see `MIGRATION.md`).
* Plugins can ship dialogs written in code. `DialogService#register(plugin, name, supplier)` loads a dialog from a YAML section built again at each dialog load, so it can follow the plugin's own configuration. `registerDefault` does the same for a dialog the server owner can edit: it writes `plugins/<plugin>/dialogs/<name>.yml` from the section when the file is missing, then reads the file. Either way the dialog is named `<plugin>:<name>`, like a file of that plugin, so the `dialog` action, `/zm dialogs open`, the canvas state and the handlers name it the same way. A file the plugin loaded under the same name wins, with a warning. Registered from `registerAddon`, the dialog is in the first resource pack; registered later, it loads at once and the pack is generated again on the next tick. The builders write that section with the same keys as a file: `DialogBuilder`, `DialogButtonBuilder`, `CanvasBodyBuilder`, `Canvas` and `CanvasElementBuilder` (`api.dialog.builder`), plus `set(path, value)` for any other key.
* Canvas `item` elements can be drawn as the real item, by the client itself (exact model, enchantment glint, any pack item) instead of a baked icon: `render: item` on the element, or `item-render: item` on the canvas for all its items. The canvas adds one small item body per real item after its own body, and the generated pack moves each item from that body's slot onto its place on the canvas; the element keeps its click area, tooltip and amount. A real item needs an item model without a placeholder, a fixed position, a height of 16 and a canvas whose size has no placeholder; otherwise `render: item` is an error (or, from `item-render`, the element keeps its glyph). Players the pack cannot draw an item for see its glyph, and a hidden element leaves an empty item body so the others keep their place.
* Canvases read the item definitions, models and textures of the pack ItemsAdder and Nexo last built (`output/generated.zip`, Nexo's `Pack.generation.output_path`), with the version overlays a client of the server's version applies and the textures an atlas renames: a Nexo item given by its `item-model` (`nexo:<id>`) gets its icon and can be a real item, obfuscated packs included. CraftEngine's zip is read the same way, overlays included.
* `minecraft-item` glyphs take the item's `custom_model_data` in brackets, `minecraft-item:stick[cmd=10000]` (or `[floats=…;flags=…;strings=…;colors=…]`), and baked icons follow it in `range_dispatch`, `select`, `condition` and tints: the icon of an ItemsAdder item, which is a vanilla item with a `custom_model_data`. A list entry whose item has a `custom_model_data` gets that icon first.
* Canvas icons read PNGs whose checksums are wrong, as the client does (ItemsAdder's protected textures).
* A canvas `item` whose `material` is a plugin item (`itemsadder:…`, `nexo:…`, `craftengine:…`) needs no `glyph` or `item-model` any more: its icon is the `material:<material>` glyph, found when the pack is generated from the item the plugin builds (its `item_model` and `custom_model_data`), and `render: item` draws the real item. A plugin that loads its items later gets them at its next pack generation; until then, or when the plugin is missing (the checker reports the glyph), the element keeps its place and draws nothing, and the rest of the canvas is drawn.
* On clients before 1.21.11, which find a canvas click or hover by its line, an area only takes the lines it mostly covers (it was one line too tall when it crossed a line by a pixel), the click glyphs of the first line no longer give every area a hover on that line too, and lines holding only clicks are as wide as the others (the client centered them, moving their clicks and hovers right by half the canvas).
* Clients before 26.1 see the icon of a real item instead of the real item: they ignore the `transformation` that moves it from its slot, so they drew every real item below the canvas. API: `CanvasManager#drawsRealItems(Player)`.
* Real items are written for each client version of the pack: when a version's item definitions or models differ (another vanilla client from 26.1, or a plugin's overlays), that version gets its own copies in an overlay `zmenu_real_<format>`, and a real item it cannot draw draws nothing there. Only with a target that holds overlays. API: `CanvasPackTarget#readPackFile(String, int, int)` reads a file as a client of another pack format gets it (ItemsAdder implements it; by default the same file for every version).
* API: `MaterialLoader#icon(String)` builds a material's item without a player (ItemsAdder, Nexo and CraftEngine implement it); `RealItemElement#isRealItem()`; `DialogCanvasBody.RealItem` reads its model from its element.
* Canvas elements can declare a real item, `CanvasVariants#realItem(item, dx, dy)`: an item the client draws itself, moved from the slot of its dialog item body. The pack then holds an item definition `zmenu:real/<namespace>/<item>/x<dx>_y<dy>`: the item's own definition with `oversized_in_gui`, each model moved by a `transformation` turned back through its `gui` display (not clamped, unlike the display translation), and an invisible anchor that makes it count as larger than its slot. An item whose definition or models cannot be read is reported and stays an icon.
* A dialog button can give several elements: `DialogButton#buildAll(context, output)` gives the element of `build` by default, and dialogs and dynamic (`index`) buttons now call it, so a button that overrides it adds several bodies or inputs in its place.
* Addons can write canvas widgets like the built-in ones, on the widget base now in the API (`api.dialog.canvas.widget`): `AbstractCanvasWidget` keeps the value in the canvas state (`%canvas_<key>%`), runs the change event and handlers, `on-change` and the redraw, and handles `enabled` and `hover`; `CanvasWidgetSettings.read` reads the shared keys (`key`, `default`, `keep`, `x`, `y`, `enabled`, `hover`, `escape-placeholders`, `on-change`) with the same errors as the built-in widgets, and `problems(width, height)` shows in `/zmenu dialogs canvas`. Also `AbstractPagedCanvasWidget` with `PageNavigation`, `CanvasWidgetPart`, `CanvasSections` and `CanvasManager#condition` (see `MIGRATION.md`). The built-in widgets are built on it; their YAML does not change.
* A dialog an addon loads after the resource pack was generated (`loadDialog`, `loadInventory`) now gets its images: the pack is generated again on the next tick, once for every dialog loaded in the meantime. A disabled plugin's dialogs are removed.

## Improvements

* Items whose material is `hdb:<id>` or `base64:<data>`, written without placeholders, are now cached like vanilla items instead of being built again on every render and refresh. A material the plugin could not give yet (HeadDatabase still loading) is not cached. API: `MaterialLoader#isCacheable()` (false by default) lets a loader whose item does not depend on the player opt in.
* A player looked up by name (`target-player`, the target of the `placeholder` requirement) no longer makes the server wait on a Mojang profile lookup: a name the server does not know is looked up in the background, and the cache of names is bounded.
* Bedrock buttons: `image-type` accepts a placeholder (`%player_platform%`-style expressions), resolved for each player when the form opens; an invalid value falls back to `NONE`. `DialogRenderContext` (and so `BedrockRenderContext`) is now a `BuildContext`, so any `Resolvable` can be resolved in a dialog or form.
* Bedrock inputs: a slider's `start`, `end`, `step` and `initial-value`, and a toggle's `initial-value`, accept placeholders, resolved for each player when the form opens; an invalid value falls back to the default (0, 100, 1, the middle, `false` for the toggle). The text input default already accepted placeholders.
* Dialogs: the `width` and `label-visible` of single option and text inputs, the `max-length` and `multiline` values of text inputs, the `start`, `end`, `step`, `initial-value` and `width` of number range inputs, the sizes and `show-decoration`/`show-tooltip` of item bodies, and the dialog `after-action` accept placeholders, resolved for each player when the dialog opens. An invalid value falls back to the default. `DialogInventory#getAfterActionResolvable()` and `#setAfterActionResolvable(...)` are added.
* `add` and `subtract` (the `data` action, `/zm players add` and `subtract`, and the MythicMobs `zMenuPlayerData` mechanic) now send the amount to the database, which adds it to the stored value. Two servers adding to the same value at the same time no longer overwrite each other. The additions to a player's value made between two batches are merged into one write.
* Player data is no longer read for every player at startup and kept for the whole uptime. A player's values are read just before they join and kept while they are online. An offline player looked up by a command or a placeholder is read in the background and kept for 5 minutes after the last lookup. Startup time and memory no longer grow with the number of players who ever joined.
* The inventories saved by menus with `clear-inventory` are read for each player before they join, instead of all at startup.
* Expired player data is now deleted from the database every 10 minutes; it used to stay until someone read it.
* The `/zm players` commands read an offline player's data first, then answer. A placeholder for an offline player whose data is not in memory yet shows the default value, then the real one on its next update.
* A player whose data or saved inventory cannot be read is refused at login with a message (`PLAYERS_DATA_LOAD_ERROR`), instead of joining with missing values that a menu could then overwrite. `PLAYERS_DATA_LOAD_FAILED` is sent when a `/zm players` command cannot read a player.
* `/zm reload` and `/zm reload inventory` no longer leave menus half-loaded: a menu file that cannot be read is reported and keeps its previous version, while every other menu is updated. The load events fire once the new menus are in place.
* A menu file with a YAML syntax error is now reported instead of being loaded as an empty 54-slot menu.
* Menus of other plugins stay available by name after `/zm reload`.
* `deleteInventory(String)` now returns `true` when it deleted a menu.
* Dialog buttons with `type: custom-click` (and the buttons of the config dialog and the back button of dialog lists) now use the same per-player click table as canvases instead of a Paper click callback, which the server kept for 12 hours after each opening. Opening a dialog forgets the buttons of the dialogs opened before, so they stop working at once, unless the new dialog fails to open; a dialog built for its `target-player` keeps its buttons for the player who sees it; `usage-limit` and `duration-limit` still apply (12 hours when `duration-limit` is not set). Addons building their own `ZDialogAction` can do the same with the new `DialogManager#clickAction`.
* Canvas `button` and `item` elements accept a `click` section, written like the action of a dialog button (`type: static` with `static-type: OPEN_URL`, `OPEN_FILE`, `RUN_COMMAND`, `SUGGEST_COMMAND` or `COPY_TO_CLIPBOARD`, or a type an addon registers), so clicking a glyph can open a link, run or suggest a command or copy a text. It replaces `actions`, `click-requirement` and `refresh`, which cannot be set with it; `custom-click` is refused there since `actions` already run zMenu actions.

## Fixes

* A delayed `withdraw` or `take_item` that fails stops the actions after it again: with a `delay`, the rest of the list ran at once whatever happened, so a reward could be given without the payment. Now the actions after such an action wait for it and run only if it succeeded; each of them still runs at its own delay, so the timing of a list does not change. API: `Action#canStop()`, `Action.runAll(actions, context, filter, onError)` (see `MIGRATION.md`).
* Shipped files: `default-items.yml` gives its item a `material` (it rendered as stone) and uses MiniMessage; a `default_values.yml` comment names `playtime_level`, the real key.
* The Bedrock example `modal-form.yml` no longer prints `%content%`, which a modal form has no value for.
* A Bedrock dropdown option's `id` is its answer: `%<key>%` is the chosen option's id when the options have one (`%<key>.id%` too), and `%<key>.index%` keeps its index. Before, the id was read and dropped. Options without `id` still answer with their index. API: `BedrockSimpleOption(String, boolean, String)`, `BedrockSimpleOption#id()`, `BedrockInputButton#choiceIds()`.
* The Bedrock examples `dynamic-bedrock-example.yml` and `dynamic-simple-bedrock-example.yml` are copied to `plugins/zMenu/bedrock/`: they were in the jar but never written out.
* The example `playtimes.yml` menu works: its `playtime_reward` pattern used `%remove_one_level%` and `%page%`, which no button gave, so the "claim the previous reward" and "redeem" states never showed. Each button gives `remove_one_level`, and the pattern defaults `page` to 1. A new install only.
* A pattern button written with the short `pattern.file` / `pattern.plugin` keys has its button types checked before the menu loads, like `file-name` / `plugin-name`.
* A colour written as a list of numbers between 0 and 255 (`[255, 128, 0]`) works: every entry was multiplied by 255, so it gave no colour. Lists of numbers between 0 and 1 work as before.
* An invalid `open-link.action` is a warning, and the link opens as `OPEN_URL`: the button failed to load.
* `inventory-replacement.mode` ignores case (`cumulus`): a lower-case mode threw and the menu failed to load.
* `clear-inventory-type` accepts `-` for `_` (`packet-event`): it fell back to the default mode, said only with debug on.
* The item keys `center-name` and `center-lore` work: they were read but never applied. Each centered line gets the spaces that put it in the middle of the widest line of the item's name and lore, measured in the client's default font (other fonts and resource packs make it approximate). Refreshed names and lore (`update: true`) stay centered.
* A hook that fails while it starts is no longer called at the later startup phases (it is still shut down): a half-started hook could register features that then failed. The anvil menu no longer throws when the NMS packet listener is not running; it opens without live renaming.
* `main-menu` is `basic_inventory` by default, a menu zMenu ships: the default `example` did not exist, so the main menu button, `/zm mainmenu` and the swap-hand key opened nothing. A warning is printed after the menus load when `main-menu` names no menu. An existing `config.yml` keeps its value.
* Updating a 1.1.x `config.yml` keeps its Discord anti-dupe alert: `enable-anti-dupe-discord-notification`, `anti-dupe-discord-webhook-url` and `anti-dupe-message` are written as a `discord` action in `anti-dupe-actions` (when it is empty) before the update removes them. They were deleted, and the alert stopped without a warning.
* On Minecraft 26.3 and later, the item component `swing-animation` (renamed `attack-animation` by Minecraft) is read again as `attack-animation`, with a warning: it was listed but ignored.
* The `arguments` of the `inventory`, `dialog` and `bedrock` actions without a name are numbered from 0, as with `/zm open`: they were stored as `-4`, `-3`…, so `%zmenu_argument_0%` was empty in a menu opened by an action.
* A menu with several paginated buttons has as many pages as the button needing the most: the page count came from the button with the most elements, so a button with fewer elements on fewer slots could not show its last pages.
* Folia: the `dialog` and `bedrock` actions open on the player's region thread, like `inventory`. They ran on the global region thread, so the open actions of the dialog (such as `give-item`) touched the player from the wrong thread.
* A `money` requirement or a currency deposit action whose `amount` is not a number (a placeholder that did not resolve, `1,000`) logs an error: the requirement is not met and the deposit is skipped. It threw, so the actions after the deposit and the `success` or `deny` actions of the requirement did not run.
* A `custom-model-data` rule matches an item whose value is in any of its `ranges` or `values`, as the `materials`, `names` and `tags` rules match any of their entries. It required all of them, so two separate ranges never matched.
* A button that cannot be loaded (an unknown type, a wrong value) is reported in the console, not only with `enable-debug`. An action that cannot be loaded (an unknown `currency`, a `teleport` coordinate that is not a number, an unknown toast type…) is reported and skipped, instead of making its whole button or menu disappear. A menu failing with such an error while it is loaded again (a pattern or setting it uses changed, an addon it waited for enabled) no longer stops the other menus waiting to load.
* Item `patterns` of banners accept lowercase colors and pattern types (`red:stripe_top`), like `banner` does, and firework `colors` accept spaces after the commas (`255, 0, 0`), like `color` does. An invalid firework color is reported and skipped instead of removing the button.
* Clear-inventory menus: when a player dies with a menu open, whether they keep their inventory is read after the other plugins changed it (an arena or PvP plugin setting `keepInventory`). It was read first, so items given back were lost when a plugin turned it off later, and dropped while kept when a plugin turned it on.
* API: `PluginVersion`, used by `@RequiresPlugin(version = …)`, compares versions segment by segment with a missing segment counting as 0: `0.9.5` passed a `>= 1.0` check and `2.0` was older than `2.0.0` (see `MIGRATION.md`).
* Dialog canvases: a `row` or `column` inside another one is sized by its `layout-width` and `layout-height`, as other children are: `layout-width: grow` or `100%` on a nested layout was ignored and it kept the width of its content (in list templates too). Without them it still takes its own `width` and `height`.
* Dialog canvases: the warning that the pack holds an element more than 256 times counts the elements in tab pages (and in other widgets holding elements) one by one. It added all the pages of a `tabs` widget together, so a canvas with large pages was reported while none of its elements was costly; the report now names the element, as `tabs: quest_list: ...`.

* Canvas `item` elements apply the `playerHead` (or `player-head`) of their item, as buttons do: a player head now shows the skin of the player named there, in its tooltip and as a real item. `ItemStackService#applyPlayerHead(itemStack, name)` gives a head a player's skin from code.

* An `Action` created in code runs: its chance is 100 until `setChance` is called (it was 0, so the action never ran without `setChance(100)`). Actions read from files are unchanged.
* The Javadoc of `MessageSender#sendTitle` gives the timings in milliseconds, as zMenu reads them, and `MenuView#setting` says it also reads an addon's `menuOverridable()` settings.
* Two dialog action buttons (`ActionButtonRecord`) with the same label, tooltip, width and action are now equal: the dialog actions (`static` and `custom`) compare their settings instead of being equal only to themselves.
* The errors of canvas elements name the dialog file (`plugins/zMenu/dialogs/shop.yml`) instead of `body.canvas.`, and the actions, requirements and items of canvas elements are loaded with that file.
* Fixed the amount of a canvas `item` moving left on items whose texture is narrower than 16 pixels (potions, sticks, nether stars...): it is aligned on the slot, like in an inventory, and the item's hover and click area covers the whole slot.
* Fixed the `default-value` of a Bedrock text input (`bedrock_text`) showing as the grey hint of an empty box instead of the text the box starts with. The hint now has its own key, `placeholder`. `BedrockTextInput` has a new constructor with the placeholder; the existing one now fills the box. The bundled `custom-form.yml` uses `placeholder`, and `dynamic-bedrock-example.yml` uses `initial-value` for its toggles (it used `default`, which nothing read).
* Fixed `take-item` taking what the player had when it was less than the amount, and the actions after it (the reward) still running: it now takes nothing unless the player holds the full amount, and stops the actions after it otherwise.
* Fixed the `item` requirement letting every player through when it had no `amount`, or a placeholder as `amount` (read as 0): the amount defaults to 1, can be a placeholder like `take-item`'s, and at least one item is required. API: `ItemPermissible#getAmount()` returns a `ResolvableInt` (see `MIGRATION.md`).
* Fixed `verification:` of `item` and `take-item` failing the button when written in lower case.
* Fixed a requirement that could not be loaded (an unknown `type`, a wrong value) being dropped, which let every player through when it was the only one: it now always denies, with an error naming the file.
* Fixed the Jobs requirement letting every player through when the job does not exist: it denies.
* Fixed a value a player typed (a multiline dialog input) adding commands of its own to `console-command`, `player-command`, `player-command-as-op` and `chat`: its line breaks become spaces in these actions. Any player can type a line break in a multiline text input, without a modified client. Not covered: an input with `enable-placeholders` turned on (its value is no longer treated as typed text, so its line breaks stay), and the canvas values (`%canvas_…%`). Do not use these in commands, or check them with a `regex` requirement first.
* Fixed dialogs trusting the values the client sends: a click whose values the dialog cannot send (an option that is not in the list, a number outside the slider or off its steps, a text longer than `max-length` or with line breaks in a single-line input, a missing value) is ignored and logged, so a modified client cannot pick an option it was not offered.
* Fixed the buttons of a dialog still working after it closed (`after-action: CLOSE`, a menu opened over it) and after `/zm reload`. A dialog closed with Escape is not covered, because the server is not told: its buttons keep working until their lifetime ends (12 hours unless the button sets `duration-limit`) or another dialog opens. Give buttons that grant something a `usage-limit` or a shorter `duration-limit`.
* Fixed an `item_drag` button handing the items placed in it back to the player while leaving them in the menu: when another plugin cancelled the death of a player with the menu open, the items could be taken a second time. The items now leave the menu as they are given back, a cancelled death no longer closes the menu, and a closed menu ignores clicks.
* Fixed an `item_drag` button letting a hotbar key or the offhand key put an item in a filled slot without the `check-item` or `rule` check.
* Fixed an `item_drag` button on page 2 or later losing its items when the menu closed.
* Fixed the text of an anvil menu skipping the checks of the vanilla anvil: a name longer than 50 characters is ignored, and colour codes and control characters are removed.
* Fixed a variable set to a value like `1e999999999` freezing the server while it was written: a number with more than 64 digits before or after its decimal point is text.
* Fixed `/zm open`, `/zm dialog open`, `/zm bedrock open` and `/zm giveopenitem` opening the menu (or giving the item) to the sender when the player named is not online, and `/zm giveitem` failing with an error in the console: they now say the player is not online (new message `command-player-not-online`).
* Fixed `/zm giveitem`, `/zm giveopenitem`, `/zm inventory restore`, `/zm dialog open` and `/zm bedrock open` changing another player from the thread of the sender on Folia: they now run on the thread of that player.
* Fixed a material of another plugin that does not exist (`oraxen:`, `slimefun:`, `nova:`, `hmc_cosmetics:` with no cosmetic equipped, an offline player or an unknown id) failing the whole button, and the `toast` action failing on one: the item is skipped with an error. The item of another plugin is now copied before zMenu changes it, so a Slimefun item is never changed in Slimefun itself.
* Fixed an `item_drag` button losing the items placed in it when the server stopped, when the player left in the tick they closed the menu, or when the player died without `keepInventory` (they are now dropped where the player died).
* Fixed an `item_drag` button giving its own item (and its error item) to the player on every close when `enable-anti-dupe` is `false`: they are always marked as menu items.
* Fixed an `item_drag` button refreshing on the region of the location of the player instead of the player's own on Folia.
* Fixed the item-join mechanic deleting the item in its fixed slot: that item now moves to another slot, or drops when the inventory is full.
* Fixed the `on-click` item mechanic running its `actions` when its `click-requirements` failed, and running twice for a click that fires for both hands.
* Fixed reading an expired variable deleting it in the database: when another server had just set it again, its new value was deleted. Expired values are only hidden, and removed by the periodic purge. The Redis purge also no longer deletes a value set again since it expired.
* Fixed one variable change the database refuses (a name longer than 255 characters, a number out of range) failing the writes of every player in the batch until all of them were dropped: a failed batch is written again change by change, so only the refused change waits and is dropped in the end.
* Fixed SQLite (the default storage) showing numbers like `0.30000000000000004` after adding decimals: numbers read from the database are rounded to the 10 decimals of the column.
* Fixed an addon loading its dialogs or Bedrock forms again keeping the old ones (and `getDialog` returning the oldest), and an addon's dialogs and forms staying loaded after it was disabled.
* Fixed a Bedrock modal form not opening when a view requirement hides one of its two buttons: the hidden button is shown empty and does nothing.
* Fixed `/zm players clear` (and the other variable deletes) being undone by a write already on its way to the database: when that write failed, it was tried again after the delete. A write that started before a delete is no longer tried again over it.
* Fixed a player change being kept back until the server stops when it was made at the moment their variables were dropped from memory (5 minutes after they left), or when a write failed after it: their variables are read again and the change is written with the next batch.
* Fixed a `seconds` too large for the `data` action (and the MythicMobs `zmenu data` mechanic) giving a value that expired at once or never: the expiry is capped at 100 years. A negative `seconds` now means "never expires" for `set` too, as it already did for `add` and `subtract`.
* Fixed the MythicMobs `zmenu data` mechanic only adding and setting whole numbers, and failing on a decimal value: it reads numbers like the `data` action.
* Fixed `/zm create` writing a menu file outside the `inventories` folder when the name holds `../` or an absolute path (it needs `zmenu.create`): such a name is refused. A name with folders (`shop/weapons`) creates them inside `inventories`. It also no longer reports a menu created when its file could not be written.
* Fixed one item whose `zmenu:owner` or item id tag was not valid (written by hand or by another plugin) stopping the update of every other zMenu item in the player inventory: that item is skipped.
* Fixed website downloads (`/zm download`, the marketplace and live sync) writing the file as it arrived, with no size limit: a download is written next to its file and moved in place once complete, and one larger than 8 MiB is refused.
* Fixed live sync sending its token to a relay without TLS: the website must give a `wss://` relay (or `ws://` on this machine, for a website run locally), otherwise the server is not linked, or keeps its current relay.
* Fixed a packet rewriter built for another Minecraft version (a missing method or class) breaking the packets of the player: like any other error of a rewriter, it is reported once and the packet goes on unchanged.
* Fixed an item built from an existing item (an item edited in place) being kept in the item cache and given to other players, and such a build returning the cached item instead of the edited one.
* Fixed the menu a player switches from writing its player inventory buttons over the buttons of the new menu during the tick before it closes (an animation or a refresh at that moment): the menu left stops writing in the player inventory at once.
* Fixed a delayed action (`delay`), a `refresh` or a `set-item` writing into a menu the player had already closed: a button set in the player inventory replaced the real item of that slot and was never removed, so the anti-dupe protection then flagged the player. A closed menu now ignores new items (`MenuView#addItem` returns `null`).
* Fixed a `NoClassDefFoundError` on every menu open on servers with Geyser and without Floodgate: Bedrock inventories use Floodgate's API, so they are now enabled only when Floodgate is installed, and zMenu warns when it finds Geyser alone.
* Fixed close actions opening a menu (`inventory`, the "reopen on close" setup) running for a player who had just disconnected: the menu was opened for the offline player, firing its open actions and keeping their session. A player who is no longer online can no longer be given a menu.
* Fixed a menu with `open-async` buttons staying half open, with the player's inventory emptied and its refresh tasks running, when writing the built items failed: the opening is now undone and the error logged.
* Fixed a live-sync button pattern being written outside the `plugins` folder when the website sent a plugin name of `..`: a plugin name can no longer start with a dot, and the pattern folder must be inside `plugins`.
* Fixed `batch-task: 0` (or a negative value) in `config.yml` turning off the batched writes, so player data was only written on quit and on shutdown: it now writes every second and logs a warning.
* Fixed one failed read of the animations a player has seen turning off the "once per player" animations for the rest of their session: the read is tried again, up to three times five seconds apart.
* An unknown `type` of a message in `messages.yml` now logs a warning naming the message and the valid types, instead of silently sending it in the chat.
* Fixed what a player typed in a command argument being read as MiniMessage and legacy codes when shown with `%zmenu_argument_<name>%` in items, titles and messages: a player could add colours, or a click or hover event, to a menu. It is now shown exactly as typed. `%zmenu_item_<source>_name%` and `_lore` show the item's own name and lore as they are, instead of being converted to legacy text and parsed again.
* Fixed zMenu's `%zmenu_…%` placeholders being left as written in compiled text without a viewer (console messages, a menu with an offline target): they are now resolved, with the value they give without a player. A placeholder that fails is left as written and its error is logged once, instead of failing the text.
* Fixed 17 `%zmenu_…%` placeholders throwing an error when asked without a player (PlaceholderAPI asks without one for scoreboards, holograms or the console): `player_page`, `player_next_page`, `player_previous_page`, `player_max_page`, `player_previous_inventories`, the `pagination_` ones, `statistic_hours_played`, `statistic_time_played`, `player_empty_slots`, `player_item_count_`, `item_`, `canvas_` and `argument_`. They now give the value they give for an offline player (`0`, `1`, an empty text), and `argument_` stays as written.
* Fixed `%zmenu_pagination_page_one_indexed_<id>%`, which always gave `0`: it was read as `%zmenu_pagination_page_<id>%` with the id `one_indexed_<id>`. A zMenu placeholder now goes to the longest name it starts with, and only that leading name is removed from its argument.
* Fixed an increment of a server or global variable (`data` action, `/zm variables add`) being lost when the database failed: every server showed the new value, but it was never stored. It is now written with the next batch, like a `set`.
* Fixed PlaceholderAPI placeholders typed by a player in a command argument being resolved when the argument was used in an action (`%zmenu_argument_<name>%`): text is now parsed once.
* Fixed buttons shown in the player inventory on a page other than the first landing in the wrong slot or page: their slot was moved by the size of the menu when loaded and by 36 when shown. `refresh` and `refresh-slot` also used the slots of the first page.
* Fixed items drawn by a slot animation in the menu (frames, revealed buttons, the end of an idle animation) having no anti-dupe mark with `enable-anti-dupe`. A player head's texture, found in the background, no longer changes an item already shown, nor replaces a button that took its slot since.
* Fixed a player who reconnected to the same server at once sometimes being recorded as offline, so a server they then joined read their variables without waiting for this one to write them.
* Fixed 15 "Unsupported class file major version 69" errors when zMenu starts on Paper 1.21.x: the item component loaders for Minecraft 26.x are compiled for Java 25, which Paper 1.21.x cannot read. zMenu now reads the version of each class file and skips the newer ones before loading them on servers before 26.1.
* Fixed `clear-inventory-type: PACKET_EVENT` buttons in the player inventory disappearing after a shift-click, a fast double click or a drag on them, until the next click: the client predicted the move and the server did not send the slot back, since it does not know the button is shown. The inventory is now sent again on the tick after any click in such a menu.
* `clear-inventory` no longer loses or duplicates items. The emptied inventory is now kept in the player's own data, saved by the server with the inventory itself, instead of in memory and the `saved_inventories` table: after a crash the player data holds the full inventory, or the emptied one with its copy, never one without the other, and the copy is given back when the player joins. When every stored item is still in its slot (a plugin that keeps inventories without the player data brought back the one from before the menu), the copy is not given twice: it is kept aside in the player data and logged. Menu items left in the inventory by a crash are removed when the player joins. It works with `storage-type: NONE` too. Giving the inventory back is one careful step for closing the menu, switching menus, quitting, dying and stopping the server: the items go back in their slots and the items the player got while the menu was open are kept. Fixed:
  * the off-hand item lost when the player quit or the server stopped with the menu open;
  * the saved inventory lost when switching from a `clear-inventory` menu to a `PACKET_EVENT` one, and duplicated when switching the other way;
  * items taken from the player in a `PACKET_EVENT` menu coming back when switching to a menu without `clear-inventory`;
  * buttons of the previous menu left as real items, or real items deleted, when switching between the two modes;
  * items the player got while the menu was open (given by a plugin, a command…) lost when switching to a menu without `clear-inventory`, quitting, dying, stopping the server, or when they landed in the slot of a hidden button, and an off-hand item lost;
  * dying without `keepInventory` dropped only the saved items and the armor: the drops are now what they would be without the menu (no buttons, no curse of vanishing items), and with `keepInventory` the player keeps everything;
  * other plugins seeing the emptied inventory when the player quits: it is given back at the lowest priority, before them;
  * a `player-inventory` button replacing the player's item in its slot, in a menu without `clear-inventory` or when the item got there while the menu was open: the item is now set aside (in the player data, like the rest) and given back in its own slot when the player leaves the menu, quits, dies or rejoins after a crash. When switching menus, the buttons of the menu left are removed first, so the items given back keep their slot;
  * slot and idle animations erasing or replacing a real item in the player inventory (with `PACKET_EVENT` the real items stay in place, so an animation over a player inventory button could delete them), or leaving the button's item as a real item when an idle animation ended: animations now only draw over menu items, and what they draw is always marked;
  * the inventory staying emptied when the menu could not be shown (another plugin cancelled the opening, building it failed, including an error in a button while a menu is built at once, the player left meanwhile), and a `clear-inventory` menu opened with `open-async` showing the real inventory when the previous menu was closed while it was being built: the player gets back what they had, the menu they still see included. API: the new `CloseReason.OPEN_FAILED` closes such a view, without running its close actions.
  Items that do not fit are never dropped: they are kept in the player data and given back as soon as there is room. An item that can no longer be read (server downgrade, removed item plugin) is kept aside in the player data, never deleted. Inventories saved by zMenu 1.1 are given back the same careful way and deleted from `saved_inventories` once the player data holding them is saved; each entry given is remembered in the player data, so a row read again (its deletion failed, or the server stopped first) never gives anything twice. API: `InventoriesPlayer` and `InventoryPlayer` are replaced by `ClearedInventoryService`, `ClearInventoryMode#restore` by `reveal` (see `MIGRATION.md`).
* Buttons shown in the player inventory (`player-inventory`) are now always marked as menu items, whatever `enable-anti-dupe` says, with the menu that shows them. They are removed from the player inventory and the cursor as soon as the menu closes (they stayed one tick, long enough to drop or move them), and when the player quits even with anti-dupe off. An item given to the player while the menu is open no longer stacks onto a button and disappears with it. A `set-item` action with `dupe-protection: false` still marks the items it writes in the player inventory.
* The anti-dupe listener is always active and also covers the number keys and the off-hand key in inventories, swapping hands with the off-hand key, eating, interacting with an entity and hoppers picking items up; a dropped button is removed from the drops of a dying player. A menu item of the menu the player has open is no longer deleted when a click on it is not cancelled: the click is cancelled and the item stays.
* Menus with an `open-async` button no longer create their inventory or place the fill items off the main thread: items are built in the background, then written and shown on the player's thread. Their opening now ends like any other, so `MenuListener#onInventoryPostOpen` is called, the view is marked open only once it is shown, and a view closed while it was being built is never shown. Refreshes of such a menu no longer wait a tick.
* `/zm dialog open` suggested a dialog loaded by another plugin as `zMenu:name`, which did not open it; it is now suggested with its own plugin. The dialog and bedrock suggestions no longer keep a deleted one.
* A saved inventory given back to a player when the server stops is now removed from the database, so the player no longer gets the same items a second time on their next join.
* Database writes now run one at a time, in the order they were made. A saved inventory could be deleted before it was written, leaving a copy that was given back again later, and a player data value removed right after a change could come back.
* The items given the first time a player enters a world no longer read the database on the main thread at every join and world change: the visited worlds are read once, off the main thread, and kept until the player leaves.
* Player data is now safe to read from placeholder threads and Folia region threads.
* The worlds a player has visited are read back correctly. They always came back empty, so the items of a first world visit were given again at every visit.
* The animations that play once or have a cooldown are now remembered after a restart. Reading them back always failed, so they played again after each restart.
* Saving a player's inventory replaces the copy saved before instead of adding another one.
* On MySQL and MariaDB, two servers adding to a value that does not exist yet could make the database cancel one of the additions (deadlock). zMenu now runs a cancelled change again, so both additions count.
* Stopping zMenu waits for an event read in progress before closing the database.
* The `lore` item verification was never registered, so it silently compared the whole item instead; it now compares only the lore.
* `/zm reload command` reports again whether the commands were reloaded, and names a command it cannot find.
* The `block` argument type of custom commands was registered as a second `material` type and could never be used; it now exists and accepts only materials that are blocks.
* Without PlaceholderAPI, a `%` typed into a dialog input could come out as an invisible character in item names and lores; every placeholder path now restores it.
* The `back` and `home` buttons kept their target menu in the button, shared by every player, so two players opening the same menu could be sent to each other's previous menu. They now read the history of the player who clicks.
* The `jump` button opened the next page then its own page, two openings for one click, and dropped the menu history; it opens its page once and keeps the history like `next` and `previous`.
* `back` returns to the page the player left instead of page 1.
* The menu a player sees (`getCurrentPlayerInventory`, now `MenuService#session(player).currentMenu()`) is forgotten when they leave the menus, instead of only when they quit; it was also recorded for a menu its open requirement refused.
* `back` now works from a dialog or a Bedrock form opened from a menu (the `back` action used to find nothing there), and dialogs and Bedrock forms use the page and the history a `PlayerOpenInventoryEvent` listener sets.
* A player disconnecting or kicked with a menu open now closes it: its close actions and `MenuCloseEvent` run, and the items they put in `item_drag` slots are given back instead of lost.
* A failed database write no longer loses the player variable changes of that batch: they are written again by the next batches, and dropped with an error only after 30 failures in a row. API: a `VariableStore` writing a batch without a transaction fails with `UnappliedMutationsException` listing the changes it did not write, so additions are not counted twice.
* An item built from the item cache is a copy: giving it (`item-give`, `/zm give`) could change the amount of the cached item, so later gives handed out fewer items until a reload.
* `/zm reload` and joining no longer remove the custom item id from players' items whose id is not loaded, such as after an error in `items/*.yml`; they work again once the file is fixed.
* A shift-click or a double-click in the player inventory no longer moves items into a menu with a draggable button: they could land in an empty slot and be lost when it closed.
* `/zm reload` sends the command tree to online players once, instead of once per YAML command (paper-dispatch 1.2.1).
* A command whose name or alias is the alias of another command is refused with an error naming that command, instead of silently removing it.
* A title animation started for a window the player already left is no longer started, and starting one stops the one it replaces: such an animation kept resending an old window, without end with `cycles: 0`.
* A menu's `local-placeholders` no longer leak into the global placeholders of the menus loaded after it. API: `MenuPlugin#getGlobalPlaceholders()` is unmodifiable.
* The click cooldown, the default player values and the global placeholders are safe to read on Folia and from asynchronous placeholder requests during `/zm reload`.
* Small leaks: the inventory resync of `packet_event` menus is no longer lost for a player who disconnects right after a click, the canvas warnings remember at most 1000 values, and a menu failing to open after its player left no longer creates a new session for them.
* An addon that disables leaves nothing behind in zMenu: the registries it created (it can create them again when enabled once more instead of skipping the rest of its registration), its registry and menu listeners, its mechanic listeners, commands and menus are removed with it.
* A storage that fails to open (wrong password, Redis without AOF and `require-aof`, a failed migration, `/zm storage migrate` to an unreachable database) closes its connection pool instead of keeping it and its threads.
* `/zm download` has connection and read timeouts, checks the allowed hosts at every redirect (also 307 and 308, and relative ones) and no longer follows a redirect when it downloads the file; a response without a content type is an error instead of an exception.
* A menu waiting for a pattern or a plugin no longer risks a `ConcurrentModificationException` when what it waits for arrives.
* The bStats metrics of zMenu were sent under the name `zAuctionHouseV2`.
* `disable-double-click-event: false` now lets double clicks run a button's actions; it had no effect.
* A `config.yml` that cannot be read on `/zm reload` keeps the current settings instead of switching every setting back to its default.
* Loading a menu file of an addon again replaces its menu instead of keeping both.
* A player who quits while their played animations are still being read no longer stays in memory.
* When writing the variables of a player who leaves fails, zMenu tries twice more before handing the player over to the next server, which then reads their latest values instead of older ones.
* Disabling zMenu removes its resource pack listener from the open connections and stops the Redis subscriber even when it is still connecting.
* A failed database read no longer gives the first world join items again, nor plays again the animations played once: they are skipped until the next join. API: `StorageManager#getVisitedWorlds` and `#loadPlayedAnimations` throw `StorageReadException` instead of returning an empty result.
* Fixed `permission:` written as a list on a button: it also added a permission named after the whole list (`[a, b]`).
* Fixed namespaced enchantments (`minecraft:sharpness:2`, `myplugin:custom,1`): they could not be read; enchantments from datapacks and plugins are found in the registry.
* Fixed wildcard item rules (`items: ["myplugin:sword_*"]`): every character but `*` is now matched as written; `+`, `(`, `[` and others were read as regular expression syntax.
* Fixed the anvil menus: the rename redirect of a menu stayed on its closed queue when the anvil opened after it was cancelled, and the result slot was sent with a fixed state id the client could reject.
* Fixed the `packet_event` title change: it resent the content of the window as it was when opened instead of its current content, and failed when no content had been sent yet.
* Fixed loaders annotated with both `@UntilVersion` and `@RequireSupport`: the support was not checked.
* Fixed the Bedrock forms of players who quit staying in memory, and their tracking being unsafe from Geyser threads.
* Fixed a crash recovery giving twice an item set aside from a slot (a player item under a button) when another plugin had already put it back: the record is kept aside as a suspected duplicate, like an emptied inventory still in place.
* Fixed the join items with `prevent-inventory-modification` and a fixed slot: they could be moved while a chest or a menu was open, with a number key or the offhand key from another slot, or dragged.
* Fixed a click on a dialog canvas widget, or a canvas button with `refresh: true`, dropping the history of the dialog: a `back` after it found nothing to go back to.

## Internal Changes

* Removed `HeadDatabaseListener`, which was never registered: HeadDatabase heads are loaded when an item is built for a player.
* API: `%zmenu_…%` placeholders are `ZMenuPlaceholder` (`ZMenuPlaceholder.exact(name)` / `prefix(name)`, `withoutPlayer`, values as `text`, `plain` or `component`) and are resolved by `PlaceholderService` (`MenuService#getPlaceholderService()`: `find`, `resolve`, `parse`), which indexes `Registries.PLACEHOLDER` instead of scanning every placeholder for each key, and reads text with one scanner instead of a regular expression. The text engine, the PlaceholderAPI expansion and `MenuPlugin#parse` all go through it. `LocalPlaceholder` and `AutoPlaceholder` are removed; `MenuPlugin#registerPlaceholder` keeps its signature. Every placeholder keeps its name and value (see `MIGRATION.md`).
* The NMS module (anvil rename packets, packet listener, resource pack answers while joining) is compiled against Paper 1.21.4, the oldest version zMenu supports, instead of 1.21.1, and is now `NMS/v1_21_R3`. Its dev bundle is remapped with Java 21, which the 1.21.4 remapper needs. `runServer1_21_4` starts a Paper 1.21.4 test server.
* Added typed registries (`RegistryManager`, `Registries`): namespaced keys, an owner for every entry, duplicates refused, static registries frozen once the server has loaded, and reloadable registries rebuilt and swapped as a whole. zMenu's own menus now live in the `Registries.INVENTORY` registry.
* Added open registries (`RegistryType.createOpen`): they accept entries at any time and drop those of a plugin when it disables. `WritableRegistry` gains `unregister(Key)`, `unregisterAll(owner)` and `register(owner, value, aliases)`, which registers every name or none. `ZMenuKeys.parse` turns any name into a key, so the names plugins registered before the registries keep working: spaces, `-` and every other character a key cannot hold are read as `_` (`Play Animation` is `zmenu:play_animation`, `Shop+Buy` is `zmenu:shop_buy`), the same way when a loader is registered and when a file names it. `ZMenuKeys.tryParse` returns null for a null or blank name.
* Dialog button action types live in the open `Registries.DIALOG_ACTION` registry. `DialogActionLoader` moved from the Paper hook (`fr.maxlego08.menu.hooks.dialogs.loader`) to the API (`fr.maxlego08.menu.api.loader`) and is `Keyed` instead of having `getType()`; `DialogActionLoaderRegistry` is removed, so addons register their loaders with `RegistryManager#writable(Registries.DIALOG_ACTION)`. The `type` of a dialog button or of a canvas `click` is read like any key (`custom-click` is `zmenu:custom_click`), and an addon's type is written with its namespace (`myaddon:type`).
* Requirement types live in the open `Registries.PERMISSIBLE` registry; `PermissibleLoader` is `Keyed`. `ButtonManager#registerPermissible` and `getPermissibles()` are deprecated for removal: the old register logs a name already taken instead of replacing the existing type, and `getPermissibles()` returns a copy.
* Action types live in the open `Registries.ACTION` registry; `ActionLoader` is `Keyed` (its first name) with `aliases()` (the others). `ButtonManager#registerAction` is deprecated for removal and logs a name already taken instead of replacing the existing action. Every spelling of an action name now works: `console commands`, `console-commands` and `Console_Commands` are the same type.
* Button types live in the open `Registries.BUTTON` registry; `ButtonLoader` is `Keyed` (its name) with `aliases()`. `ButtonManager#register`, `unregister`, `unregisters(Plugin)`, `getLoaders(Plugin)` and `ButtonLoaderRegisterEvent#register` are deprecated for removal; a button type registered twice is now logged instead of throwing `ButtonAlreadyRegisterException`. A plugin's button types are removed when it disables.
* Item rule types live in the open `Registries.RULE` registry; `RuleLoader` is `Keyed` (its type) with `aliases()`. `RuleLoaderRegistry` and `ButtonManager#registerRuleLoader` are deprecated for removal; `registerRuleLoader` now registers in `Registries.RULE`.
* Material loaders live in the open `Registries.MATERIAL_LOADER` registry; `MaterialLoader` is `Keyed` (its prefix). `InventoryManager#registerMaterialLoader` and both `getMaterialLoader` methods are deprecated for removal.
* Item components live in the open `Registries.ITEM_COMPONENT` registry under `minecraft:<name>` (also readable as `<name>`) or `<plugin>:<name>`; `ItemComponentLoader` is `Keyed`. `ComponentsManager#registerComponent` is deprecated for removal and logs a name already taken instead of throwing `ItemComponentAlreadyRegisterException`, which is deprecated.
* Custom command argument types live in the open `Registries.COMMAND_ARGUMENT_VALIDATOR` registry; `CommandArgumentValidator` is `Keyed` (its type). `CommandManager#registerArgumentValidator`, `unregisterArgumentValidator` and `getArgumentValidators` are deprecated for removal.
* Custom item mechanics live in the open `Registries.MECHANIC` registry; `MechanicFactory` is `Keyed` (its id). `ItemManager#registerMechanicFactory` is deprecated for removal.
* Button and inventory options live in the open `Registries.BUTTON_OPTION` and `Registries.INVENTORY_OPTION` registries, as `ButtonOptionType` / `InventoryOptionType` (`of(plugin, MyOption.class)`). The `InventoryManager` option methods (`registerOption`, `unregisterOptions`, `getOptions`, `getOption` and their inventory counterparts) are deprecated for removal, and a plugin's options are removed when it disables.
* Added `Inventory#key()` (`plugin:file`) and key-based methods on `InventoryManager`: `getInventory(Key)`, `getInventoryKeys()`, `deleteInventory(Key)` and `openInventory(Player, Key)`. The name-based ones (`getInventory(String)`, `getInventoryNames()`, `openInventory(Player, String)`…) are deprecated for removal and delegate to them; `findInventory(String)` reads a name written by a user.
* Slot animation types are registered with `InventoryManager#registerSlotAnimation(Plugin, SlotAnimationLoader)`; zMenu's own are `@AutoSlotAnimationLoader` classes. Named animations live in the reloadable `Registries.ANIMATION` registry; a plugin adds its own with `AnimationManager#registerAnimation(Plugin, Animation)` (or a `CustomAnimation` with a key such as `myplugin:glow`), reads them with `getAnimation(Key)` or `findAnimation(String)`, and plays them with `play(Player, Key, AnimationPlayback)`. Animations are listened to through `AnimationStartEvent` and `AnimationEndEvent`. Which animations a player has already seen is read and reset through `AnimationManager#getHistory()` (`AnimationHistory`).
* Added a database table remembering the animations a player has seen.
* Deprecated for removal on `InventoryManager` the methods that only repeat `MenuPlugin` (`getScheduler()`, `getEnchantments()`, `getFontImage()`, `getMeta()`, use `MenuPlugin#getMetaUpdater()`) and the ones meant for zMenu itself (`load()`, `loadButtons()`, `loadElement(...)`, `loadClicks(...)`, `loadYamlConfiguration(File)`, `sendInventories(...)`, `createNewInventory(...)`, `sendMessage(...)`, `getPluginIgnoreCase(String)`). Deprecated `MenuPlugin#isPaper()`, `isPaperOrFolia()` and `isSpigot()`: zMenu only runs on Paper.
* The page of the inventory a player opened last moved to `PaginationManager#getMenuPage(UUID)`, `getMenuMaxPage(UUID)` and `setMenuPage(UUID, int, int)`; `InventoryManager#getPage`, `getMaxPage` and `setPlayerPage` are deprecated for removal and delegate to them.
* `ContainerInventory` gains `setSlotAnimation` and `setCloseAnimation`, so an inventory option can set the animations of a menu. `SlotAnimationSettings`, `ButtonAnimationSettings` and `ButtonIdleAnimation` write themselves back with `serialize`.
* Added the `Feature` enum and `MenuPlugin#isFeatureEnabled(Feature)`. When `Feature.CUSTOM_ITEMS` is disabled, `MenuPlugin#getItemManager()` returns a manager that knows no item and ignores mechanic and listener registrations.
* Added `SoundService` (`MenuPlugin#getSoundService()`), which creates a sound (`create`, `createRandomPitch` for a pitch picked in a range) and reads one from a configuration section (`load`: `sound`, `volume`, `category`, `pitch` as a number or `[min, max]`), and `MenuPlugin#readYamlFile(Path)`, which reads a YAML file through zMenu's file cache. The two `InventoryManager#createSoundOption` methods are deprecated for removal and delegate to `SoundService#create`.
* Added `ItemStackService` (`MenuPlugin#getItemStackService()`), which loads menu items (`load`), converts an item into a menu item (`fromItemStack`), writes and reads items as base64 (`serialize`, `deserialize`), applies the skin of a `player-head` (`applyPlayerHead`) and finds an item comparison by name (`getVerification`). Item comparisons live in the open `Registries.ITEM_VERIFICATION` registry and `ItemStackSimilar` is `Keyed`. The matching `InventoryManager` methods (`loadItemStack`, `toMenuItemStack`, `serializeItemStack`, `deserializeItemStack`, `postProcessSkullItemStack`, `registerItemStackVerification`, `getItemStackVerification`, `getItemStackVerifications`) and `MenuPlugin#loadItemStack` are deprecated for removal and delegate to them; `InventoryManager#saveItem` is deprecated as the `/zm save` command.
* Deprecated `InventoryManager#openInventory(Player, Inventory, int, Inventory...)` for removal; use the overload taking a `List<Inventory>`.
* Deprecated `PlatformType`, `@PaperOnly` and `@SpigotOnly` for removal: zMenu only runs on Paper. A class marked `@SpigotOnly` is still never loaded.
* Deprecated for removal the API types zMenu never uses: `NoneButton` (extend `Button`), `ClickAction`, `TrimHelper`, `ZPersistentDataType`, `ZDamageReductionRecord`, `ZToolRule`, `ResolvablePlayerProfile` (see `ResolvableProfileResolvable`), `ItemCreateException`, `StringConsumer` and `ReturnConsumer` (use `java.util.function.Function`), `ItemComponentLoaderInterface` and `EnumInventory.INVENTORY_MARKETPLACE`.
* Deprecated for removal `BaseInventory#getSpigotInventory()` (use `getInventory()`, it returns the same inventory), `InventoryEngine#setMaxPage(int)` and `MenuItemStack#setNeedPlaceholderAPI(boolean)` / `setCacheItemStack(ItemStack)`, which zMenu sets itself.
* Deprecated for removal the pre-1.9 parts of `Potion`: `fromDamage(int)`, `toDamageValue()`, `getNameId()`, `getBrewer()` and `setPotionBrewer(PotionBrewer)`.
* Removed the NMS item tagging used to detect duplicated items before 1.14 (`NMSDupeManager`) and the modules it needed (`NMS/Base`, `NMS/v1_20_R3`, `NMS/v1_20_R4`); duplicated items are always detected through the persistent data container.
* Removed the code paths for Minecraft versions older than 1.20.6 (`NmsVersion`, `NMSUtils`, the NMS reflection of the item serializer, titles and action bars, numeric material ids, the old toast format and the unused legacy `ItemStackLoader`).

# 1.1.2.1

## New Features

- **`database-configuration.max-lifetime` option**: new `config.yml` key, in seconds (default `1800`), that sets
  the maximum lifetime of a pooled MySQL/MariaDB connection. It is passed to Sarah as the HikariCP max lifetime.
  `0` keeps connections until the pool closes, a missing or negative value keeps Sarah's default of 30 minutes,
  and Hikari requires at least 30 seconds. The value is also read from the global database configuration when
  one is used. Sarah was updated from `1.25` to `1.26`.
- **API: `ButtonManager#registerRuleLoader(RuleLoader)`**: third-party plugins can now register their own rule
  types (and their aliases), usable in the `rule` section of `item_drag` buttons and in the `item-rule`
  requirement. Until now only loaders annotated with `@AutoRuleLoader` inside zMenu were discovered.
- **API: ItemStack serialization and SoundOption factory**: `InventoryManager` now exposes
  `serializeItemStack(ItemStack)`, `deserializeItemStack(String)` and
  `createSoundOption(String soundName, String categoryName, float pitch, float volume[, boolean isCustom])`,
  which resolves the sound through XSound and returns `null` when the sound is unknown.
- **API: item update hooks**: added `InventoryListener#updateItem(BaseInventory, boolean inPlayerInventory, ItemButton)`,
  called when an already-placed button's item is replaced after the inventory opens (returning `true` skips the
  default placement), `ItemButton#setDisplayItem(ItemStack)` and
  `VInventory#updateItem(boolean inPlayerInventory, int slot, ItemStack, boolean enableAntiDupe)`.

## Improvements

- **Memory usage**: several caches and per-player maps that kept growing over time are now bounded or cleaned up:
    - The PlaceholderAPI result cache (`enable-cache-placeholder-api` / `cache-placeholder-api`) is now a bounded
      cache (10,000 entries) whose entries really expire after the configured duration. Expired entries used to
      never be removed.
    - `OfflinePlayerCache` no longer caches online `Player` objects, which could stay in memory after a logout.
      The cache is also cleared on `/zm reload` and when the plugin is disabled.
    - `ItemStackUtils` no longer keeps every serialized or deserialized item in a static map.
    - Command player arguments, on-click item mechanic cooldowns, `item_drag` task states and PacketEvents fake
      inventory contents are now removed when the player disconnects (or the inventory closes).
    - The PacketEvents title and title-animation listeners now remove a player's data when they disconnect.
- **Refreshing buttons on Folia**: buttons refreshed on a timer (`update` / `refresh-on-click` refresh
  requirements and the inventory `update-interval`) now run on the viewing player's scheduler instead of a
  shared `java.util.Timer` thread. Every refresh task of an inventory is cancelled as soon as it closes, and a
  slot's old refresh task is cancelled when it gets a new one, so tasks no longer pile up.
- **Item check after `/zm reload`**: the custom-item inventory check now runs on each player's own scheduler
  instead of one async task for all players, so player inventories are no longer accessed off-thread.
- **Button commands scheduling**: console and player commands of a button (except those sent through the
  player's chat) are now always scheduled, on every platform: on the player's scheduler, or on the next tick for
  the console. On Spigot/Paper they used to run immediately, so they may now run one tick later.
- **Performance**: the `getTopInventory` method lookup, used on every click, move and packet, is now cached per
  view class instead of being resolved by reflection each time. The move/teleport distance check exits early
  when `close-inventory-on-move` is disabled. Color translation (`color()` / `colorReverse()`) reuses
  precompiled patterns and skips hex processing when the text has no `#`.
- **More configuration warnings**: zMenu now logs a warning, with the file and button path, instead of silently
  ignoring:
    - an `ANVIL` inventory loaded below Minecraft 1.21 (the menu falls back to a chest and `rename-requirements`
      do not run);
    - a `title-animation` section with no matching title animation provider (PacketEvents is probably missing);
    - an unknown `item_drag` check-item `type` (it still falls back to `full`);
    - a `ButtonOption` class that cannot be instantiated (reported once per class).
- **Button options**: `ButtonOption` classes no longer need a public constructor that takes a `Plugin`; a public
  no-argument constructor is used as a fallback. Before, such an option was silently dropped.
- **Title animation provider**: `title-animation.plugin` is now matched case-insensitively, and when `plugin` is
  omitted the first registered provider is always used, instead of an arbitrary one.
- **`/zm dumplog`**: the uploaded log URL is now always sent as a clickable link, on every platform.
- **Bundled dialog examples**: the default dialog files now use `after-action` (the key the loader actually
  reads, `after_action` was ignored) and list its real values (`CLOSE`, `NONE`, `WAIT_FOR_RESPONSE`). Text inputs
  in the examples and in `bedrock/custom-form.yml` now use `default-value` instead of `initial-value`. Existing
  installs keep their files and must rename these keys by hand.
- **API: removed `Tuples`**: the unused record `fr.maxlego08.menu.api.utils.Tuples` was deleted from the API
  module. This is a breaking change for plugins that referenced it.
- Builds are now reproducible (fixed file timestamps and order in the jars).

## Fixes

- **`/zm download` check was inverted**: the command was blocked when `enable-download-command` was `true` and
  allowed when it was `false`. It now runs only when `enable-download-command: true` is set. The error message
  also points to `config.yml` instead of `config.json`.
- **Invalid `item_drag` rules**: when the `rule` section of an `item_drag` button is invalid, the button now
  refuses every item and logs a warning. It used to accept any item.
- **Player heads in player-inventory buttons**: a `player_head` button placed in the player inventory now
  receives its asynchronously loaded texture in the player inventory slot, instead of the same slot number of
  the menu. With the PacketEvents clear-inventory mode, the late head update is sent by packet without modifying
  the real inventory.
- **Paper 26.3 item components**: the `Paper-26-3` hook (components such as `attack_animation`,
  `interact_animation`, `mob_visibility`, `provides_pottery_pattern`, `sign_text`, `villager_food`, `waxed`) is
  now packaged in `zMenu.jar`. It was missing, so these components were unavailable.
- **MythicMobs items**: `mythicmobs:` materials now generate the full item (name, lore, enchantments, NBT...)
  instead of returning Mythic's cached base item.
- **`%zmenu_player_previous_page%`** no longer returns a negative value on the first page.
- **`%zmenu_statistic_hours_played%`** returned minutes instead of hours.
- **Case-insensitive action registration**: actions registered by third-party plugins with uppercase or
  mixed-case keys through `ButtonManager#registerAction` could never be found.
- Opening a menu with PacketEvents fake-inventory contents no longer spams debug lines in the console.

# 1.1.2.0

## New Features

* Added DeluxeMenus conversion support with `/zm convert deluxemenus [menu]` (also available as `dm`), allowing DeluxeMenus configurations to be converted into zMenu inventories and reporting unsupported or partially converted features.
* Added ItemStack-to-zMenu conversion support, including conversion of supported Minecraft item components.
* Added serialization support for inventories, menu items, buttons, actions, requirements, item components, commands and related API objects, allowing these objects to be written back in the format understood by zMenu.
* Added parent/child placeholder scopes and placeholder modifiers, while improving placeholder processing performance.
* Added inventory replacement modes with support for `CUMULUS` and `CHEST` (bedrock player).
* Added support for using Bukkit dye color names when parsing colors, including `minecraft:<color>` names.
* Added the `dialog_list` dialog type, the last vanilla dialog type zMenu did not support. It shows one button per dialog listed under `dialogs:`, labelled with that dialog's `external-title`. Entries are zMenu dialog names (`name` or `plugin:name`) or vanilla/datapack dialogs (`registry-key: minecraft:server_links`). Options: `number-of-columns`, `button-width`, an optional `exit-button`, and a `back-button` that is added to listed dialogs without an exit button so players can return to the list. Listed dialogs whose `open-requirement` the player does not meet are hidden. How many lists can be nested inside each other is set by `dialog-list-max-depth` in `config.yml` (default 4). See `dialogs/dialog_list-dialog.yml`.

## Improvements

* Dialogs now read `external_title` as well as `external-title`. The shipped example dialogs used `external_title`, which was ignored. An empty external title is no longer sent, so the client falls back to the dialog name.
* `server_links` dialogs without a `server-links` button no longer show a blank exit button.
* Improved hook loading so failures caused by third-party plugins, missing classes, invalid versions or broken APIs no longer abort the entire hook registration process.
* Improved PacketEvents integration with API availability and readiness checks. Packet-based features are now safely disabled when PacketEvents is unavailable instead of causing zMenu to fail.
* Improved plugin shutdown handling so partially initialized managers are still safely disabled and cleaned up after an initialization failure.
* Added serialization coverage tests for registered actions, requirements and item components to ensure they can be serialized and loaded without losing their configuration.
* Updated the minimum supported (documentation) Minecraft version to 1.20.6.

## Improvements

- **Inventory hot reload**: new `hot-reload` section in `config.yml`, disabled by default. When enabled,
  zMenu watches the `inventories/` folder and its subfolders and applies changes without any command: a
  modified file reloads its inventory, a new file loads it and a deleted file (or folder) unloads it.
    - Changes are debounced with `hot-reload.delay-milliseconds` (500 by default), so an editor saving a
      file in several steps only triggers one reload.
    - A file that cannot be loaded (YAML syntax error, unknown button type, invalid size...) is not applied:
      the previous version stays loaded and the error is logged until the file is fixed.
    - Players viewing a reloaded inventory see the new version open over it, on the same page and with the
      same previous inventories (a back button opens the new version too). An unloaded inventory is closed.
    - Toggling the option takes effect on `/zm reload` or `/zm reload config`, or within two seconds when
      changed from the in-game configuration dialog. Files listed in `specify-path-menus` are not watched.
    - If the `inventories/` folder is deleted and recreated (backup restore, git checkout...), it is watched
      again automatically. On Windows the whole tree is watched with a single handle, so subfolders can still
      be renamed or deleted while the server runs.
    - The folder is also scanned every two seconds, so changes are detected even where the file system sends
      no event (Docker or WSL mounts, network shares, files uploaded over SFTP).
    - A file is reloaded when its content or modification date changes; saving it again without any change
      still reloads it, but the same version is never reloaded twice.
    - Every detection, reload, unload and error is logged in the console with a `[HotReload]` prefix
      (folder events and skipped files are also logged when `enable-debug` is on).
- **Fixed**: unloading an inventory no longer removes its name from `/zm open` and `/zm reload inventory`
  tab completion when another inventory with the same file name is still loaded from another folder.
- **Fixed**: an inventory waiting for a load requirement no longer queues a second load each time it is
  loaded again.

- **zMenu now loads on Spigot, and explains why it cannot run there**: zMenu is a Paper plugin and only
  declared itself through `paper-plugin.yml`, a file Spigot does not read. Spigot therefore refused the jar
  outright with "does not contain plugin.yml", which reads like a corrupted download rather than a platform
  requirement. The jar now also ships a `plugin.yml`, so Spigot loads the plugin, enables it, and prints a
  warning in the console explaining that Paper - or a fork such as Purpur or Folia - is required, with the
  download link. The same warning is sent on join to players holding the new `zmenu.paper.warning`
  permission, which defaults to operators.
    - Nothing changes on Paper. When a jar contains both descriptors Paper reads `paper-plugin.yml` and never
      looks at `plugin.yml`, so the real plugin keeps loading exactly as before, bootstrapper and plugin
      loader included.
    - No zMenu feature works in this mode: no menu, no command, no API. It exists so the reason is visible
      instead of the plugin appearing broken.

## Fixes

- **Menus closed by cancelled hits**: since the ghost GUI protection (ZM-01), a menu was closed whenever its
  viewer was hit or hit someone, even when the hit was cancelled by another plugin. In a WorldGuard region
  with PvP disabled, any player could close another player's menu just by punching them. The damage, move
  and teleport handlers now run at `MONITOR` priority and ignore cancelled events: only a hit that actually
  happens closes the menu, and a teleport or move cancelled by another plugin no longer does either.

# 1.1.1.9

## New Features

- **New `broadcast_title` action**: sends a title and a subtitle to every online player at once. Until now only
  the per-player `title` action existed. The type is written `broadcast_title` or `broadcast title`, matching
  the naming of the existing `broadcast_sound`, and it accepts the same five keys as `title`: `title`,
  `subtitle`, `start` (fade in), `duration` (time on screen) and `end` (fade out). They are passed unchanged to
  the same `MessageSender.sendTitle` the `title` action uses, so timings that already work for `title` on your
  server work here too. Inventory placeholders and PlaceholderAPI are resolved once, for the player who
  clicked, so `%player_name%` refers to the clicker and not to each recipient, which is what an announcement
  wants.
    - The three timing keys default to `0` when omitted. `title` and `subtitle` have no default: leaving one
      out sends the literal text `null`, exactly like the existing `title` action, so always write both.

- **New `broadcast_message` action**: sends a list of chat lines to every online player. The type is written
  `broadcast_message` or `broadcast message`. Keys: `messages` (the lines to send) and `minimessage` /
  `mini-message` (default `true`; set it to `false` to send each line as it is, through Bukkit's plain
  `Player#sendMessage`, instead of parsing it as MiniMessage). In every line `%sender%` is replaced by the name
  of the player who clicked and `%receiver%` by the name of each player receiving it.
    - It is not interchangeable with the existing `broadcast` action: `broadcast` resolves placeholders again
      for each recipient and supports a `requirements` list to filter who receives the message, while
      `broadcast_message` resolves them once for the clicking player and sends that same result to everyone,
      with only `%receiver%` varying. Use `broadcast` when the text must differ per recipient or be filtered,
      `broadcast_message` for a plain announcement about the player who clicked.
    - `messages` must be written as a YAML list. Unlike the `message` action, the singular `message` key and a
      single inline string are not accepted, and `%player%` substitution and `\n` line splitting are not
      applied. The existing `broadcast` action behaves the same way on all three points.

## Improvements

- Updated [CurrenciesAPI](https://github.com/GroupeZ-dev/CurrenciesAPI) to version 1.0.15 (required by the
  currency withdrawal fix documented under Security). The library is shaded and relocated into
  `fr.maxlego08.menu.hooks.currencies`, so there is nothing to install or update on the server.
- **Menu name completion now suggests the short name**: `/zmenu open`, `/zmenu giveopenitem`,
  `/zmenu reload inventory`, `/zmenu dialog open` and `/zmenu bedrock open` only ever completed the fully
  qualified `plugin:name` form, making you type more than necessary for a name only one plugin provides. A
  new shared `NameSuggestions` helper now suggests the bare file name when a single plugin provides it, and
  keeps the qualified form for a name several plugins provide, or as soon as the typed text contains a `:`.
  The five commands share one implementation instead of five slightly different copies of the same filter.
- **Clear errors for invalid item option values**: an unrecognised `amount-type` or `lore-type` used to be
  swallowed with no message at all, so the item silently kept its default (`SET` and `REPLACE`) with nothing
  in the console to explain why. zMenu now logs an error naming the bad value, the exact key, the file it
  came from and the list of accepted values, and does the same for an unknown `item-rarity`. An unparsable
  `color` is reported the same way, and a `LEATHER_` material with no matching armour type now logs a
  warning saying its `color` is ignored instead of being skipped silently.
- **A Discord action without a usable webhook now says where it is**: a `discord` or `discord_component`
  action whose `webhook` is present but empty is skipped with an error naming both the configuration path
  and the full path of the file it was declared in, instead of the previous
  `Impossible to load discord action, webhook does not exists: null` line, which said nothing about where
  the faulty action was. An action with no `webhook` key at all is no longer dropped at load time -
  `TypedMapAccessor.getString` hands the loader the literal string `null`, which gets past that emptiness
  check - so it is the background check that now reports it, as a warning naming the file. The `discord`
  action also stops printing the stack trace of the malformed URL alongside that message.
- **`/zmenu dumplog` now replies from a server thread**: the upload of `logs/latest.log` to `mclo.gs` still
  runs asynchronously, but the `DUMPLOG_SUCCESS` and `DUMPLOG_ERROR` replies are now dispatched through
  `runNextTick` instead of being sent from the upload thread (safer on Folia). The command is otherwise
  unchanged: it still returns immediately and the log is still uploaded off the main thread.

## Security

- **Ghost GUI / session desynchronization (ZM-01)**: a modified client could hide the inventory screen
  locally without sending a close packet, leaving the container valid on the server, and then keep clicking
  it from anywhere on the map, in combat or across dimensions. zMenu now invalidates such sessions:
    - `VInventory` stores the location of the player when the session is opened (captured on
      `InventoryOpenEvent`, so every open path is covered). Because an inventory is cloned per opening,
      the location lives and dies with the session, no external tracking is needed.
    - New `PlayerMoveEvent` and `PlayerTeleportEvent` handlers close the menu when the player gets further
      than `max-move-distance` from that location, or changes world.
    - New `EntityDamageEvent` handler closes the menu when the player takes **or deals** damage.
    - `VInventoryManager.handleClick` re-checks the distance before dispatching a click, and cancels the
      event if it fails, so a click that arrives between two move events is still rejected.
    - New configuration options: `close-on-move` (default `true`), `max-move-distance` (default `2.0`)
      and `close-on-damage` (default `true`).
    - `ListenerAdapter` gained `onInventoryOpen`, `onMove`, `onTeleport` and `onDamage` hooks.

- **Anti-dupe bypass on items without ItemMeta (ZM-02)**: `PDCDupeManager` skipped both tagging and
  detection whenever `ItemStack.hasItemMeta()` returned `false`. That is the case for any item built from
  a material alone, with no custom name, lore or enchantment, so raw showcase items such as
  `NETHERITE_INGOT`, `NETHER_STAR`, `TOTEM_OF_UNDYING` or `ENCHANTED_GOLDEN_APPLE` were never marked and
  survived extraction as fully functional vanilla items.
    - `protectItem` no longer checks `hasItemMeta()`. It builds the meta through `getItemMeta()`, falling
      back to `Bukkit.getItemFactory().getItemMeta(Material)`, and writes the persistent data tag on every
      non-air item.
    - `isDupeItem` no longer checks `hasItemMeta()` either, so protected raw materials are now correctly
      detected and removed by `DupeListener`.
    - Air stacks are short-circuited in `isDupeItem` to avoid building meta for empty slots, which are the
      most frequent case on the inventory click path.
    - `NMSDupeManager` (used on servers below 1.14) was already writing raw NBT and is unaffected.

- **Click rate limiter bypass (ZM-03)**: several holes let automated clients push far more clicks through
  a menu than the configured throttle allows.
    - `VInventoryManager.handleClick` now calls `event.setCancelled(true)` when a click is rejected by the
      cooldown. It previously only sent a message and returned, so on an inventory with
      `disable-click: false` the throttled click still performed its vanilla item move.
    - `PacketEventClickLimiterListener` no longer clears the player's click record when it receives a
      `CLOSE_WINDOW` packet. That packet is attacker controlled and was never validated against the open
      window, so interleaving close and click packets reset the limiter on every single click. The record
      is now cleared in `onInventoryClose`, which only runs on a genuine server side close. This also
      removes a possible `NullPointerException` on that path.
    - `enable-cooldown-click` and `cooldown-click-milliseconds` are now read with an explicit default.
      The single argument getters return `false` and `0` for a missing key, which silently disabled the
      click throttle entirely on any config file that predated those options.
    - Default `cooldown-click-milliseconds` raised from `100` to `250`, and default
      `packet-event-click-limiter-milliseconds` from `50` to `150`. Existing configuration files keep
      their current values, only newly generated ones use the new defaults.
    - `enable-packet-event-click-limiter` is deliberately still `false` by default because it requires the
      PacketEvents plugin and would do nothing without it. Its documentation in `config.yml` now states
      that enabling it is strongly recommended on public servers, since it is the only limit applied
      before a click reaches the server tick.
    - **Known limitation, not fixed by this change**: raising the cooldown reduces the click rate but does
      not make a purchase atomic. When an economy plugin commits its withdrawal asynchronously, a client
      clicking slower than the cooldown can still have several requirement checks evaluate against a
      balance that has not been debited yet. Closing that hole requires fund reservation in the economy
      plugin or a dedicated transactional requirement type, and is tracked in the ToDo list.

- **Button click-requirement bypass (ZM-04)**: a button whose `click-requirement` failed still handed
  out everything it was configured to give.
    - `Button.handleClickCommon` now runs the button `actions` only when every click-requirement
      passed. They previously ran unconditionally, right after the requirement loop.
    - `Button.onClick` now runs the button `commands`, `console-commands` and
      `console-permission-commands` only when every click-requirement passed. Both the mouse click
      and the Bedrock click paths are covered.
    - Multiple click-requirements are now combined with a logical AND. Each requirement used to
      overwrite the result of the previous one, so with several configured, only the last one to
      run decided the outcome and a passing requirement could mask an earlier failure. The
      combination is deliberately non short circuiting: every requirement still runs, so its own
      `deny` and `success` actions fire exactly as before.
    - `PerformButton.execute` now runs `console-left-commands` and `console-right-commands` as the
      console instead of as the player. They were passing the player as the command sender, so a
      console command bound to a left or right click ran with the player's own permissions and
      either failed silently or executed as the player. The root `console-commands` were already
      correct.
    - `ConsoleCommandAction` now inspects the result of each `Bukkit.dispatchCommand` instead of
      discarding it, and supports a new `stop-on-failure` option. With it enabled, the first
      command that reports a failure stops the ones after it, so a chain such as "take the money"
      followed by "grant the rank" can no longer grant the rank when the charge failed. It is
      opt-in and defaults to `false` on purpose: Bukkit returns `false` both for a command that
      does not exist and for a command whose executor returned `false`, which many plugins do just
      to print their usage, so enabling it blindly could stop a chain that was working.
    - Note: `close-inventory`, `data` updates, `messages` and `sound` still run regardless of the
      requirement outcome, as they always have. Buttons already have `deny` actions for the failure
      path, and changing this would alter the behaviour of existing menus that rely on the message
      or sound firing on a refused click.

- **Click type requirement bypass, drop key and forged middle click (ZM-07)**: any player could run
  a button's actions and commands while skipping every one of its click-requirements, with a
  completely vanilla client, simply by pressing the drop key while hovering the button.
    - The cause: `all-clicks-type` is documented as the list of click types a menu reacts to, but it
      was only ever used as the default list for a requirement that does not name its own click
      types. It was never enforced when dispatching a click. Since that default list contains only
      `MIDDLE`, `RIGHT`, `LEFT`, `SHIFT_RIGHT` and `SHIFT_LEFT`, a `DROP` click matched no
      requirement at all, every requirement was skipped as "not for this click type", and the
      button then granted everything it was configured to give. `CONTROL_DROP` (ctrl + Q) and
      `NUMBER_KEY` (the hotbar keys) had exactly the same effect.
    - `InventoryDefault` now only dispatches a click when its type is listed in `all-clicks-type`,
      or when one of that button's own click-requirements names it explicitly. The second case keeps
      a requirement written with `click_type: [DROP]` working, since the admin asked for that click
      type and the button has a requirement covering it.
    - New `enforce-click-types` option, default `true`, to turn that check off if it breaks a menu
      that cannot be changed. Leaving it off restores the bypass, and `config.yml` says so.
    - `ItemButton.setMiddleClick` no longer also binds `ClickType.DROP`. Binding both meant the drop
      key ran the middle click handler, which menu designers reasonably assume only Creative players
      can reach. A new `setDropClick` is available when a drop handler is actually wanted.
    - `ItemButton.onClick` now rejects a middle click from a player who is not in Creative. A vanilla
      client only sends the clone action in Creative, so a middle click from any other game mode is a
      forged packet. The whole click is dropped, not just the middle click handler.
    - Known behaviour change: pressing the drop key or a number key while hovering an item inside a
      draggable button slot no longer moves that item. Nothing is lost, a normal left click still
      picks it up and anything left in the slot is still returned when the inventory closes. The
      slot was deliberately not exempted from the check, because a draggable button that also has
      actions would otherwise keep the bypass.
    - Note on a related report finding: a requirement scoped to one click type still does not gate a
      different click type, and that is intentional. A menu offering "left click to buy, right click
      to preview for free" relies on it. The fix belongs in the click type allow list above, not in
      the requirement check.

- **Unbounded component cache, and wrong formatting from cache collisions (ZM-05)**:
    - `SimpleCache` was a raw `ConcurrentHashMap` with no size limit, no expiry and no eviction. It
      is keyed by text whose placeholders have already been resolved, so a single lore line
      containing something like a player name or a balance produced one entry per player and kept
      it forever. `ComponentMeta.clearCache` was only ever called from the Nexo hook, so on a server
      without Nexo the cache was never emptied at all, not even by `/zm reload`, and the heap grew
      for the whole uptime.
    - `SimpleCache` is now backed by a bounded Guava cache, the same approach already used by
      `YamlFileCache`, with a maximum size and an idle expiry. New `component-cache` section in
      `config.yml`: `max-size` (default `10000`) and `expire-minutes` (default `10`). Setting both
      to `0` restores the previous unbounded behaviour exactly. The expiry matters more than the
      size limit, because a component built from a player placeholder is usually used once.
    - The component cache is now also emptied on `/zm reload`. Besides giving the cache a reset
      point, this fixes names and lore continuing to render from the previous parse after a config
      file was edited. `MetaUpdater.clearCache` was added as a default no-op so implementations
      without a cache are unaffected.
    - **Fixed wrong item formatting caused by cache key collisions.** Item names and lore are cached
      with a leading formatting reset and an explicit italic state, while plain messages, inventory
      titles, action bars, titles and book pages are cached without it. Both were stored under the
      raw text, so an item named the same as a message shared a single entry and whichever was
      parsed first decided what the other one rendered as. The most visible symptom was an item name
      that appeared italic, which is the issue the code comments referencing GitHub issue #62
      claimed was already fixed. Cache keys are now namespaced per shape. Controlled by
      `component-cache.fix-key-collisions`, default `true`; set it to `false` to restore the old
      colliding behaviour.
    - `PlayerUtil.Profile` was a second unbounded, static cache that nothing ever cleared, keyed by
      skin URL, so a menu using a placeholder in a head URL grew one entry per player. It is now
      bounded by the same settings.
    - **Fixed menus showing the wrong head.** `PlayerUtil.Profile` mutated one shared static
      `PlayerProfile` and then cloned it. Loaders for different URLs can run concurrently, so two
      lookups could interleave and each walk away with the other one's skin. A fresh profile is now
      built per lookup.
    - Removed the redundant second placeholder parse of book pages in `ComponentMeta.openBook`.
      `OpenBookAction` already resolves the lines before calling it. Contrary to the original report
      this did **not** create extra cache entries, since the operation is idempotent and produced
      the same key. What it did cost was a wasted PlaceholderAPI pass per line per open, and it
      defeated the `` escape: the first pass turns an escaped marker into a literal `%`,
      which the second pass then resolved as a real placeholder.

- **Buffered player data lost on shutdown, and two data losing races in the write buffer (ZM-06)**:
    - **The reported disconnect duplication does not reproduce, and the report's explanation of it
      is wrong.** `ZDataManager` keeps player data in an in-memory map, `loadPlayers` fills it once
      at startup for every player rather than per join, and nothing removes a player from it when
      they disconnect (`clearPlayer` has a single caller, the `/zm players clearplayer` command).
      A player who claims a reward and then kills their connection still has that claim in memory,
      so it is still blocked when they come back. Disconnecting cannot roll your own data back.
    - **What was actually broken: there was no flush on shutdown.** `onDisable` closed inventories,
      restored player inventories, saved the config and cleared caches, but never asked the storage
      manager to write anything, so stopping or crashing the server within the `batch-task` window
      discarded up to that many seconds of every player's data. After a restart the old state was
      loaded back and a one-time reward could be claimed again. `StorageManager.flush` was added as
      a default no-op and is now called synchronously from `onDisable`, after the inventories are
      closed so that close-actions writing data are included, and synchronously because the
      scheduler is being torn down at that point and an async write would never run.
    - New `flush-storage-on-quit` option, default `true`, writes buffered data when a player
      disconnects instead of waiting for the next batch. This is not needed to prevent the rollback
      above, it narrows what an outright crash can lose. Several players leaving at once are
      coalesced into a single write. Set it to `false` if the extra write per quit is too much for
      your database, the shutdown flush still runs either way.
    - **Fixed the batch task destroying data on every cycle.** It drained both caches and then
      called `clearAll()` on the whole map. Both types were already drained, so the only thing that
      call could still remove was whatever the main thread had added in between, and those rows were
      discarded without ever being written. That was a silent data loss window every `batch-task`
      seconds on a running server, with no restart involved.
    - **Fixed two races in `TypeSafeCache`.** It was a concurrent map of plain `ArrayList`s, written
      from the main thread and drained by the async batch task, which left the lists themselves
      unguarded: draining one while the main thread appended could throw
      `ConcurrentModificationException`. More seriously, a writer that had already looked its list
      up could append to it after the drain had taken it out of the map, and that row was then never
      written at all. Every operation is now guarded by one lock, `drain` removes and returns
      atomically, `get` returns a snapshot, and `replaceMatching` supersedes a pending row in a
      single operation instead of a read-modify-write that a drain could split in half. Measured
      with a concurrency harness: the old code lost roughly 3% of rows under a writer racing a
      drainer, the new code loses none across 50000 writes.
    - The `batch-task` default stays at `10`. With a shutdown flush and an optional quit flush in
      place the interval only matters for an outright crash, and halving it would double the write
      frequency on every server for a case those flushes already cover.

- **Console and disk flooding from a failing button (ZM-08)**:
    - **The `IndexOutOfBoundsException` described in the original report is not reachable from
      zMenu, and its explanation of the cause is wrong.** `onInventoryClick` already returns
      immediately when `getClickedInventory()` is null, and a raw slot outside the view resolves to
      no inventory, so an out of range slot never reaches a button. The slot is then only ever used
      as a `HashMap` key, never as an array or list index, so no bounds error is possible from
      zMenu's slot handling at all. The stack trace quoted in the report comes from
      `AbstractContainerMenu.clicked` inside the server's own packet handler, which runs before the
      Bukkit event is even created, so zMenu is not on that call stack and cannot intervene.
    - No slot sanitisation was added to `NMSMenuPacketListener`. That class exists only in the
      1.21 NMS module, so putting security logic there would make the 1.20 modules behave
      differently, and it has no inventory awareness to sanitise with.
    - An explicit raw slot range check was added to `onInventoryClick` anyway, as defence in depth.
      It costs two comparisons, makes the invariant explicit, and means a future change to the null
      check above cannot quietly widen what reaches a button.
    - **What was actually fixed: the log flooding the report describes is real, through a different
      route.** `button.onClick` was dispatched with no exception handling, and neither
      `handleClick` nor `AdapterListener` caught anything, so any error thrown by a button's actions
      escaped into the Bukkit event dispatch and printed a full stack trace on every click. A player
      holding the mouse down on a button with a broken action, a failing placeholder or a throwing
      addon could fill the console and the log file as fast as they could click. Button dispatch is
      now wrapped: the click is cancelled, the first failure for that button is logged with its
      stack trace, and further failures on the same button are muted for
      `click-error-log-cooldown-seconds` (default `30`, set to `0` to log every occurrence).
    - Behaviour change worth knowing: an exception used to abort the whole listener adapter loop for
      that click, so later adapters were skipped. They now run, meaning one broken button no longer
      silently disables other parts of the plugin for that click.

- **Menus could hand out a reward when the payment failed (residual part of ZM-03)**: a shop button
  is configured as a `money` requirement that checks the balance, then a `withdraw` action that
  takes it, then an action that gives the reward. Two things were wrong with that chain.
    - `CurrencyWithdrawAction` called the plain `withdraw`, which does not check whether the player
      can afford the amount. Most economy plugins either drive the balance negative or silently
      clamp it to zero, and the return value told the caller nothing. It now calls
      `withdrawIfSufficient`, which checks the balance and applies the debit as one operation and
      reports the outcome. Requires CurrenciesAPI 1.0.15 or later.
    - **Nothing in zMenu could stop a list of actions part way through**, so the action giving the
      reward ran whether or not the money had actually been taken. Actions can now report that what
      follows them must not run:
        - New `ActionResult` enum, and `Action.preExecuteChain` / `Action.executeChain` alongside the
          existing methods. `execute` stays an abstract void and `preExecute` still works, so every
          existing action and every third party addon compiles and behaves exactly as before.
        - Every place that runs a list of actions now stops on `ActionResult.STOP`: button actions,
          requirement and permissible deny and success actions, inventory open and close actions,
          the Bedrock open and close actions, command actions, mechanic actions, and an action's own
          deny-chance actions.
        - An action with a `delay` always reports `CONTINUE`, because it has not run yet when the
          list continues. Do not put a delay on an action whose outcome is meant to gate the ones
          after it.
    - A failed payment now stops the rest of the action list and tells the player. Two new messages:
      `CURRENCY_NOT_ENOUGH` and `CURRENCY_ERROR`. An `UNSUPPORTED` result, meaning the economy
      cannot report whether the player could afford it, is treated as a failure and logged, because
      the alternative is giving the reward away for free.
    - A misconfigured, non numeric `amount` also stops the chain instead of being treated as zero.
    - `ZCurrencyPermissible` is deliberately unchanged. It is evaluated when a button is rendered,
      through `view_requirement`, so it must only ever read the balance and never debit it.
    - `CurrenciesAPI.init(this)` is called on enable so the library can schedule work back onto the
      main thread for currencies that are not thread safe, such as `ITEM`, `LEVEL` and `EXPERIENCE`.
    - **Still only as safe as the backend.** Vault, PlayerPoints, zEssentials, RedisEconomy,
      ExcellentEconomy and VotingPlugin can refuse a withdrawal themselves, so the check and the
      debit are genuinely indivisible, and RedisEconomy and ExcellentEconomy hold that guarantee
      across every server sharing the economy. For CoinsEngine, EcoBits, BeastTokens, RoyaleEconomy
      and the Elemental currencies the library has to emulate it, which protects one server against
      racing itself but cannot protect a network sharing one database. `TransactionResult.isAtomic`
      and `Currencies.supportsAtomicWithdraw` report which case a currency falls into.

## Fixes

- **A `SWITCH` button comparison could stop the whole menu from opening**: the `>=`, `<=`, `>` and `<`
  cases of a `SWITCH` button parsed both sides with `Integer.parseInt`, and the `NumberFormatException`
  it throws escaped `ZSwitchButton.getDisplayButton` into the button loop of `InventoryDefault`. Nothing
  catches it there (`VInventoryManager` only catches `InventoryOpenException`), so the remaining buttons
  were never placed, `player.openInventory` was never reached, and the console printed a stack trace while
  the player was left with no menu. Anything that is not a whole number triggered it: a `key` placeholder
  returning a decimal balance such as `1000.5` or an empty string, the raw `%placeholder%` coming back
  unresolved because the plugin providing it is not installed, or a case simply written `">= 10"` with a
  space after the operator.
    - Both sides are now compared as decimals, spaces are trimmed and a comma is accepted as the decimal
      separator, so `">= 10"`, `">=10.5"` and `">=10,5"` all work, and a placeholder returning `1000.5` is
      compared correctly instead of throwing. This matches how placeholder requirements already read their
      numbers. A value that uses `,` as a thousands separator is read as a decimal point, so `1,000` counts
      as `1`: compare against a raw, unformatted placeholder.
    - A side that is still not a number no longer throws, it simply never matches. The switch moves on to
      the next case and falls back to the button's own `item` when none of them match, so a missing
      placeholder plugin now costs you the default icon rather than the whole inventory.
    - Cases without a comparison operator are unchanged and are still an exact string comparison.
- Fixed a menu failing to open when an item used `material: armor:<slot>` with a slot name that does not
  exist, such as `armor:HELMET` or `armor:BOOTS`: `ArmorLoader` passed the value straight to
  `EquipmentSlot.valueOf`, and the resulting `IllegalArgumentException` was never caught, so the menu was
  abandoned mid-render with only a stack trace that named neither the file nor the item. The slot is now
  validated: an invalid value is logged as an error with the configuration path and the list of accepted
  slots, and the item falls back to `AIR` so the rest of the menu still opens. The value is also upper-cased
  and trimmed, so `armor:head` now behaves like `armor:HEAD`.
- **A mistyped `datas` type no longer silently removes a button**: the `type` of a button `datas` entry
  (`SET`, `ADD`, `SUBTRACT`, `REMOVE`) was resolved with a strict `valueOf`. A typo, or simply a lowercase
  `type: add`, threw while the button was being built, and the button was then dropped from the inventory
  with no message at all unless `enable-debug: true` was set. In a `patterns/` file, where button loading is
  not wrapped in a try/catch, the same error aborted the pattern folder, so every pattern after the faulty
  one stopped loading.
    - The value is now uppercased before being resolved, so `type: add` and `type: ADD` are equivalent.
    - An unknown value logs an error naming the exact configuration path and listing the accepted types, and
      falls back to `SET` so the button still loads.
- **A non-numeric player data value no longer cancels the whole click**: an `add` or `subtract` entry in a
  button `datas` section, or a `data` action, whose `value` did not resolve to a whole number - an unresolved
  `%placeholder%`, an empty string, or a decimal such as `1.0` - threw out of `ZActionPlayerData`. Any entry
  using `math: true` threw the same way when its expression could not be evaluated. `datas` entries run
  at the very top of a button click, before the messages, the sound, the click-requirements, the actions
  and the commands, so the rest of the click was lost along with the write. The same failure inside a
  `data` action aborted the actions queued after it.
    - The value now goes through a guarded conversion: an unusable value logs a single error line naming the
      value and the data key, that one entry is skipped, and the rest of the click runs normally.
    - Without `math`, `add` and `subtract` now also accept a decimal value, a comma as the decimal separator
      and surrounding spaces (`1.0`, `1,5`, ` 2 `), which placeholders commonly return. The amount is
      truncated to a whole number, since `Data.add` and `Data.remove` work on whole numbers.
    - With `math: true`, an expression that cannot be evaluated is logged and the raw value is stored as is,
      instead of the click being aborted.
- **`item-rarity` and four custom model data aliases were read from the wrong place in the file**:
  `MenuItemStackLoader` looked those keys up at the root of the YAML file instead of under the item's own
  path. `item-rarity` written on an item was therefore silently ignored (on 1.21+, the only versions where
  it is applied), and the `model_data`, `custom-model-id`, `custom-model-data` and `model-data` spellings of
  the custom model data option never reached the item either — only `modelID`, `model-id`, `modelId`,
  `customModelId` and `customModelData` worked. Conversely, a file that happened to declare one of those
  keys at its root applied it to every item it contained. All of them are now read from the item's path.
- **An out-of-range colour or an unknown `item-rarity` no longer breaks the item that uses it**:
  `Color.fromRGB` and `Color.fromARGB` reject any channel outside `0-255` and `MenuItemRarity.valueOf`
  rejects an unknown value, and neither rejection was caught. A potion item written with `color: 300,0,0`
  threw out of the item loader: inside an inventory the whole button was dropped, with nothing in the
  console unless `enable-debug: true`, and inside a `patterns/` or `items/` file the exception escaped the
  folder walk and aborted everything still to be loaded. Both are now caught and logged with the offending
  value, the key and the file, and the item keeps its default.
- **Colours written with spaces after the commas now work**: `color: 160, 101, 64` failed to parse and
  silently fell back to the default — the brown leather tint, or no tint at all on a potion. Each channel is
  now trimmed before being parsed, so the spacing no longer matters.
- Fixed the `itemModel` item comparison never matching: `ItemModelSimilar` compared the two item model keys
  with `==` instead of `equals`. `NamespacedKey` is a regular object and zMenu builds a fresh one every time
  it renders an item, so two items carrying the same `item-model` were never seen as similar, while any two
  items carrying **no** item model were seen as identical. Every `type: itemModel` check was affected, on the
  Minecraft 1.21.4+ servers where that strategy is registered: an inventory `open-with-item`, a
  `check-inventory` requirement and the `check-item` of an `item_drag` button. The keys are now compared
  with `Objects.equals`, and an item with no `ItemMeta`, such as an `AIR` stack coming from a misconfigured
  item, is handled instead of throwing a `NullPointerException`.
- **Two plugins shipping a menu with the same file name no longer hide each other**: `ZInventoryManager`
  kept a single inventory per short name, so the last file loaded silently replaced the other one, and
  which of the two `/zmenu open <name>`, an `inventory` action or an `inventory` button opened depended on
  the load order. Deleting or reloading either one then removed the shared entry, leaving the survivor
  unreachable by its short name until its own plugin registered it again.
    - Every inventory claiming a name is now kept. A name used on its own resolves deterministically:
      zMenu's own inventory wins, otherwise the one from the alphabetically first plugin name. The
      `plugin:name` form still selects exactly one.
    - A warning is now logged when a name is claimed by several plugins, listing every owner, naming the
      one the short form will open and pointing at the `plugin:name` form to reach the others.
    - `deleteInventory` and `deleteInventories` now only drop their own entries. Reloading a single menu
      with `/zmenu reload inventory <name>`, or a plugin unregistering its menus through the API, no longer
      takes another plugin's menu of the same name down with it.
- **Dialogs and Bedrock menus are now found whatever the case of their name**: `ZDialogManager` and
  `ZBedrockManager` compared names with `equals`, so a name that did not match the file name or the menu's
  configured `name` character for character was reported as missing.
    - `/zmenu dialog open <name>` and `/zmenu bedrock open <name>`, and the `dialog` and `bedrock` actions,
      now compare with `equalsIgnoreCase`, so `MyDialog` finds the dialog declared in `mydialog.yml`.
    - **The `plugin:name` form offered by tab completion could not be opened.** The suggested entries were
      lowercased (`zmenu:example`), while `getDialog(String, String)` and `getBedrockInventory(String,
      String)` looked the plugin up by its exact name (`zMenu`) as a map key, so the command answered "not
      found" for a name it had just suggested. Both now resolve the plugin part through
      `getPluginIgnoreCase`, as inventories already did. A `dialog` or `bedrock` action written with
      `plugin: zmenu` was failing the same way.
    - `getDialog(Plugin, name)` and `getBedrockInventory(Plugin, name)` now also accept the menu's
      configured `name` and not only its file name, so both lookup forms behave the same way.
- **Discord webhook checks no longer freeze the server or silently disable the action**: the `discord` and
  `discord_component` actions verified their `webhook` with a blocking HTTP request while the action was
  loaded, so every menu, command or item using an unreachable or slow webhook stalled the loading thread -
  the main thread on startup and on `/zm reload` - for up to 10 seconds per distinct URL (5 second connect
  and 5 second read timeouts). On top of that, a webhook that did not answer with `200` made the loader drop
  the action entirely, and the failure was cached for the whole lifetime of the server, so a webhook that was
  unreachable once - Discord down, or the network not ready yet while the server was booting - stayed dead
  until a full restart, `/zm reload` did not retry it.
    - The action is now built whatever the check says, and the webhook is verified in the background by the
      new `DiscordWebhookChecker`. A webhook that does not answer only logs a warning naming the file it was
      declared in, instead of removing the action from the menu.
    - Only successful checks are remembered, so a webhook that failed once is checked again on the next
      reload, and the same URL is never checked twice at the same time.
    - The HTTP connection is now closed after the check, and the shared result cache is thread-safe.
- Fixed a `ClassCastException` when a zMenu message was sent to a sender that is neither a player nor the
  console: `MessageUtils.message` cast every non-console sender to `Player`, so command blocks and the RCON
  console crashed instead of receiving the message. With the default `enable-open-message: true`,
  `/zmenu open <inventory> <player>` run from a command block failed on the confirmation message and never
  opened the menu. Non-player senders now receive the same prefixed chat output the console already got.
- Fixed a single literal `%` marking a value as a placeholder expression. `Resolvable.isExpression` returned
  `true` as soon as the text contained one `%`, so a component value such as `50% off` was classified as
  dynamic and pushed through the local placeholders and PlaceholderAPI again on every render for every
  player. A matching pair is now required, so the value is kept as a constant and resolved once when the
  item is loaded. It covers every value read through `ResolvableString` or `ResolvableComponent`: `lore`,
  `custom-name`, the two book content components, the `custom-name` of `potion-contents` and a `string`
  persistent-data entry. Real placeholders are unaffected, and the `item-name` component keeps the old
  behaviour because it does not go through `isExpression`.
- Fixed `only-refresh-button` pagination clearing slots in the wrong container. `PaginationButton` called
  `addItem(slot, air, isPlayerInventory())`, which binds to the overload whose last argument is the
  anti-dupe flag, not the container, so the slots were always cleared in the menu and never in the player
  inventory. A paginate button placed in the player's inventory (reachable only through the API, via
  `Button.setPlayerInventory(true)`) therefore kept the previous page's items in every slot the new page
  did not fill, and blanked the same-numbered menu slots instead, dropping their click handler until the
  next full refresh. Ordinary in-menu pagination was unaffected: there the misplaced argument only skipped
  anti-dupe tagging on an `AIR` stack, which is ignored anyway.
- Fixed slot ranges written with spaces around the hyphen being silently ignored: a `slots` entry such as
  `0 - 8` failed to parse and added no slot at all, so the button fell back to the single `slot` value of
  its definition (default `0`) instead of covering the range. `ButtonLoader.loadSlot` now trims both bounds
  of a range, and single slot values, before parsing them.
    - A range written backwards now behaves like the same range written the right way round: `8-0` covers
      slots `0` to `8`, where it used to drop both of its bounds and cover only `1` to `7`. A range written
      normally is unaffected, and still covers both of its bounds.

## Internal Changes

- **File handles in the JSON storage layer**: `DiscUtils` and `PlayerDataLoader` now open their streams
  with try-with-resources, so a failed read or write no longer leaves the file open. This affects
  `live-sync.json`, saved through `Persist`, and `players.json`, read by `/zmenu players convert`.
- `DiscUtils.readBytes` now stops at the end of the stream instead of moving its read offset backwards,
  which could throw an `IndexOutOfBoundsException` when a file shrank between its size being measured and
  being read.
- The anti-dupe inventory click handler now verifies that the clicker is a player before casting instead of
  casting blind, so a non-player clicker is ignored rather than throwing a `ClassCastException` out of
  `DupeListener.onInventoryClick`.

# 1.1.1.8

## New Features

- **Fallback inventories for dialogs on older clients**: dialogs can now define a `fallback-inventory`
  (`name`, optional `plugin`, and optional `page`). When a player's client is below Minecraft 1.21.6 and
  cannot render dialogs, zMenu opens the configured chest inventory instead, or sends a dedicated message
  when no fallback is available. Client versions are detected through ViaVersion, ProtocolSupport, or
  Paper's handshake protocol.
- **Client version API**: added `ClientVersionManager`, `ClientVersionProvider`, and protocol-to-Minecraft
  version mapping to the public API, allowing integrations to query a player's real client version and
  register additional providers.
- **Placeholder-aware `take_item` amounts**: the `amount` field of the `take_item` / `take-item` action now
  accepts placeholders and is resolved for the player when the action runs. It still defaults to `1`.
- **UUID targets in placeholder requirements**: `target-player` can now resolve to either a player name or a
  UUID when evaluating a placeholder requirement for another player.

## Improvements

- **Updated zItems support**: migrated the material loader to the latest zItems registry API. zItems is now
  loaded after zMenu to avoid Paper dependency cycles, while older incompatible zItems APIs fail gracefully
  instead of breaking inventory loading.
- **Dialog management hardening**: dialog registries and active-dialog tracking are now thread-safe, the API
  returns the actual loaded dialog names, and dialog names are removed correctly during reloads.
- **Error reporting**: exceptions are now routed through the zMenu logger with the plugin prefix and complete
  cause chain instead of being printed directly to standard error.

## Fixes

- Fixed active dialog data not being cleared when a player disconnects, which could leak entries and restore
  a stale dialog after reconnecting.
- Fixed plugin shutdown throwing an additional `NullPointerException` when startup failed before the website
  manager was initialized.
- Fixed Minecraft version parsing accepting later numeric fragments after a non-numeric version segment.

## Internal Changes

- Added anonymous usage metrics through FastStats, with proper startup and shutdown lifecycle handling.

# 1.1.1.7

## New Features

- **Live sync for button patterns**: the website can now push button patterns as well as inventories. A new
  `pattern.sync` event installs a pattern sent from the Pattern Studio, and an inventory that depends on
  patterns now downloads and installs **all of its patterns first** (sequentially, so the inventory never
  reloads on a half-updated set) before being reloaded. Patterns are written into `patterns/` (or into
  another plugin's `patterns/` folder when the website sends a `plugin_name`), with the same guarantees as
  inventories: SHA-256 verification, size limit, path sanitisation, `BUTTON` type validation, atomic write
  with a `.bak` backup and rollback on a load failure.
- **New requirement `item-rule`**: check the item a player is holding or wearing against a zMenu rule.
  Configure it with `rule` (any rule supported by the rule engine), `item-source` (`HAND`, `OFF_HAND`,
  `HELMET`, `CHESTPLATE`, `LEGGINGS`, `BOOTS` or `INVENTORY`), `amount` (minimum quantity, counted across
  the whole inventory when `item-source: INVENTORY`) and the usual `deny` / `success` actions.
- **Give an item on the first join of a world**: custom items can use `give-first-world-join` in their
  `mechanics.itemjoin` section (a single world name or a list). The item is given the first time the player enters
  that world - on join or on a world change - and the visited worlds are stored in database (new
  `first_world_join` table, created automatically), so the item is never given twice.
- **Localized dialog messages**: `dialog-plain-message-body` now accepts a `localized-messages` section
  with one message list per locale, used when the client's language matches.

## Improvements

- Updated [CurrenciesAPI](https://github.com/GroupeZ-dev/CurrenciesAPI) to version 1.0.14 (fixed the `ExcellentEconomy` enum name, old usage deprecated)
- **All economy and item plugins are now declared in `paper-plugin.yml`** as optional dependencies (Vault,
  PlayerPoints, BeastTokens, CoinsEngine, EcoBits, ElementalTokens, ElementalGems, ExcellentEconomy,
  RedisEconomy, RoyaleEconomy, VotingPlugin, zEssentials, plus CraftEngine, Denizen, Shopkeepers, zItems,
  eco, Nexo, NextGens, Nova), so their classes are always visible to zMenu when they are installed - and
  none of them is required to start.
- **Commands accept a target player again in a uniform way**: player arguments no longer use a raw string
  argument (a name with a space could break the parsing) and every command resolves its target through the
  same helper - selector, online player or offline player - falling back to the command sender.
  `/zmenu players convert` can now be run from the console / on another player.
- `/zmenu save <name> [type]`: the `type` argument is now a real enum argument (`YML` / `BASE64`) with
  proper completion, and it is **optional** - it defaults to `BASE64`.
- **CraftEngine items are now built with the player context**, so per-player CraftEngine items resolve
  correctly inside menus.
- **PacketEvents listeners are thread-safe**: animation and click-limiter data now use `ConcurrentHashMap`,
  and inventory tasks are scheduled on the player's region instead of resolving a container location
  (safer on Folia).
- **More logs to debug items**: eco item lookup failures are logged in debug mode, and an unknown mechanic
  now reports the file it comes from and the list of available mechanics.

## Fixes

- Fixed the on-click mechanic never running: `OnClickMechanicFactory` was not registered in the item manager.
- Fixed `clearInventory: true` leaving the player inventory untouched: the saved items are now actually
  removed after being cloned, and only the 36 storage slots are processed (armor and off-hand are left alone).
- Fixed color values not being clamped in `ColorUtils` (and a potential `NullPointerException`).
- Fixed the offline player cache never being uninstalled on disable.
- Cooldowns now clean up their expired entries and drop empty maps instead of growing forever.

# 1.1.1.6

## New Features

- Added **live sync** with the website (Minecraft Inventory Builder): link your server with `/zmenu login`
  (no argument starts a secure device-authorization flow - approve the shown code on the website), open the
  live link with `/zmenu connect`, and close it with `/zmenu disconnect`. Once connected, clicking
  "Sync to Server" on the web builder reloads the inventory on your server live, with no restart.
    - **Auto-connect at startup**: a server that is already linked reopens its live channel by itself
      10 seconds after the plugin enables - `/zmenu website connect` is no longer needed after a restart.
      Set `enable-website-auto-connect: false` in `config.yml` to keep opening it by hand.
    - **Open the menu in game after a sync**: when the option is enabled on the website, the server opens
      the freshly reloaded inventory for the configured player (nothing happens if they are offline - the
      console says so). The player name is read from the authenticated download response
      (`X-Zmenu-Open-For`), never from the relay notification, which only carries an `open` flag.
- Added permissions `zmenu.connect` and `zmenu.disconnect`.
- **Custom item `on-click` mechanic**: custom items (defined in `items/*.yml`) can now run zMenu actions when their holder left/right-clicks. Configure it under `mechanics.on-click` with `cooldown` (seconds), `cancel-event`, `click-target` (`air` / `block` / `both`), `click-types` (`LEFT`, `RIGHT`, `SHIFT_LEFT`, `SHIFT_RIGHT`), `click-requirements` and `actions`.
- **Dynamic dialog buttons**: two new dialog button types repeat a body or input element over a numeric range — `dialog-dynamic-body-button` (inside `body:`) and `dialog-dynamic-input-button` (inside `inputs:`), each with placeholder-aware `start` / `end` bounds. The `%index%` placeholder resolves to the current iteration, and each generated input value is available as `%<button-name>_<index>%` (e.g. `%my_input_1%`). See `dialogs/dynamic-dialog-example.yml`.
- **Dynamic Bedrock buttons**: `bedrock-dynamic-input-button` (CUSTOM forms) and `bedrock-dynamic-button` (SIMPLE forms) repeat an input/button over `start` / `end`, exposing `%index%` and per-index response placeholders (e.g. `%dynamic_input_1%`, `%dynamic_toggle_1%`). See `bedrock/dynamic-bedrock-example.yml` and `bedrock/dynamic-simple-bedrock-example.yml`.
- **Pluggable dialog action types**: dialog action buttons (yes/no, notice, multi-action, server-links) now accept a `type:` field — `custom-click` (default, runs zMenu `actions:`) or `static` for native client actions via `static-type:` (`OPEN_URL`, `OPEN_FILE`, `RUN_COMMAND`, `SUGGEST_COMMAND`, `COPY_TO_CLIPBOARD`).
- **Dialog action limits**: dialog action buttons support `usage-limit` (maximum activations) and `duration-limit` — either plain seconds or a `{ value, type }` section with a `TimeUnit` (`SECONDS`, `MINUTES`, ...) — plus `enable-placeholders`.
- **Placeholders inside item components**: item component fields now accept `%placeholder%` values, resolved per viewer at build time (local placeholders + PlaceholderAPI) through a new `Resolvable` framework. `dyed-color` and other color / enum / number / string fields can now be dynamic.
- **New item components**: `tropical-fish/pattern`, `wolf/sound-variant`, `can-break`, `can-place-on`, and a now-functional `dye` component (Paper 1.26.1+).

## Improvements

- **Unique permissions for every command**: refactored all commands to use distinct permission nodes — no two commands share the same permission anymore.
  - Added `zmenu.open.main.menu` for `/zmenu openMainMenu` (was sharing `zmenu.open`).
  - Added `zmenu.dialog` for `/zmenu dialogs`, and `zmenu.open.dialog.config` for `/zmenu dialogs config`.
  - Split `zmenu.players` into 9 granular permissions: `zmenu.players.add`, `zmenu.players.clear.all`, `zmenu.players.clear.player`, `zmenu.players.convert`, `zmenu.players.get`, `zmenu.players.keys`, `zmenu.players.remove`, `zmenu.players.remove.all`, `zmenu.players.subtract`.

- `/zmenu login <token>` still works as before (legacy token paste); running `/zmenu login` with no argument
  now links the server for live sync.
- Live sync now sends a stable, persistent `server_id` (stored in `live-sync.json`, kept across re-links) at
  pairing time, so the website recognises the same server across re-pairings and never creates duplicate
  linked-server entries.
- Synced inventories are now written into a **subfolder** of `inventories/` mirroring the inventory's folder
  on the website (e.g. `inventories/Shop/Weapons/menu.yml`). The subfolder path is taken from the sync
  notification and sanitised (segments only, no `..`/absolute/backslash) before any file is written.
- New command **`/zmenu unlink`** (perm `zmenu.unlink`): force-detach this server from the website - it
  revokes the link on the site, and clears the local `live-sync.json` credential **even if** the site call
  fails (so a down/unreachable website never leaves a stuck link).
- `/zmenu connect` now first **verifies the link is still valid** with the website and **refreshes** the
  stored relay url / connection id (so a changed `ZMENU_WS_URL` is picked up automatically); a revoked link
  is detected and cleared up front.
- **All integrations are now optional**: every integration plugin (Oraxen, ItemsAdder, PlaceholderAPI, LuckPerms, Geyser/Floodgate, MythicMobs, MMOItems, ...) is declared as a soft dependency in `paper-plugin.yml` — none are required for zMenu to start.
- **Expanded color parsing**: color fields (`dyed-color`, `map-color`, firework `colors`/`fade_colors`, `custom-model-data` colors, `potion-contents` custom color, collar colors, ...) now also accept `"r,g,b"` and `"r,g,b,a"` strings (with or without spaces, values clamped 0–255) in addition to hex strings and RGB(A) lists.
- **Backward-compatible dialog action buttons**: the new nested form (`<key>.label`, `<key>.tooltip`, `<key>.width`, `<key>.actions`, `<key>.type`) falls back to the old flat keys (`yes-text`, `notice.text`, `multi-actions.<key>.text`, ...), so existing dialog files keep working.
- **Bedrock text input** now accepts both `bedrock_text` and `bedrock_text_input`.
- **Page placeholders** (`%page%`, `%maxPage%`, `%max-page%`) now resolve everywhere inside an inventory (buttons, names, lore), not only in the title.
- **DeluxeMenu import** (`zmenuconvert`) now honours DeluxeMenu's `inventory_type` (CHEST, HOPPER, DISPENSER, ...), rejects unsupported types with a clear message, and only enforces the multiple-of-9 size rule on CHEST inventories.
- **Maven Central mirror fallback**: zMenu downloads its runtime libraries via Paper's library loader on startup; a mirror fallback (`PAPER_DEFAULT_CENTRAL_REPOSITORY` env var → `org.bukkit.plugin.java.LibraryLoader.centralURL` system property → Google mirror) keeps this working on older Paper builds and restricted networks.
- Players can now safely type `%` inside dialog/chat answers (it is no longer misinterpreted as a placeholder).

## Changes

- **zMenu is now Paper-only.** The Spigot `plugin.yml` has been removed in favour of `paper-plugin.yml` (Paper `bootstrapper` + `loader`); zMenu **no longer runs on Spigot** — Paper, a Paper fork (Purpur/Pufferfish) or Folia is required. Work has also started on Paper 26+ support.
- **Item component keys normalized to kebab-case** (no alias kept — existing configs must be updated): `custom_name` → `custom-name`, `death_protection` → `death-protection`, `intangible_projectile` → `intangible-projectile`, `map_decorations` → `map-decorations`, `note_block_sound` → `note-block-sound`, `pot_decorations` → `pot-decorations`, `provides_banner_patterns` → `provides-banner-patterns`, `provides_trim_material` → `provides-trim-material`, `tropical_fish/base_color` → `tropical-fish/base-color`, `tropical_fish/pattern_color` → `tropical-fish/pattern-color`.
- **API**: `InventoryManager` methods now return/accept `ContainerInventory` instead of Bukkit `Inventory`; plugins compiling against `zmenu-api` must update.

## Security

- The live link is end-to-end safe: the WebSocket carries only `{inventory_id, file_name, hash}` - the YAML
  is pulled over the authenticated HTTPS API and its SHA-256 hash is verified before being applied. The file
  is written atomically with a `.bak` backup and rolled back on a parse/reload failure; all network I/O runs
  off the main thread and the reload happens on the main thread. The scoped server token is stored in
  `live-sync.json` and never printed.

## Fixes

- Fixed `/zmenu disconnect` using the wrong permission node (`zmenu.description` → `zmenu.disconnect`).
- Live sync now **stays connected** after `/zmenu connect`: it auto-reconnects (with backoff) after a relay
  idle-eviction, relay restart or network blip, until you run `/zmenu disconnect` or the token is revoked.
  Previously the link could drop silently and "Sync to Server" on the website would report
  "server not connected" even though the operator believed the server was still connected.
- Fixed synced inventories failing to write on Windows (`the file is used by another process`): the
  downloaded temp file's stream was still open when the atomic move ran. The stream is now closed before
  the file is applied.
- Fixed a same-named inventory in two different folders reloading the **wrong** file (zMenu indexes
  inventories by bare name): the synced inventory is now resolved by its actual file path. Concurrent
  syncs of same-named inventories also no longer share a temp file.
- Fixed dialog config permission : https://github.com/Maxlego08/zMenu/issues/252
- Fixed `width` being ignored inside `dialog_plain_message`.
- Fixed translated inventory/item names (`translatedName` / `translated-name`) never being applied.
- Fixed player-selector arguments (`@p`, `@a`, ...) in `/zmenu open`, `giveitem`, `giveopenitem`, `openmainmenu` and the Bedrock/dialog open commands.
- Fixed commands sometimes not registering, and allowed `:` inside inventory names/arguments.
- Fixed a `ConcurrentModificationException` while flushing player data ([#246](https://github.com/Maxlego08/zMenu/issues/246)).
- Fixed the anvil inventory registration to only load on Minecraft 1.21+.
- Fixed placeholder-driven commands being split in the wrong order in player-command actions.
- Fixed button post-processing only applying to the last button of an `else` chain instead of every button.
- Fixed the legacy (pre-1.13) material-by-ID mapping never being built.
- Fixed the MythicMobs hook activating even when MythicMobs was installed but disabled.
- Fixed font image handling for optional plugins ([#250](https://github.com/Maxlego08/zMenu/issues/250)).
- Fixed a crash on older Paper builds where JDK 25 bytecode could not be read (ASM), and a build `StackOverflowError` during POM resolution.
- Fixed version parsing for Paper 26+ build strings (e.g. `26.2.build.12-alpha`).

**Internal Changes**:

- Reworked the Dialog and Bedrock systems to support custom, editable and dynamic buttons; dialog and Bedrock button/input loaders are now discovered by reflection.
- New reflection-based auto-loading annotations: `@AutoButtonLoader`, `@AutoCommandArgumentValidator`, `@AutoFontImage`, `@AutoItemStackSimilar`, and `@RequireSupport` (gates loading on `DIALOG` / `BEDROCK_INVENTORY` support being active).
- Dialog API split into specialized interfaces (`ConfirmationDialogInventory`, `NoticeDialogInventory`, `MultiActionDialogInventory`, `ServerLinksDialogInventory`); ~40 type-specific methods on `DialogInventory` were deprecated. A new `ConfigFieldProcessor` extension point lets integrators customize the `/zmenu dialogs config` editor.
- Bedrock inputs now build Geyser Cumulus components directly; new `bedrock/inputs` and `bedrock/components` API packages; dialog body/input types moved into `body/` and `inputs/` subpackages (import paths changed for API consumers).
- New `Resolvable` framework backing placeholder-aware component fields; `PotionContentsComponent` rewritten on Paper `DataComponentTypes`; `ResolvableRegistry` now uses Bukkit `RegistryKey`; entity variant loaders reorganized into per-entity packages; the Spigot/Paper `custom-model-data` loaders were merged into a single dynamic loader.
- New `ResolvablePersistentDataEntry` / `ResolvableContainerSlot` API building blocks (typed, placeholder-resolvable persistent-data entries using a `value@type` syntax).
- Commands migrated to the `paper-dispatch` library.
- `openInventory` now runs on the entity scheduler (Folia-safe); hardened packet-handler injection.
- Migrated compile/test to Paper 26 with a MockBukkit-based mock-server test harness; Gradle wrapper updated to 9.6.1.

# 1.1.1.5

## New Features

- **Player Inventory Placeholders**: Added `%zmenu_player_empty_slots%` to get the number of free slots in the player's inventory, and `%zmenu_player_item_count_<MATERIAL>%` to count the total amount of a specific item. These placeholders work even when the bottom inventory is hidden with `clear-inventory: true`, allowing shop menus to check if the player has enough space before purchasing.
- **Custom Commands**: Add a new field `actions-requirements` for custom commands, allowing you to specify requirements that must be met for the command's actions to execute. This provides more control over argument conditions and enhances command functionality.
- **Anvil Inventory Support**: Added a new `ANVIL` inventory type, with `rename-requirements` to validate the text entered by the player before running the rename actions. Inventory types are now resolved through a dedicated `InventoryType` registry (currently `ANVIL` and `CHEST`), making it easier to add new container types in the future.
- **Item Rules System**: Added a flexible item-matching system configurable through a `rule` section. Built-in rule types: `material`, `material-contains`, `material-prefix`, `material-suffix`, `name`, `lore`, `tag`, `custom-model-data`, and the `and` / `or` composites to combine several rules. Plugin-specific item rules (match by item id, supporting wildcards and `ignore-case`) are available for CraftEngine, Denizen, Eco, ExecutableBlocks, ExecutableItems, HeadDatabase, ItemsAdder, MMOItems, Nexo, NextGens, Nova, Oraxen and SlimeFun. The `item_drag` button now accepts a `rule` section to validate which items a player is allowed to drop.
- **New Action `set_item`** (`set_item` / `set-item`): place an item in one or several inventory slots (menu or player inventory via `in-player-inventory: true`), with `dupe-protection` enabled by default.
- **New Action `take_item`** (`take_item` / `take-item`): remove a configurable `amount` of matching items from the player's inventory, with `verification: SIMILAR` (default) or `MODELID` to control how items are matched.
- **New Action `refresh_slot`** (`refresh_slot` / `refresh-slot`): refresh only the given `slots` (menu or player inventory) without rebuilding the whole inventory.
- **Check Inventory Requirement** (`check-inventory` permissible): verify that a given `slot` contains a specific item (or that the player owns it), with `success` and `deny` actions and a configurable comparison `type`.
- **Denizen Support**: Added a new hook for Denizen, allowing Denizen items to be matched through the item rules system (`denizen` rule type).

## Bug Fixes

- **Clear Inventory Session Items**: Fixed a bug where items given to the player during a menu session (e.g., via shop purchase actions) were lost when closing a menu with `clear-inventory: true`. Session items are now collected before restoring the original inventory and properly restored afterward.
- **ItemGiveAction Inventory Update**: Added `player.updateInventory()` after giving items via the `give_item` action, ensuring the client inventory display updates immediately.

- **Inventory Desync on Item Give**: Fixed `ItemGiveAction` not calling `player.updateInventory()` after adding items, causing a visual desynchronization where the player's hotbar/inventory wouldn't visually update until the next interaction.
- **Multi Dialogs `number-of-columns`**: Fixed multi-action dialogs not supporting the `number-of-columns` option.
- **Nexo Glyphs in Items**: Fixed Nexo glyphs not working inside items. Add `skip-first-cache: true` to the item configuration to use them.
- **Animation Listener**: Fixed an issue with `PacketAnimationListener` ([#245](https://github.com/Maxlego08/zMenu/issues/245)).

**Internal Changes**

- New Minecraft version detection system `MinecraftVersion` over old `NMSVersion` enum, allowing more flexible version checks and better support for future Minecraft versions without needing to update the plugin.
- New utils annotations
    - `@SinceVersion` | These annotations can be used to mark classes that should only be loaded for specific Minecraft versions, check in the `VersionFilter` class for more details.
    - `@UntilVersion` | These annotations can be used to mark classes that should only be loaded for specific Minecraft versions, check in the `VersionFilter` class for more details.
    - `@PaperOnly` | These annotations can be used to mark classes that should only be loaded if the server is a Paper version, check in the `VersionFilter` class for more details.
    - `@SpigotOnly` | These annotations can be used to mark classes that should only be loaded if the server is a spigot version, check in the `VersionFilter` class for more details.
    - `@AutoComponentLoader` (renamed from `@ComponentLoader`) | Allow to load dynamically all items component loader without having to register them one by one in the `ZComponentManager` class for "fr.maxlego08.zmenu" package, filtering by version and server type with the new annotations by the helper of `VersionFilter` class.
    - `@AutoListener`  | Allow to load dynamically all listeners who take a `MenuPlugin` in their constructor or no-arg constructor without having to register them one by one in the `ZListenerManager` class for "fr.maxlego08.zmenu" package, filtering by version and server type with the new annotations by the helper of `VersionFilter` class.
    - `@AutoActionLoader` | Allow to load dynamically all action loaders without having to register them one by one, filtering by version and server type via the `VersionFilter` class.
    - `@AutoMaterialLoader` | Allow to load dynamically all material loaders without having to register them one by one, filtering by version and server type via the `VersionFilter` class.
    - `@AutoPermissibleLoader` | Allow to load dynamically all permissible (requirement) loaders without having to register them one by one, filtering by version and server type via the `VersionFilter` class.
    - `@AutoRuleLoader` | Allow to load dynamically all item rule loaders without having to register them one by one in the `ZRuleLoaderRegistry`, filtering by version and server type via the `VersionFilter` class.
    - `@RequiresPlugin` | Mark a class so it is only loaded when a given plugin is present. Now supports a `version` and a `type` (`Comparison`) to only load the class when the plugin version comparison is true, plus a `checkMode` (`EXISTS` / `EXISTS_AND_ENABLED`) to choose between "plugin installed" and "plugin installed and enabled".
- All action, component, listener, material, permissible and rule loaders are now discovered and registered automatically at startup through `ClassRegistry` and the annotations above, instead of being registered one by one.
- `ClassRegistry` now logs constructor instantiation failures, making it easier to diagnose why a loader did not register.
- New dedicated NMS modules (`NMS/Base`, `NMS/v1_20_R3`, `NMS/v1_20_R4`, `NMS/v1_21_R1`) with a versioned `NMSHandler` abstraction.
- New item packet management classes: `NMSMenuPacketListener`, `PacketQueue` and `ForceChannelPromise`.
- New item components: `AttackRange` and `MaxStackSize` (with Spigot and Paper implementations); entity variant loaders refactored onto shared base classes (`CollarColor`, `DyeColor`, `Enum`, `Registry` variant loaders).
- Standardized string casing using `Locale.ROOT` across all classes for consistent, locale-independent behavior.
- Migrated the build to a Gradle version catalog (`gradle/libs.versions.toml`).

# 1.1.1.4

## New Features

- **Bedrock Inventory Support**: Added full Bedrock inventory support via Geyser/Floodgate integration. Includes Bedrock-specific actions, buttons, input builders (with placeholders support and legacy color code conversion), drag button, inventory replacement, dialog support, and Bedrock player validation.
- **Inventory Replacement**: Implemented inventory replacement functionality, allowing inventories to be dynamically replaced across various classes.
- **ItemStack Build Context**: Added `ItemStack` support to build context and updated durability handling in menu item stack.
- **PaperProfileComponent**: Added new `PaperProfileComponent` for Paper-specific profile handling.

## Bug Fixes

- **Clear Inventory + BACK Button**: Fixed items being restored to the player when clicking a BACK button between two inventories with `clear-inventory: true` and `clear-inventory-type: PACKET_EVENT`.
- **Item Pickup with Clear Inventory**: Fixed items being picked up by the player when `clear-inventory` is enabled.
- **Lore Metadata Duplication**: Fixed "lore" metadata duplication when loading items.
- **Color Handling**: Fixed and simplified color handling for leather armor and banner patterns in `MenuItemStackLoader`.
- **NPE Fix**: Fixed null pointer exception.
- **Import Fix**: Fixed import for `ZBuildContext` in `ItemEditAction`.
- **API Errors**: Fixed errors and updated API version.

## Improvements

- **Requirement Configuration Validation**: Added validation for `click-requirement`, `view-requirement`, and `open-requirement` configurations. Detects common misconfiguration where users place requirement keys directly under the requirement section instead of using named groups (for click-requirement) or a `requirements` list (for view/open-requirement). Displays a clear warning message with an example of the correct structure and a link to the documentation.
- **Inventory Lookup Optimization**: Optimized inventory lookup with a map cache for better performance.
- **CraftEngine Compatibility**: Updated compatibility with the latest version of CraftEngine.
- **Color Parsing**: Added color parsing support.

## Changes

- **Time Placeholders**: Changed `time_unix_timestamp`, `time_next_day_unix_timestamp`, and `time_today_start_unix_timestamp` placeholders to return values in seconds instead of milliseconds.

## Internal Changes

- Standardized method parameter annotations to use `@NonNull` across action and button classes.
- Standardized `this` keyword usage in method return statements for clarity.
- Streamlined item stack creation by consolidating special item stack application.
- Enhanced click handling in `Button` class and simplified click requirement configuration.
- Updated Nexo dependency version.
- Updated Gradle repositories URL for Floodgate.
- Removed unused library files (`FirstCore.jar`, `zEssentials.jar`, `zMenu-1.1.0.0.jar`).
- Removed debug messages.

# 1.1.1.3

## New Features

- **Pagination Management System**: Introduced `PaginationManager` with `PaginationButton`, `PaginationNextButton`, and `PaginationPreviousButton` classes, allowing a single button to handle pagination. Includes max page tracking and optimized page size handling.
- **Pagination Placeholders**: Added pagination-related placeholders to `MenuPlaceholders` for enhanced inventory navigation.
- **Reset Pagination Action**: New `ResetPaginationAction` and loader to reset pagination state for button paginations.
- **Skip Close Actions on Inventory Switch**: Added `skip-close-actions-on-switch` configuration option to prevent close actions from firing when switching between inventories, fixing issues with back/inventory actions triggering on close.
- **PacketManager Interface**: Introduced `PacketManager` API interface and refactored title name handling in packet events for cleaner architecture.
- **ClickAction Enum**: Added `ClickAction` enum to streamline action handling in `InventoryLoader`.

## Bug Fixes

- Fixed `CustomModelDataComponent` data handling (removed Optional) and added Paper-specific implementation (`PaperCustomModelDataComponent`) for proper Paper compatibility.
- Fixed head cache issue in `ZMenuItemStack`.
- Fixed unnecessary `toLowerCase` conversion on dialog names in `CommandDialogOpen`.
- Fixed item button click handling by removing redundant null check for clickable buttons.

## Internal Changes

- Added javadocs.
- API fixes.
- Removed unused class.

# 1.1.1.2

## Bug Fixes

- Fixed `openWithOldInventories` method crash on 1.20 by using `CompatibilityUtil.getTopInventory()` for safe inventory access.
- Fixed trim pattern and material validation: now uses Bukkit `Registry` instead of the hardcoded `TrimHelper`, with proper error messages listing all available patterns/materials when a key is not found.
- Fixed null `ItemFlag` entries causing errors when applying flags to item meta.
- Fixed `EnchantmentGlintOverrideComponent` not handling `false` values correctly - previously only `true` was applied, now both `true` and `false` are respected.
- Fixed click requirements defaulting to an empty click list when none are specified - now defaults to all click types.
- Fixed `AttributeWrapper` to support an optional `NamespacedKey` instead of always generating a random UUID, preventing attribute duplication on item rebuild.
- Fixed database connection logger initialization order in `ZStorageManager`.
- Fixed item loading from map (`loadItemStack`) to use `MenuItemStackLoader` instead of the removed `MenuItemStackFormMap` class.

## Improvements

- **Command Permissions**: Added dedicated permissions for `CommandMenuEditor` (`ZMENU_EDITOR`), `CommandMenuVersion` (`ZMENU_VERSION`), and `CommandMenuGiveOpenItem` (`ZMENU_GIVE_OPEN_ITEM`).
- **API**: Added `getClickRequirementKeys()` method to `MenuPlugin` interface, allowing addons to retrieve the supported click requirement configuration keys.
- **Default Configs**: Updated default configuration files (`pro_inventory.yml`, `playtime_reward.yml`) to use kebab-case (`view-requirement`, `click-requirement`, `open-requirement`) matching current conventions.
- **Dependencies**: Added `adventure-text-minimessage` as a library dependency in `plugin.yml`.

## Internal Changes

- Removed unused `PlayerSkin` class.
- Removed unused `MenuItemStackFormMap` class and associated `fromMap` static method.
- Cleaned up imports and formatting across multiple files.

---

# 1.1.1.1

## New Features

- **MMOItems Support**: Added material loader for MMOItems plugin integration.
- **Enchantments Component**: Added enchantments component support for item configuration.

## Performance

- Performance improvement for items that will use a player's nickname to be displayed (player-head optimization).

## Bug Fixes

- Fixed enchant key parsing in configuration.
- Fixed enchantments component initialization.
- Fixed title parsing before sending to player in `PlayerTitleAnimation`.
- Fixed dynamic material check in menu item stack caching logic.
- Fixed `%player%` as a valid player argument in validators.
- Fixed error handling and formatting in various loaders and actions.
- Fixed basehead itemstack rendering.
- Fixed French translations in message strings.
- Fixed wrong format issues.
- Fixed null checks for player in packet listeners.
- Fixed `[]` display when placeholder returns an empty list.
- Fixed null message handling in `getLegacyMessage` method.

## Internal Changes

- Refactored placeholder package structure and usage.
- Renamed `SpigotDyeColorItemComponentLoader` to `SpigotDyedColorItemComponentLoader`.
- Changed item model type from `String` to `NamespacedKey` in MenuItemStack classes.
- Updated `@Contract` annotations in `BaseInventory.java` for clarity.
- Removed unnecessary whitespace in `ComponentMeta.java`.
- Removed debug messages.

---

# 1.1.1.0

## New Features

- **Performance Debug System**: Added per-operation performance monitoring for inventory opening. Measures execution time for each step (permission checks, button building, item rendering, etc.) and logs results to console. Configurable via `enable-performance-debug`, with threshold filtering and whitelist/blacklist support for operation names.

## Performance

- **ItemStack Build Optimization**: Optimized `ZMenuItemStack.build()` to reduce redundant work on each inventory open:
  - Eliminated duplicate PlaceholderAPI resolution for material strings (was called twice per build)
  - Pre-resolve `Material` at load time when no placeholders are present, skipping PAPI parsing at runtime
  - Replaced exception-based control flow for numeric material IDs with a simple numeric check
  - Pre-compute `NamespacedKey` for `tooltipStyle`, `itemModel`, and `equippedModel` in setters instead of splitting/creating on every build
  - Cache the glowing enchantment lookup instead of querying the enchantment registry on every build
  - Pre-split lore lines containing `\n` at load time instead of splitting on every build
  - Added early exit in `Placeholders.parse()` when the string contains no `%` character, avoiding unnecessary iteration over all placeholder entries

## Internal Changes

- **MiniMessage Color Parsing Refactor**: Consolidated color parsing methods into `MiniMessageColorUtils` class for better maintainability and code reuse.
- Added unit tests to verify preservation of MiniMessage color tags.

## Bug Fixes

- Fixed hex color parsing regex to correctly handle edge cases.
- Fixed typo in `PlayerCommandLoader` constructor parameter list.

---

# 1.1.0.9

## New Features

- **Dynamic Inventory Title Updates**: Added `PacketEventChangeTitleName` and `PacketTitleListener` for changing inventory titles dynamically without reopening the inventory. Requires [PacketEvents](https://github.com/retrooper/packetevents).
- **ClearInvType for Inventory Management**: Introduced `ClearInvType` enum and temporary inventory storage system for better inventory state management.
- **Per-Inventory Click Limiter**: The click limiter now only applies to zMenu inventories and can be configured per inventory with `click-limiter-enabled: true/false`. It no longer interferes with non-zMenu inventories.
- **Enhanced ItemButton Context**: `ItemButton` now includes inventory context for improved button logic and interactions.

## Bug Fixes

- Fixed parsing of map structures inside arrays in YAML configuration. [#219](https://github.com/Maxlego08/zMenu/pull/219)
- Fixed click limiter applying to all inventories instead of only zMenu inventories. [#219](https://github.com/Maxlego08/zMenu/pull/219)
- Fixed inventory restoration on plugin disable. [#215](https://github.com/Maxlego08/zMenu/pull/215)
- Fixed PacketEvents warning on plugin disable. [#215](https://github.com/Maxlego08/zMenu/pull/215)
- Resolved scheduler compatibility issue with Folia.
- Fixed task registration during plugin shutdown.
- Enhanced variant component initialization with proper error handling and version checks.

# 1.1.0.8

## New Features

- **New Item Component System (1.20.5+)** - Complete overhaul with 30+ components (Enchantments, Lore, Trim, Tool, PotionContents, WrittenBook, AttributeModifiers, etc.). Improved error handling and case sensitivity.
- **Animated Inventory Titles** - Requires [PacketEvents](https://github.com/retrooper/packetevents).
- **Local Placeholders** - `local-placeholders` section in inventory/pattern configs, cached with Guava for better performance.
- **Actions Pattern System** - Define default actions for all buttons in `actions_patterns/` directory.
- **New Actions**: `message-to` (send to specific player), `open-actions` and `close-actions` for inventories.
- **Console Commands** - Commands can now be executed from console (`console: true`).
- **LuckPerms** - Permission expiration support with time unit configuration.
- MiniMessage support in toasts.
- Multi-line inventory names (useful with zTextGenerator).
- Resin trim material support.

## Bug Fixes

- Fixed Avast false positive on VirusTotal.
- Fixed async access block and container component issues.
- Fixed PacketAnimationListener task execution when plugin is disabled.
- Fixed button reference in updatedButtons iteration.
- Various minor fixes.

## Internal Changes

- Removed `getCustomItemStack(Player player)` method. Use `getCustomItemStack(Player player, Placeholders placeholders)` instead.
- Renamed package `zcore` → `common`.
- Moved Component classes to API module.
- Added nullability annotations and new interfaces (`BuildContext`, `MenuItemStackContext`).
- Improved JavaDoc documentation.
---

# 1.1.0.7

- Fixed NMS compatibility for **1.21.10**.
- Fixed issues with **DeluxeMenus** inventory loading.
- Fixed **MiniMessage** regex handling.
- Added the ``ZMenuItemsLoad`` event, triggered when zMenu custom items are loaded or reloaded.
- Improved the logging system.
- Improved item mechanics.
- Added ``deny-chance-actions`` support for actions.
- Various minor fixes and general code improvements.
- Added new placeholders:  
  ``%zmenu_time_unix_timestamp%``,  
  ``%zmenu_time_next_day_unix_timestamp%``,  
  ``%zmenu_time_today_start_unix_timestamp%``
---
# 1.1.0.6

- Fixed the removal of default attributes.
- Improved attribute configuration, you now have more comprehensive options. More information available [here](https://docs.zmenu.dev/configurations/items#attributes).
- Added more configuration options for patterns.
- Added Brewery support to create your items.
- Added an option to run actions as an administrator.
- Added support for Oraxen fonts.
- Fixed the loading of certain plugins.
- Added a system to apply actions to items.
---
# 1.1.0.5

- Improved and optimized internal code. These consist of micro-optimizations that will only be noticeable on servers with several hundred players.
- Added an option to disable toasts.
- Fixed antivirus-related flag issues.
- Fixed default attributes applied to items.
- Added support for MythicMobs.
- Added a placeholder for global placeholders.
---
# 1.1.0.4

- Update to Sarah 1.20. Added MARIADB support
- Fixed NONE database settings
- Improve pattern file loading
---
# 1.1.0.3

- Added dialogs inventories ``/zm dialog`` [#186](https://github.com/Maxlego08/zMenu/pull/186) by [1robie](https://github.com/1robie) and [saildrag](https://github.com/saildrag)
- Added ``%player%`` placeholder for each action
- Added a view requirement system with the ability to define an else for another pattern
- Added option to disable inventory loading: ``enable: false``
- Added ``reason`` for withdraw and deposit action
- Fixed withdraw and deposit action with zEssentials
- Improve update checker [#183](https://github.com/Maxlego08/zMenu/pull/183)
- Fix ``openInventoryWithOldInventories`` method
- Fixed inventory button drop on death when clear inv is active
- Fixed item giving on disconnect when clear inv is active
- Fixed textures of offline players’ heads
- Optimized Enum NmsVersion → no more repeated calls to getVersion (unnecessary since the version doesn’t change at startup)
- Fixed commands not displaying the "No permission" message during setup
- New command: ``/zm contributors``
- New command: ``/zm addons``
- New command: ``/zm dumplog``
- Update to Sarah 1.19
---
# 1.1.0.2

- Added [toast](https://docs.zmenu.dev/configurations/actions#toast) action
- Added more API methods
- Added equipped model, for custom armor
- Fixed error if button is not found
- Fixed luckperm action
- Fixed discord parsing
- Fixed inventory reloading issues [#173](https://github.com/Maxlego08/zMenu/pull/173)
- Updated source code to java 21 [#166](https://github.com/Maxlego08/zMenu/pull/166)
- Updated to last CurrenciesAPI version
- Some fixs [#170](https://github.com/Maxlego08/zMenu/pull/170)
---
# 1.1.0.1

- Added player target with inventory name [#169](https://github.com/Maxlego08/zMenu/pull/169)
- Added player data convert with ``/zm player convert``, convert old JSON data to SQL
- Update to last [CurrenciesAPI](https://github.com/GroupeZ-dev/CurrenciesAPI) version
- Use EntityScheduler instead of RegionScheduler [#168](https://github.com/Maxlego08/zMenu/pull/168)
- Fix items attributes
---
# 1.1.0.0

- Codebase structure overhaul: the project now uses Gradle. This major change has enabled numerous modifications and improvements to the API. The API is now cleaner, more efficient, and easier to use. **You will need to update all your plugins that use zMenu at the same time** to avoid compatibility issues.
- Upgraded to Java 21, and the minimum supported Minecraft version is now 1.19. Since very few servers using zMenu were still on older versions, we decided to drop support for legacy Minecraft versions. This simplifies the codebase and opens the door to many new enhancements.
- Added a `config.yml` file. You can now delete the old `config.json` file. New configuration options are also available.
- Integrated database support. This allows logging of opened inventories by players and enables cleaner data storage compared to JSON files.
- Added `/zm players removeall <key>` command, which removes a specific key from all players.
- Added support for mathematical expressions in placeholder requirements and `player data` actions. To enable math operations, set `math: true`. See `cookie.yml` for examples on how to use math expressions.
- Added `%zmenu_math_<expression>%` placeholder to perform math operations via a placeholder.
- Added `%zmenu_formatted_math_<expression>%` placeholder to perform math operations and return a formatted value.
- Introduced a validation system for command arguments. This lets you define the expected argument type to ensure correct values are used in your commands.
- Added `tooltip-style: <style>` option.
- Introduced a cache system for online players to improve performance by avoiding repeated lookups for offline player data.
- Added `cancel-item-pickup: <true/false>`, which prevents players from picking up items while an inventory is open.
- Added `item-model: <model>` option to customize the item’s model.
- Added support for potion arrows using `arrow: true`.
- Added `player command as op` action, which executes a command as if the player were OP. ⚠️ Be cautious: this gives the player all permissions during command execution.
- Added support for **ExecutableItems** and **ExecutableBlocks**.
- Added the **SWITCH** button. This displays a button based on the result of a placeholder, simplifying your configuration. See `switch.yml` for an example.
- Added `refresh inventory` action to reload the inventory content.
- Dates now include **month and year** in their display.
- Fixed issues with the `book` action.
---

# 1.0.4.1

- Added action ``discord``, Send a classic webhook discord.
- Added action ``discord component``, Send a webhook discord with the new [component](https://discord.com/developers/docs/components/reference) system [#132](https://github.com/Maxlego08/zMenu/pull/132/).
- Added requirements for broadcast action.
- Added a new way to load messages action.
- Fixed enchant loader.
- Fixed magiccosmetics loader.
- Fixed MenuItemStack when loaded by an ItemStack.
- Fixed MenuItemStack attributes.
- Change broadcast action placeholder for `%receiver%` and `%sender%`
- Disabling the `/zm download` command by default, you must enable it in the configuration if you want to use it.
---
# 1.0.4.0

- Fixed placeholders in actions
- Fixed commands with arguments
- Fixed minimessage [#124](https://github.com/Maxlego08/zMenu/pull/124)
- Added RoyaleEconomy support
---
# 1.0.3.9

- Added dependency management for inventory loading. If an inventory needs to be loaded but one of its dependencies is not yet loaded, it will be put on hold until all dependencies are loaded. This allows you to use any element from any other plugin in any zMenu inventory.
- Added teleport action.
- Added default value for commands. This allows having optional arguments with a default value.
- Added API method : ``InventoryManager#loadYamlConfiguration(File file)``, load a YAML file using the file�s placeholders `global-placeholders.yml`. This allows you to reduce the size of your configurations by avoiding the repetition of certain values.
- Added API method : ``ZPermissibleLoader#loadPermissible(ButtonManager buttonManager, TypedMapAccessor accessor, String key, String path, File file)``, Allows you to load a list of permissible. 
- Added API method : ``ButtonManager#loadPermissible(YamlConfiguration configuration, String path, File file)``, allows you to load a list of permissible list from a configuration.
- Added API method : ``ButtonManager#loadActions(YamlConfiguration configuration, String path, File file)``, allows you to load a list of action list from a configuration.
- Added ``conditional-name``, allows you to change the name of the inventory based on conditions. (available with [zMenu+](https://www.spigotmc.org/resources/zmenu-premium-zmenu-addon.115533/)).
- Added MagicCosmestics material loader.
- Added the ability to include `\n` in actions. This allows you to send a list of commands in an inventory argument and more !
- Added ``lore-type``, allows you to define how the lore should interact with the itemstack. If you are using a material loader, you can specify that the lore is added at the end of the existing lore, added before the existing lore, or replaces the existing lore.
- Added `and` and `or` permissible. Allows you to create more complex requirements. (available with [zMenu+](https://www.spigotmc.org/resources/zmenu-premium-zmenu-addon.115533/)). 
- Fixed placeholders for messages and commands.
- Fixed ConcurrentModificationException that could occur when using PlayerData [#104](https://github.com/Maxlego08/zMenu/issues/104).
- Fixed material's loaders.
- Fixed commands and messages placeholders.
- Fixed buttons with multiple slots that could not be on another page. You can now define a list of slots and a page for your buttons.
- Fixed next and back button with old inventories
- Rework `messages.yml`, you need to redo your configuration.
- You can use trims in 1.20.
- Updated `miniumRequirement` to `minimum-requirement` for requirements.
- Updated `maxPage` to `max-page` for inventory name.
- Register command permissions in Spigot. This prevents the command from appearing in the player's tab completion if they do not have permission.
---
# 1.0.3.8

- Added [Global Placeholders](https://docs.zmenu.dev/configurations/global-placeholders), which allows you to define
  values that will be available across all inventory configuration files.
- Fixed custom heads with URLs
- Fixed inventories that do not have a default type
- Added sound category
- Removed deprecated method ``onInventoryOpen(Player player, InventoryEngine inventory)``
- Improved code, removed the ``slot`` variable to use only the list of ``slots`` for each button
- Fixed actions withdraw, deposit and requirement money, now allowing lowercase
- Added API code for use of slots in player inventory. Coming soon in[ zMenu+](https://www.spigotmc.org/resources/zmenu-premium-zmenu-addon.115533/) !
- Updated folia API
- All configuration keys are now in kebab case. Old configurations will still work but the documentation has been
  updated to reflect the new format.
- Improved pagination performance by avoiding unnecessary list management operations
---
# 1.0.3.7

- Added inventory type [#97](https://github.com/Maxlego08/zMenu/pull/97)
- Added placeholder priority [#96](https://github.com/Maxlego08/zMenu/pull/96)
- Added the possibility to include a prefix for lists when using a pattern. You need to add text in front of your
  placeholder
- Modified the ``money`` permissible to support more economies
  using [CurrenciesAPI](https://github.com/Traqueur-dev/CurrenciesAPI)
- Modified the ``deposit`` and ``withdraw`` action to support more economies
  using [CurrenciesAPI](https://github.com/Traqueur-dev/CurrenciesAPI)
- Added ``deny-message`` for commands. Allows to send a custom error message if the player does not have permission.
- Fixed the max page placeholder that says 0, it will now say 1 by default
---
# 1.0.3.6

- Added the ability to use font ItemsAdder with format `:font-name:`
- Improve TypedMapAccessor
- Added API method ``InventoryManager#openInventoryWithOldInventories``
- Added API method ``ZButton#paginate``
- Added action ``set permission``, allows setting a permission to a player with luckperms
- Added aliases ``command`` and `commands` for console command action.
- Fixed max-stack-size for itemstack with 1.21
---
# 1.0.3.5

- Added support for DeluxeMenus configurations. You no longer need to convert your DeluxeMenu configurations to zMenu,
  they are now automatically compatible!
- Added command ``/zm documentation [<word>]``
- Added key `title` for inventory name, you can use `name` or `title` now
- Fixed itemstack with 1.21, components was added when it should not be added by default.
- Fixed the item backup system for potions and firework (use in `/zm save` command and in `zEssentials`)
---
# 1.0.3.4

- Add support for ``\n`` in item lore
- Add ``refresh_requirement``, allows refreshing the lore, name of the item or the button in its entirety according to
  several conditions.
- Add permissions on default commands
- Add PlaceholderAction: ``DIFFERENT_STRING``, check that a string is different from the value
- Add sub commands for commands. You can now have sub commands to perform actions, for example, create a `/votes party`
  command, a `/votes info` command !
- Added aliases for enchantments, this allows using the word `protection` to obtain the `PROTECTION_ENVIRONMENTAL`
  enchantment
- Deprecated method ``onInventoryOpen(Player, InventoryDefault)`` use
  now `onInventoryOpen(Player, InventoryDefault, Placeholders)`
- Fixed items flags (HIDE_ATTRIBUTES) for 1.20.4 and above
- Added [zItems](https://www.spigotmc.org/resources/zitems-demo.118638/) support, Example:
  ``material: "zitem:<item name>"``, zItems is an item that allows you to create items taking advantage of all the
  features of 1.21

### Only for version 1.21 and above

- Added ``max-stack-size: <number>``, Overrides the default maximum stack size of this item.
- Added ``max-damage: <number>``, Controls the maximum amount of damage an item can take.
- Added ``damage: <number>``, The absolute amount of damage or use this item has taken.
- Added ``repair-cost: <number>``, Number of enchantment levels to add to the base level cost when repairing, combining,
  or renaming this item with an Anvil.
- Added ``unbreakable: <true/fasle>``, Tools, armor and weapons set with this won't lose durability when used.
- Added ``unbreakable-show-in-tooltip: <true/fasle>``, If false, an 'Unbreakable' line will not be included in the
  tooltip. Default is True.
- Added ``fire-resistant: <true/fasle>``, If true, this item will not burn in fire.
- Added ``hide-tooltip: <true/fasle>``, If present, it will completely hide whole item tooltip (that includes item
  name). The tooltip will be still visible and searchable in creative mode.
- Added ``hide-additional-tooltip: <true/fasle>``, If true, disables 'additional' tooltip part which comes from the item
  type.
- Added ``enchantment-glint: <true/fasle>``, If true, the item will glint, even without enchantments; if false, the item
  will not glint, even with enchantments. If null, the override will be cleared.
- Added ``enchantment-show-in-tooltip: <true/fasle>``, If false, no enchantments will be shown in the item tooltip.
  Default is true.
- Added ``attribute-show-in-tooltip: <true/fasle>``, If false. The attributes will not show on the item tooltip. Default
  is true.
- Added ``item-rarity: <COMMON/UNCOMMON,RARE,EPIC>``, Determines the default color of its name. This enum is ordered
  from least rare to most rare.
- Added ``trim: <trim configuration>``, Represents an armor trim that may be applied to an item.
---
# 1.0.3.3

- Fix nullable player in MenuItemStack
- Add ``performMainAction`` for commands, allows to activate or not the main actions of the command. This allows you to
  create commands with arguments without opening an inventory for
  example. [#89](https://github.com/Maxlego08/zMenu/issues/89)
- Add the possibility to have several languages for the lore and name of items and inventory name. Depending on the
  player�s game language
  you can set other messages and make your server international
- Remove ``eco`` from plugin.yml, this caused problems loading various plugins
- Tab completes for more of the sub commands [#75](https://github.com/Maxlego08/zMenu/issues/75)
---
# 1.0.3.2

- Create action ``actionbar``, allows to send a message in the action bar of the player
- Add placeholder ``%zmenu_player_is_expired_<key>%`` Check if a key has expired, if the key does not exist it will be
  considered expired
- Add ``updateMasterButton``, allows to update the button entirely during the update. You have `update` enabled
- Add requirement permissible ``money``, allows you to check if the player has enough money by using the Vault API
- Add action `withdraw` and `deposit`, allows to withdraw and add money to the player�s account using the Vault API
- Fix folia (omg folia wtf)
- Fix refresh action
- Fix placeholder API cache, its disable by default
- Add support for 1.20.6 (There has been a big change on how to encode and decode itemstacks in base64, the old values
  will no longer work)
---
# 1.0.3.1

- Fix folia commands and data manager [#63](https://github.com/Maxlego08/zMenu/issues/63)
- Fix actions for command with delay
- Fix MenuItemStack with AIR material
- Fix color with messages in button
- Fixed saving enchantments with /zm save
- Change Item Permission to check in all inventory instead of just the player's hand
- Create new Button for zMenu+ ``INPUT``, allows you to choose a number or a text in the chat and perform actions
- You can choose the pattern plugin for the button with ``pluginName``
- Fix MenuItemStackLoader for save model id
---
# 1.0.3.0

- Create new placeholder ``%zmenu_player_next_page%``, return player next page
- Create new placeholder ``%zmenu_player_previous_page%``, return player previous page
- Create new requirement: ``playername``, Check if a text is a player nickname
- Fixed the display of a button with a playerHead if the text is not a `playerHead`. This avoids server lag when opening
  inventory.
- Fixed Numbers saved in PlayerData are not Numbers after a restart. [#59](https://github.com/Maxlego08/zMenu/issues/59)
- Added Placeholder in head url [#58](https://github.com/Maxlego08/zMenu/issues/58)
- Added Action - Data placeholder [#56](https://github.com/Maxlego08/zMenu/issues/56)
- Expand player data commands with add & subtract [#46](https://github.com/Maxlego08/zMenu/issues/46)
- New features for Commands (Perform action and Auto-completion) [#26](https://github.com/Maxlego08/zMenu/issues/26)
- You can now open a book
- Create ``/zm download <link>`` command. You can download configuration files from links, discord links for example.
---
# 1.0.2.9

- Added support for [zHead](https://www.spigotmc.org/resources/zhead-database-plugin-for-heads.115717/). A free and open
  source head database plugin (with more than 72.000 heads)
- Create new placeholder ``%zmenu_player_page%``, return player page
- Create new placeholder ``%zmenu_player_max_page%``, return player max page
- Change NEXT and PREVIOUS button. If you click right you will go directly to the first or last page.
- Improve MiniMessage format with italic text
- Create new file: `default_values.yml`, it will contain all the default values for the placeholders of the player data.
- Create pattern for Button. You can create a pattern file for a button with placeholders. And in your inventory, just
  call the pattern with a placeholder list. The placeholders will be replaced by your values and the button will be
  loaded with the new values. Thus, you can have dozens of similar buttons while reducing your configurations by several
  hundred lines. More information [here](https://docs.zmenu.dev/configurations/patterns#button).
- Creation of 5 configurations for zMenu:

1. PLAYTIME LEVELS - zMenu Configurations: https://minecraft-inventory-builder.com/resources/9
2. VOTE MENU - zMenu Configurations: https://minecraft-inventory-builder.com/resources/8
3. DONUTSMP HOME - zMenu Configurations: https://minecraft-inventory-builder.com/resources/7
4. zAuctionHouse - Hypixel AuctionHouse: https://minecraft-inventory-builder.com/resources/6
5. zAuctionHouse - DonutSMP AuctionHouse: https://minecraft-inventory-builder.com/resources/5
---
# 1.0.2.8

- Add /zm inventories - Allows access to the inventories of the online inventory editor
- Add PlayerInteractEvent in DupeListener
- Fix classic meta with PAPI color
- Fix NPE with ButtonOption
---
# 1.0.2.7

- Start of development of the [zMenu+](https://m.zmenu.dev/4) paid addon. This addon will be available with the purchase
  of [Premium](https://minecraft-inventory-builder.com/account-upgrade) upgrade.
- Huge API Change. This change introduces [zMenu+](https://m.zmenu.dev/4)
- Create ButtonOption, allows any developer to add options that will be available for all types of buttons.
- Create PaginateButton interface. This interface allows you to create buttons that need pagination. This interface will
  manage the number of pages in the inventory.
- Add matrix support for button slots [#39](https://github.com/Maxlego08/zMenu/issues/39)
- Add /zm editor, at the moment this command redirects to the online editor
- Add target placeholder [#48](https://github.com/Maxlego08/zMenu/issues/48)
- Fix reload command with pattern. The pattern were reload after the inventories
- Fix error with InventoryPlayer
- Fix NmsVersion with 1.8 and 1.9
- Fix anti-dupe for old version
- Fix MenuItemStack loader with placeholder check
- Fix CONTAINS_STRING action for placeholder
- Fix NMS with 1.20.4
- Fix method ``getRealSlot`` with isPermanent
---
# 1.0.2.6

- Add BlockPlaceEvent for Anti Dupe
- Add placeholder %zmenu_test% for testing
- Add ``job`` requirement. Check if the player has a job with JobsReborn plugins
- Added a cache on placeholders. By default, the cache is 500ms. That corresponds to opening a menu. So if you have
  several times the same placeholder used, it will only be called once.
- Fix sound action, pitch and volume was reversed
- Fix commands async
---
# 1.0.2.5

- Add new lore as string support
- Fix itemstack amount of 0
- Support file with space
- Improved API, added many new methods to make API more permissive.
- Patterns can now be on multiple pages
- Add custom sound to SoundOption
- Added ability to add arguments and select page for INVENTORY
  button [#45](https://github.com/Maxlego08/zMenu/issues/45)
- Change update interval to milliseconds [#37](https://github.com/Maxlego08/zMenu/issues/37)
---
# 1.0.2.4

- Added replacement of , by . for placeholders requirements. If your placeholder returns a number with a comma instead
  of a period, the plugin can handle that.
- Added base64 MaterialLoader. Allows to load ItemStack with all the data it can contain.
- Added cooldown on button click. The default cooldown will be 350ms.
- Fix Folia with VersionChecker [#35](https://github.com/Maxlego08/zMenu/issues/35)
- Fix error with mini message format in 1.16
- Fix JUMP Button
- Change `/zm save <item name> <base64/yml>`, saves an element in YML or base64 format. The base64 format will save the
  itemStack with all its data.
- Change `page` from JUMP Button to `toPage`
---
# 1.0.2.3

- Fixed the pattern display, they will now appear first and let the more important buttons pass over
- Fixed MenuItemStack build method, add boolean for use cache or not
- Fixed PAPI use if player is null
- Create new button type: JUMP [#34](https://github.com/Maxlego08/zMenu/pull/34)
---
# 1.0.2.2

- Added open menu with item interaction [#29](https://github.com/Maxlego08/zMenu/pull/29) by EnzoShoes
- Added ``/zm giveopenitem <inventory> [<player>]``
---
# 1.0.2.1

- Added the ability to perform actions when clicking. For simple actions you no longer need to use a click_requirements.
- Added [ShopKeeper](https://www.spigotmc.org/threads/shopkeepers.447969/) support for
  action. [#27](https://github.com/Maxlego08/zMenu/issues/27)
- Added deny and success action for each requirement. In addition to its global actions, you can add them for each
  requirement. Perfect to set the error message for the player.
- When creating ItemStacks, the plugin will no longer use PlaceholderAPI if the item contains no placeholders.
- Added cache system for ItemStack. If ItemStack does not use placeholder API, then it will be created once and cached.
  All inventories will therefore use the same ItemStack. This allows to improve performance (from a few thousand nano
  seconds per item, so if you have a lot of items in your inventory the gain can be very important).
- Fixed command /zm open. The opening arguments were only taken into account if the command had more than 5 arguments
  instead of starting from 5.
- Fixed command /zm reload with commands.
---

# 1.0.2.0

- Added ANY and ALL support for click requirements [#24](https://github.com/Maxlego08/zMenu/issues/24)
- Added a check when displaying the item to prevent that if the slot is outside the slots this triggers an error but
  just a message in the console
- Fix error with 1.20.4
- Fix error with Meta
- Fix error with slot page and else button
- Fix checkPermission with view requirement who made it check placeholders and permissions impossible
---

# 1.0.1.9

- Added back type for action requirements
- Improved ItemStackLoader. This class is used for converting inventories from GuiPlus.
- Fixed loaded messages
---

# 1.0.1.8

- Add command ``/zmenu save <name>``. Allows to save the item in your hand in format for plugin configuration.
- Add material loader
  for [eco](https://plugins.auxilor.io/all-plugins/the-item-lookup-system) [#19](https://github.com/Maxlego08/zMenu/pull/19)
- Set ``enableAntiDupeDiscordNotification`` to false by default
- Fix ItemStackCompound
- Fix PDC dupe, replace BOOLEAN by INT
---

# 1.0.1.7

- Added number of inventory loaded with command /zm reload
- Added anti dupe system with NMS Tag
- Fix model id value in config, you can now you modelId, customModelId or customModelData
- Fix player head for
  1.20+ (https://blog.jeff-media.com/creating-custom-heads-in-spigot-1-18-1/) https://github.com/Maxlego08/zMenu/issues/16
- Fix docs for potion
- Added information about potion in 1.8 - 1.12. You have to do this:

```yml
material: POTION
durability: 16454
```
---

# 1.0.1.6

- Start of the translation of the plugin documentation in French. If you want to translate zMenu documentation into your
  language, please contact me.
- You can use multiple placeholders now, do like this:

```yml
placeholders:
  - placeholder: <your placeholder>
    value: <your value>
    action: <your action>
  - placeholder: <your placeholder>
    value: <your value>
    action: <your action>
``` 

Be careful, you must put an ``s`` to **placeholder**, otherwise it will not work.

- You can use now the text ``placeholder`` instanceof ``placeHolder``
- Start new way to configure the plugin, you have now ``requirement`` and ``actions``:
  A requirement consists of a permission list to check (placeholder, permission, regex and item), an action list on
  success and an action list on deny.
  You have 11 actions available:

1. broadcast
2. broadcast_sound
3. close
4. connect
5. console_command
6. data
7. inventory
8. message
9. chat
10. player_command
11. sound

Example for ``view_requirement``:

```yml
view_requirement:
  deny:
    - type: chat
      messages:
        - "msg Maxlego08 test"
  success:
    - type: sound
      sound: ENTITY_PLAYER_LEVELUP
  requirements:
    - type: permission
      permission: "admin.use"
    - type: permission
      permission: "use.pro.config"
    - type: placeholder
      placeholder: "%player_gamemode%"
      value: "CREATIVE"
      action: equals_string
    - type: placeholder
      placeholder: "%player_is_flying%"
      value: "yes"
      action: equals_string
```

Example for ``open_requirement``:

```yml
open_requirement:
  requirements:
    - type: regex
      input: "%player_item_in_hand%"
      regex: "(NETHERITE_|DIAMOND_|IRON_|GOLDEN_|STONE_|WOODEN_|LEATHER_|BOW|CROSSBOW|FISHING_ROD|SHEARS|SHIELD|TRIDENT|TURTLE_HELMET|ELYTRA|FLINT_AND_STEEL)"
  deny:
    - type: message
      messages:
        - "&cYou doesn't have an item in your hand."
```

Example for ``click_requirement``:

```yml
click_requirement:
  left_click:
    clicks:
      - LEFT
      - SHIFT_LEFT
    requirements:
      - type: placeholder
        placeholder: "%player_gamemode%"
        value: "CREATIVE"
        action: equals_string
    deny:
      - type: inventory
        inventory: "example"
        plugin: "zMenu"
    success:
      - type: message
        messages:
          - "well <red>done <green>you did it"
```

More information on the plugin documentation: https://docs.zmenu.dev/

- Add alias for placeholder action:

1. BOOLEAN: `b=`
2. EQUALS_STRING: `s=`
3. EQUALSIGNORECASE_STRING: `s==`
4. CONTAINS_STRING: `sc`
5. EQUAL_TO: `==`
6. SUPERIOR: `>`
7. SUPERIOR_OR_EQUAL: `>=`
8. LOWER: `<`
9. LOWER_OR_EQUAL: <`=`

- Enable version checker
- Improve javadocs
- Remove example.yml, example2.yml and example3.yml in inventories folder
- Remove example.yml in commands folder
- Rename pattern1.yml to pattern_example.yml
- Edit commands.yml file with new default config
- Add pro_inventory.yml in inventory folder
- Fix component for inventory name
- Add cache system for ComponentMeta (optimizes code and makes it more efficient)
---

# 1.0.1.5

- Fix button load if type doesn't exist
- Add ``onBackClick`` in Button, is called when a player will click a ``BACK`` button just before performing his action.
- Add method ``setMaxPage`` in InventoryDefault class
- Add event cancel before use the button. It is now possible to activate the click of items in the inventory from the
  api
---

# 1.0.1.4

- Inventory can load with error in button
- Fix commands register and unregister. The commands are now saved in the plugin that will load the command.
- Fix Firework meta for firework rocket
- Improve documentation: https://github.com/Maxlego08/zMenu/issues/15
---

# 1.0.1.3

- Added `DefaultButtonValue` in `Button`, Change the default values of the buttons if they are not present in the
  configuration. To avoid, for example, having to redefine the slot for elses buttons or not having to set isPermanent:
  true for NEXT or PREVIOUS type buttons
- Added `advanced_inventory.yml` in default config file
- Fix `/zm reload` with patterns
- Previous and Next button are now permanent button by default
- Else button doesnt need to set slot and page
- Fix error with 1.20.2 (PlayerSkin#getFromPlayer)
---

# 1.0.1.2

- Add `/zm list` command
- Add `/zm create <file name> <inventory size> <inventory name>` command
- Add action, closeInventory
- Add new default inventory, basic_inventory. An inventory with lots of explanation for beginners.
- Fix ``ComponentMeta`` with old color tag
- Disable double click action
---

# 1.0.1.1

- Add ``playerCommands`` as an aliases for ``commands``
- Add ``FastEvent`` interface, allows you to listen to plugin events without going through the Bukkit API, performance
  gain
- Add ``InventoryLoadEvent`` event, Event called when an inventory is loaded
- Add ``ButtonLoadEvent`` event, Event called when a button is loaded
- Add ``PlayerOpenInventoryEvent`` event, Event called when a player opens an inventory
- Removed the requirement to have another button for the NEXT and PREVIOUS button
- Removed registerButtonListener
- Fix /zm open argument, you can now set argument like
  that: `/zm open zmenu:example_punish Maxlego08 false target:Maxlego09 reason:"this is a really long reason"`
- Fix Leather color material case
- Fix GameProfile with null name
- Change ButtonLoadEvent to ButtonLoaderRegisterEvent
---

# 1.0.1.0

- Allow inventories without items
- Add %player% with papi utils
- Add getter for MetaUpdater in InventoryManager
- Add method getCurrentPlayerInventory in InventoryManager
- Add method buildDisplayName in Button
- Add method buildLore in Button
- Add updateOnClick buttonOption, update button if player click on another button
- Add button listener method in InventoryManager
- Add check for new messages value saving
- Fix placeholder verification
- Fix patterns interactions
- Fix itemstack amount with custom material
- Fix item lore with lore is empty
- Fix message translation for hex color
- Fix Component meta regex
---

# 1.0.0.9

- Add %player% variable for messages on button
- Add PlaceholderAPI support for custom model data (modelID)
- Add argument for command /zm open
---

# 1.0.0.8

- Change super.onClick on each buttons
- Add inventory name for commands arguments (https://github.com/Maxlego08/zMenu/issues/12)
