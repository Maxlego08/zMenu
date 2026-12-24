# Migrating to zMenu 1.2.0.0

zMenu 1.2.0.0 is a major version. It removes everything deprecated in 1.1.x and reorganises the API around
what zMenu is now: a Paper-only plugin. This page lists every change that breaks code written against
`fr.maxlego08.menu:zmenu-api` 1.1.x, with what to write instead.

Server owners: menus, commands, dialogs and other YAML files are not affected unless a section below says so.
See the [technical changelog](https://docs.groupez.dev/zmenu/changelog/v1-2-0-0) for the full list of changes.

## How to read this page

Each entry gives:

- **Change**: what was removed, renamed or moved.
- **Before / After**: the code you wrote, and what to write now.
- **Why**: one line.

## Requirements

| | 1.1.x | 1.2.0.0 |
|---|---|---|
| Server | Paper 1.20.6+ / Folia | Paper 1.21.4+ / Folia |
| Java | 21 (25 for Paper 26.1+) | 21 (25 for Paper 26.1+), unchanged |
| API artifact | `fr.maxlego08.menu:zmenu-api:1.1.x` | `fr.maxlego08.menu:zmenu-api:1.2.0.0` |

## API artifact

- **Change**: the `zmenu-api` jar no longer bundles libraries the API does not use: Sarah, paper-dispatch, exp4j and
  faststats (`fr.maxlego08.menu.hooks.sarah`, `.paperdispatch`, `.exp4j`), and the unrelocated `dev.faststats` and
  `org.slf4j` classes that leaked into it.
- **Before / After**: an addon that compiled against these classes through the API jar must depend on the library
  itself (and shade it). They were never API: zMenu's copies are internal.
- **Why**: the API jar should hold the API only; the leaked `org.slf4j` classes could clash with the server's.

## Removed deprecated API

Everything deprecated for removal in 1.1.x is gone, and so are the older deprecations (1.1.0.6, 1.1.1.5) and the
bare `@Deprecated` methods that had a replacement. Each table lists what was removed and what to use instead.

The deprecations added for the new text engine are listed in [Text and placeholders](#text-and-placeholders).

### `InventoryManager`

| Removed | Use instead |
|---|---|
| `getInventory(String)`, `getInventory(Plugin, String)`, `getInventory(String, String)` | `getInventory(Key)` with `ZMenuKeys.fileKey(namespace, file)` (`ZMenuKeys.NAMESPACE` for zMenu's own menus), or `findInventory(String)` for a name written by a user (`plugin:file` or `file`) |
| `getInventoryNames()` | `getInventoryKeys()` |
| `deleteInventory(String)` | `deleteInventory(Key)` |
| `openInventory(Player, String)`, `(Player, String, int)`, `(Player, Plugin, String)`, `(Player, String, String)`, `(Player, String, String, int)` | `openInventory(Player, Key)` / `openInventory(Player, Key, int)`; it still closes the player's inventory and sends the "inventory not found" message when the key is unknown |
| `openInventory(Player, Inventory, int, Inventory...)` | `openInventory(Player, Inventory, int, List<Inventory>)` |
| `registerMaterialLoader`, `getMaterialLoader(String)`, `getMaterialLoader()` | `Registries.MATERIAL_LOADER` (see [Registering](#registering-through-the-registries)) |
| `registerItemStackVerification`, `getItemStackVerifications()` | `Registries.ITEM_VERIFICATION` |
| `getItemStackVerification(String)` | `ItemStackService#getVerification(String)` |
| `registerOption`, `unregisterOptions`, `getOptions`, `getOption` | `Registries.BUTTON_OPTION` (`ButtonOptionType.of(plugin, MyOption.class)`) |
| `registerInventoryOption`, `unregisterInventoryOptions`, `getInventoryOptions`, `getInventoryOption` | `Registries.MENU_OPTION`, which holds `MenuOption` instances (see [Immutable menus](#immutable-menus-containermenu-menutype-menuoption)) |
| `loadItemStack(YamlConfiguration, String, File)`, `loadItemStack(File, String, Map)`, `loadItemStack(File, Map)` | `ItemStackService#load(…)` (`MenuPlugin#getItemStackService()`) |
| `toMenuItemStack`, `serializeItemStack`, `deserializeItemStack` | `ItemStackService#fromItemStack`, `#serialize`, `#deserialize` |
| `postProcessSkullItemStack(…)` | `ItemStackService#applyPlayerHead(ItemStack, Button, Player, Placeholders)` |
| `setPlayerPage`, `getPage`, `getMaxPage(OfflinePlayer)` | `getPaginationManager().setMenuPage(UUID, int, int)`, `getMenuPage(UUID)`, `getMenuMaxPage(UUID)` |
| `getMeta()`, `getScheduler()`, `getEnchantments()`, `getFontImage()` | the same getters on `MenuPlugin` (`getMetaUpdater()`, `getScheduler()`, …) |
| `createSoundOption(…)` | `MenuPlugin#getSoundService().create(name, category, pitch, volume)` |
| `getPluginIgnoreCase(String)` | Bukkit's `PluginManager#getPlugin(String)` |
| `load()`, `loadButtons()`, `loadClicks(List)`, `loadYamlConfiguration(File)`, `loadElement(…)`, `sendInventories(…)`, `createNewInventory(…)`, `saveItem(…)`, `sendMessage(…)` | none: zMenu's own startup and commands. To read the menus again, call `loadInventories()` |

### `MenuPlugin`

| Removed | Use instead |
|---|---|
| `isPaper()`, `isPaperOrFolia()`, `isSpigot()` | nothing: zMenu only runs on Paper (`isFolia()` stays) |
| `loadItemStack(YamlConfiguration, String, File)` | `getItemStackService().load(configuration, path, file)` |
| `getDataManager()` | `getVariableService()`, see [Player data](#player-data) |

`getGlobalPlaceholders()` returns an unmodifiable map, replaced as a whole on reload: copy it
(`new HashMap<>(plugin.getGlobalPlaceholders())`) before adding values.

### Registering through the registries

The register methods of the managers are removed. Register in the matching registry from your `onEnable`:

```java
// Before
plugin.getButtonManager().register(new MyButtonLoader(this));
plugin.getButtonManager().registerAction(new MyActionLoader());

// After
RegistryManager registries = plugin.getInventoryManager().getRegistries();
registries.writable(Registries.BUTTON).register(this, loader, loader.aliases());
registries.writable(Registries.ACTION).register(this, actionLoader, actionLoader.aliases());
```

| Removed | Registry |
|---|---|
| `ButtonManager#register`, `unregister`, `unregisters(Plugin)`, `getLoaders(Plugin)` | `Registries.BUTTON` (`writable(…).unregister(key)`, `unregisterAll(plugin)`, `registry(…).owner(key)`) |
| `ButtonManager#registerPermissible`, `getPermissibles()` | `Registries.PERMISSIBLE` (`getPermission(String)` stays) |
| `ButtonManager#registerAction` | `Registries.ACTION` (`getActionLoader(String)` stays) |
| `ButtonManager#registerRuleLoader` | `Registries.RULE` |
| `ButtonLoaderRegisterEvent#register(ButtonLoader)` | `Registries.BUTTON`, from your `onEnable`; the event still fires |
| `ComponentsManager#registerComponent` | `Registries.ITEM_COMPONENT` |
| `ItemManager#registerMechanicFactory` | `Registries.MECHANIC` |
| `CommandManager#registerArgumentValidator`, `unregisterArgumentValidator`, `getArgumentValidators()` | `Registries.COMMAND_ARGUMENT_TYPE` of `CommandArgumentType` (see [Commands](#api)) |
| `registry.Registry<T, R>`, `registry.RuleLoaderRegistry` | `RegistryType` + `RegistryManager`; rule types are in `Registries.RULE` |

A name already taken now throws `RegistrationException` (the old methods logged a warning and ignored the second
loader). Names are still read the same way: case, spaces and symbols are accepted.

`TagRegistry` keeps its static `registerTag` and `getMaterialTag`, but no longer extends `Registry`.

### `Inventory` and `InventoryEngine`

The getters that only make sense for an inventory with slots moved to `ContainerInventory` in 1.1.1.5 and are now
removed from `Inventory`: `size()`, `getType()`, `shouldCancelItemPickup()`, `getFillItemStack()`, `cleanInventory()`,
`setTitleAnimation(…)`, `getTitleAnimation()`, `getClearInvType()`, `isClickLimiterEnabled()`.

```java
// Before
int size = inventory.size();

// After
if (inventory instanceof ContainerInventory container) {
    int size = container.size();
}
```

`size()` is now declared on `ContainerInventory` (it was on `ChestInventory`), so every container inventory has it.
Dialog and Bedrock inventories no longer have these methods at all.

| Removed | Use instead |
|---|---|
| `DialogInventory#setExitActionButton`, `getExitActionButton()`, `getExitActionButton(Player)` | the same methods on `ServerLinksDialogInventory` |
| `DialogInventory#getBuild(Player)` and the `ZDialogInventoryBuild` record | the dialog renders its compiled name and external title itself |
| `ConfirmationDialogInventory#getYesText/getNoText/getYesTooltip/getNoTooltip(Player)` | render `getYesActionButtonRecord().labelTemplate()` (and `tooltipTemplate()`, the `No` record) for the player |
| `NoticeDialogInventory#getLabel(Player)`, `getLabelTooltip(Player)` | render the action button's compiled label and tooltip |
| `InventoryEngine#buildButton(Button)`, `displayButton(Button)`, `displayFinalButton(Button, int...)` | the overloads taking `Placeholders` (`new Placeholders()` when you have none) |
| `InventoryEngine#setMaxPage(int)` | nothing: zMenu computes it when the inventory opens |
| `BaseInventory#getSpigotInventory()` | `getInventory()` |

### Items

| Removed | Use instead |
|---|---|
| `MenuItemStack#getDurability()` returning a number | `MenuItemStackContext#getDurability()` (the durability as written, a `TextTemplate`) or `parseDurability(Player)` |
| `MenuItemStack#setNeedPlaceholderAPI(boolean)`, `setCacheItemStack(ItemStack)` | nothing: zMenu finds whether an item can be cached (`isStatic()`) and fills the cache itself |
| `Potion#fromDamage`, `getBrewer`, `setPotionBrewer`, `toDamageValue`, `getNameId` | nothing: pre-1.9 damage values. `Potion#getEffects()` now returns the effects of the potion type (it always failed before) |
| `Loader#save(…)` | `Loader#serialize(object, section, …)`, then save the configuration yourself |

### Player data

The player data API that `VariableService` replaced in 1.1.2.2 is removed: `api.players.DataManager`, `PlayerData`,
`Data`, the `storage.dto` records, `MenuPlugin#getDataManager()`, the player data methods of `StorageManager`
(`upsertData`, `clearData(…)`, `removeData`, `loadPlayers`, `loadInventories`) and `Tables.PLAYER_DATAS` /
`Tables.PLAYER_INVENTORIES`. `DataManager` is no longer registered as a Bukkit service.

```java
// Before
plugin.getDataManager().addData(player.getUniqueId(), data);
Optional<Data> coins = plugin.getDataManager().getData(player.getUniqueId(), "coins");

// After
VariableService variables = plugin.getVariableService();
variables.set(VariableRef.player(player.getUniqueId(), "coins"), "50", 0);
variables.increment(VariableRef.player(player.getUniqueId(), "coins"), BigDecimal.TEN, null);
Optional<Variable> coins = variables.getCached(VariableRef.player(player.getUniqueId(), "coins"));
```

`ActionPlayerData` no longer takes a `DataManager`:

| Removed | Use instead |
|---|---|
| `execute(Player, DataManager)`, `execute(Player, DataManager, Placeholders)` | `execute(Player, Placeholders)` |
| `toData(OfflinePlayer)`, `toData(OfflinePlayer, Placeholders)` | nothing: the action writes its variable through `VariableService` |

`StorageManager#getVisitedWorlds` and `#loadPlayedAnimations` throw `StorageReadException` (`api.storage`) when the
database cannot be read, instead of returning an empty set or map. An empty result now always means "nothing yet";
catch the exception and skip what you would grant once.

```java
// Before
Set<String> worlds = storage.getVisitedWorlds(playerId);

// After
Set<String> worlds;
try {
    worlds = storage.getVisitedWorlds(playerId);
} catch (StorageReadException exception) {
    return;
}
```

A `VariableStore` that writes a batch without a transaction (as Mongo or Redis do) fails `apply` with an
`UnappliedMutationsException` listing the changes it did not write; zMenu writes those again later. A store failing
with any other exception has the whole batch written again.

### Unused types

Removed, nothing replaces them: `annotations.PaperOnly`, `annotations.SpigotOnly`, `utils.PlatformType`,
`button.buttons.NoneButton` (extend `Button`), `exceptions.ButtonAlreadyRegisterException`,
`ItemComponentAlreadyRegisterException`, `ItemCreateException`, `interfaces.ItemComponentLoaderInterface`,
`interfaces.ReturnConsumer`, `interfaces.StringConsumer` (use `java.util.function`), `utils.ClickAction`,
`utils.TrimHelper`, `utils.itemstack.ZDamageReductionRecord`, `ZPersistentDataType`, `ZToolRule`,
`utils.resolvable.bukkit.ResolvablePlayerProfile`, and `EnumInventory.INVENTORY_MARKETPLACE`.

## Platform (Paper only)

### Minimum version: Paper 1.21.4

zMenu 1.2.0.0 needs Paper 1.21.4 or newer (`api-version: '1.21.4'`). The code kept for older servers is removed:

| Removed | Use instead |
|---|---|
| `api.itemstack.components.legacy.*`, except `LegacyEquippableComponent`, `LegacyProfileComponent`, `LegacyToolComponent` and `LegacyUnbreakableComponent` (still used on 1.21.4 to 1.21.8, before the matching Paper API) | the component of the same name in `api.itemstack.components` |
| `ItemComponentLoader#fromItemMeta(ItemStack)` | `fromItemStack(ItemStack)`, which reads Paper's data components |
| `utils.CompatibilityUtil` (`getTopInventory`) | `player.getOpenInventory().getTopInventory()`, `event.getView().getTopInventory()` |

`MenuPlugin#isPaper/isPaperOrFolia/isSpigot`, `PlatformType`, `@PaperOnly` and `@SpigotOnly` are removed, see
[Removed deprecated API](#removed-deprecated-api).

## Third-party types removed from the API

The API no longer exposes the libraries zMenu uses internally. The `zmenu-api` jar no longer bundles FoliaLib,
XSeries or Currencies (`fr.maxlego08.menu.hooks.folialib`, `.xseries`, `.currencies` are gone); an addon that used
them through zMenu must depend on them itself.

### Scheduler: `MenuScheduler` replaces FoliaLib

`MenuPlugin#getScheduler()` returns `fr.maxlego08.menu.api.scheduler.MenuScheduler` instead of FoliaLib's
`PlatformScheduler`, and tasks are `MenuTask` instead of `WrappedTask`. The method names are the same (`runNextTick`,
`runAsync`, `runLater`, `runTimer`, `runAtEntity`, `runAtEntityLater`, `runAtEntityTimer`, `runAtLocationLater`,
`teleportAsync`…), so most calls only change their imports.

```java
// Before
WrappedTask task = plugin.getScheduler().runAtEntityTimer(player, () -> tick(), 1, 1);
plugin.getScheduler().runNextTick(wrappedTask -> doSomething());

// After
MenuTask task = plugin.getScheduler().runAtEntityTimer(player, () -> tick(), 1, 1);
plugin.getScheduler().runNextTick(menuTask -> doSomething());
```

- `run`, `runNextTick`, `runAsync`, `runAtEntity` and `runAtLocation` return `void` (FoliaLib returned a `CompletableFuture`).
- The tasks run on Paper's schedulers (global region, entity, region, async) on Paper and on Folia alike. Async tasks
  use Paper's async scheduler instead of the Bukkit async pool.
- `PlayerTitleAnimation`: the protected field `wrappedTask` is now `MenuTask task`, and `getWrappedTask()` is `getTask()`.

### Sounds: no XSeries type

| Removed | Use instead |
|---|---|
| `SoundOption#getSound()` (returned XSeries' `XSound`) | `getSoundName()` (the sound as written), `getCategoryName()`, `play(Entity)` |

`getSoundName()` and `getCategoryName()` are no longer default methods: an implementation of `SoundOption` must provide them.

### `OpenLink`: Adventure instead of BungeeCord chat

`OpenLink#getAction()` returns Adventure's `net.kyori.adventure.text.event.ClickEvent.Action` instead of BungeeCord's
`net.md_5.bungee.api.chat.ClickEvent.Action`. The constants have the same names (`OPEN_URL`, `RUN_COMMAND`…), so the
`action` written in menus is read the same way.

### Currency requirement: no Currencies type

| Removed | Use instead |
|---|---|
| `CurrencyPermissible#getCurrency()` (returned the Currencies library's `Currencies`) | `getCurrencyName()`, the currency as written (`VAULT`, `PLAYERPOINTS`…) |

## Package moves and renames

The API is grouped by feature (`api.menu`, `api.button`, `api.item`, `api.action`, `api.requirement`, `api.rule`,
`api.text`, `api.dialog`, `api.bedrock`, `api.animation`, `api.resolvable`, `api.config`, `api.version`…) instead of by
kind (`utils`, `enums`, `loader`, `context`…), and the main types are renamed: `Inventory` is now `Menu`, the
`*Manager` services are `*Service`, `MenuItemStack` is `MenuItem`.

### Migrate automatically with OpenRewrite

zMenu ships an [OpenRewrite](https://docs.openrewrite.org) recipe, [`rewrite.yml`](rewrite.yml)
(`fr.maxlego08.menu.migrate.ZMenu1_2`), that rewrites the imports and type names of your code. zMenu itself was moved
with it. Copy `rewrite.yml` next to your build file, then:

```kotlin
// build.gradle.kts
plugins {
    id("org.openrewrite.rewrite") version "7.36.0"
}

rewrite {
    activeRecipe("fr.maxlego08.menu.migrate.ZMenu1_2")
    configFile = file("rewrite.yml")
}
```

```powershell
./gradlew rewriteRun
```

With Maven:

```powershell
mvn org.openrewrite.maven:rewrite-maven-plugin:run "-Drewrite.activeRecipes=fr.maxlego08.menu.migrate.ZMenu1_2" "-Drewrite.configLocation=rewrite.yml"
```

Run it while your project still compiles against `zmenu-api` 1.1.x, then switch the dependency to 1.2.0.0. The recipe
changes types and imports only: method names stay as they are (for example `getInventoryManager()` now returns a
`MenuService`).

### Every move

| Before | After |
|---|---|
| `api.Inventory` | `api.menu.Menu` (renamed) |
| `api.InventoryManager` | `api.menu.MenuService` (renamed) |
| `api.InventoryListener` | `api.menu.MenuListener` (renamed) |
| `api.InventoryOption` | `api.menu.MenuOption` (renamed) |
| `api.InventoryOptionType` | `api.menu.MenuOptionType` (renamed) |
| `api.ButtonManager` | `api.button.ButtonService` (renamed) |
| `api.MenuItemStack` | `api.item.MenuItem` (renamed) |
| `api.ItemManager` | `api.item.custom.CustomItemService` (renamed) |
| `api.ComponentsManager` | `api.item.component.ItemComponentService` (renamed) |
| `api.ResolvableContainerSlot` | `api.resolvable.bukkit.ResolvableContainerSlot` |
| `api.ResolvablePersistentDataEntry` | `api.resolvable.bukkit.ResolvablePersistentDataEntry` |
| `api.DialogManager` | `api.dialog.DialogService` (renamed) |
| `api.BedrockManager` | `api.bedrock.BedrockService` (renamed) |
| `api.PacketManager` | `api.packet.PacketManager` |
| `api.TitleAnimationManager` | `api.animation.title.TitleAnimationService` (renamed) |
| `api.loader.ButtonLoader` | `api.button.ButtonLoader` |
| `api.loader.ItemComponentLoader` | `api.item.component.ItemComponentLoader` |
| `api.loader.MaterialLoader` | `api.item.MaterialLoader` |
| `api.loader.ActionLoader` | `api.action.ActionLoader` |
| `api.loader.PermissibleLoader` | `api.requirement.PermissibleLoader` |
| `api.loader.DialogActionLoader` | `api.dialog.DialogActionLoader` |
| `api.itemstack.ItemComponent` | `api.item.ItemComponent` |
| `api.itemstack.ItemStackService` | `api.item.ItemStackService` |
| `api.itemstack.ItemStackSimilar` | `api.item.ItemStackSimilar` |
| `api.itemstack.MenuItemStackConversion` | `api.item.MenuItemStackConversion` |
| `api.itemstack.StaticCheck` | `api.item.StaticCheck` |
| `api.itemstack.Banner`, `Firework`, `LeatherArmor`, `Potion`, `TrimConfiguration` | `api.item.meta.*` |
| `api.context.MenuItemStackContext`, `BuildContext` | `api.item.*` |
| `api.context.DialogRenderContext` | `api.dialog.DialogRenderContext` |
| `api.context.BedrockRenderContext` | `api.bedrock.BedrockRenderContext` |
| `api.attribute.AttributApplier`, `AttributeEntry`, `AttributeMergeStrategy`, `AttributeWrapper`, `ModifierKey` | `api.item.attribute.*` |
| `api.requirement.Action`, `ActionResult` | `api.action.*` |
| `api.placeholder.LocalPlaceholder`, `AutoPlaceholder` | removed: `api.text.placeholder.ZMenuPlaceholder` and `PlaceholderService` (see [Text and placeholders](#text-and-placeholders)) |
| `api.utils.ClearInvType` | `api.menu.option.ClearInventoryMode` |
| `api.utils.OpenWithItem` | replaced by `api.item.click.ClickItem` (see [The item that opens a menu](#the-item-that-opens-a-menu-clickitem)) |
| `api.utils.InventoryReplacement`, `OpenLink`, `SwitchCaseButton`, `TextChange`, `TextChangeType`, `OpGrantMethod` | `api.menu.option.*` |
| `api.utils.Placeholders`, `MetaUpdater`, `MessageSender`, `LoreType` | `api.text.*` |
| `api.utils.DialogFallback` | `api.dialog.option.DialogFallback` |
| `api.utils.Loader`, `SectionSerializable`, `TypedMapAccessor`, `MapConfiguration` | `api.config.*` |
| `api.utils.version.ClientVersionManager`, `ClientVersionProvider`, `MinecraftVersion`, `PluginVersion`, `ProtocolVersions` | `api.version.*` |
| `api.enums.AmountType`, `ItemSource`, `ItemVerification`, `MenuItemRarity` | `api.item.*` |
| `api.enums.MessageType` | `api.text.MessageType` |
| `api.enums.PlaceholderAction` | `api.requirement.PlaceholderAction` |
| `api.loader.animation.slot.SlotAnimationLoader` | `api.animation.slot.SlotAnimationLoader` |
| `api.animation.PlayerTitleAnimation`, `TitleAnimation`, `TitleAnimationLoader`, `TitleAnimationSettings` | `api.animation.title.*` |
| package `api.engine` | `api.menu.view` |
| package `api.inventory` | `api.menu.type` |
| package `api.inventory.dialog` | `api.dialog.inventory` |
| package `api.inventory.bedrock` | `api.bedrock.inventory` |
| package `api.pagination` | `api.menu.pagination` |
| package `api.pattern` | `api.menu.pattern` |
| package `api.players.inventory` | `api.menu.saved` (`InventoriesPlayer` and `InventoryPlayer` are then replaced by `ClearedInventoryService`, see below) |
| package `api.utils.cuboid` | `api.menu.region` |
| package `api.button.buttons` | `api.button.type` |
| package `api.button.dialogs` | `api.dialog.button` |
| package `api.button.buttons.dialogs.body`, `.inputs` | `api.dialog.button.body`, `.input` |
| package `api.button.buttons.bedrock.components`, `.inputs` | `api.bedrock.button.component`, `.input` |
| package `api.itemstack.components` | `api.item.component.builtin` |
| package `api.itemstack.components.variants.*` | `api.item.component.builtin.variant.*` |
| package `api.itemstack.components.legacy` | `api.item.component.builtin.legacy` |
| package `api.enchantment` | `api.item.enchantment` |
| package `api.mechanic` | `api.item.custom.mechanic` |
| package `api.dupe` | `api.item.dupe` |
| package `api.utils.itemstack` | `api.item.meta` |
| package `api.utils.resolvable.*` | `api.resolvable.*` |
| package `api.requirement.permissible` | `api.requirement.type` |
| package `api.requirement.data` | `api.action.data` |
| package `api.rules`, `api.rules.loader` | `api.rule` |
| package `api.font` | `api.text.font` |
| package `api.utils.toast` | `api.text.toast` |
| package `api.enums.dialog` | `api.dialog` |
| package `api.enums.bedrock` | `api.bedrock` |
| package `api.utils.record.dialogs`, `api.utils.dialogs` | `api.dialog.option` |
| package `api.utils.record.bedrock` | `api.bedrock.option` |
| package `api.annotations` | `api.annotation` |
| package `api.event.events` | `api.event` |
| package `api.exceptions` | `api.exception` |

All names are relative to `fr.maxlego08.menu`.

### Implementation classes removed from the API

These classes were zMenu's own plumbing and are no longer part of the API (they moved into zMenu itself): `VInvManager`,
`InventoryLoadRequirement`, `InventoryRequirementType`, `ZBuildContext`, `ApplySpigotAttribute`, `AttributeUtil`,
`ItemUtil`, `ItemStackPlatformHelper`, `DistantPlaceholder`, `Message`, `IMessage`, `Tables`, `TagRegistry`,
`VersionFilter`, `SimpleCache`, `OfflinePlayerCache`, `ReflectionsCache`, `zcore.logger.Logger` and
`zcore.utils.PerformanceDebug`. Use Bukkit/Paper directly (for example `ItemStack#editMeta`, a `ComponentLogger` for
logging) or your own copy.

| Changed | Before → after |
|---|---|
| `CommandArgumentValidator#getErrorMessage()` | returned zMenu's `Message` → returns the message as text (`String`, MiniMessage or `&` codes; `%argument%` is replaced by the argument name) |
| `MenuPlugin#registerPlaceholder` | `ReturnBiConsumer<OfflinePlayer, String, String>` → `java.util.function.BiFunction<OfflinePlayer, String, String>` (`ReturnBiConsumer` is removed) |
| `ClearInvType#getRemoveItem()` / `setRemoveItem(…)` | implement `ClearInventoryMode#hideSlot` and `clearButtonSlot` in your own mode (`TriConsumer` is removed) |
| `api.utils.Comparison` | → `RequiresPlugin.Comparison` (same constants) |
| `api.utils.ColorUtils` | removed; `ResolvableColor.parseColor(Object)` reads a colour the same way |
| `MenuPlugin#getVInventoryManager()` | removed |
| `InventoryEngine#getPerformanceDebug()` | removed |

`AttributeMergeStrategy#merge(List<AttributeEntry>, List<AttributeEntry>)` is new: it merges attribute modifiers the
way the strategy says. The recipe migrates `Comparison` and `ReturnBiConsumer` (rename its `accept` calls to `apply`).

## Events

`FastEvent` is removed, with `MenuService#registerFastEvent`, `#unregisterListener(Plugin)` and `#getFastEvents()`, and
the `enable-fast-event` option. zMenu always fires the Bukkit events: listen to `ButtonLoadEvent`, `InventoryLoadEvent`
and `MenuOpenEvent` (see [Menu events](#menu-events-and-menulistener)) with a Bukkit `Listener`.

```java
// Before
inventoryManager.registerFastEvent(this, new FastEvent() {
    @Override
    public void onPlayerOpenInventory(PlayerOpenInventoryEvent event) { ... }
});

// After
@EventHandler
public void onOpen(MenuOpenEvent event) { ... }
```

## Actions that stop the actions after them

An action whose `executeChain` can return `ActionResult.STOP` (like `withdraw` and `take_item`) now says so with
`Action#canStop()`. With a `delay`, such an action holds back the rest of its list until it has run, and the rest runs
only if it did not stop: before, a delayed action always let the list go on. Override `canStop()` to return `true` in
your own stopping actions.

To run a list of actions, call `Action.runAll(actions, context)` (or `runAll(actions, context, filter, onError)`)
instead of looping over `preExecuteChain`: only `runAll` holds the list back. It returns before a held-back list has
run.

## Registries and registration

The registries are open to addons: anything zMenu registers, an addon can replace, wrap or remove.

| New | What it does |
|---|---|
| `WritableRegistry#replace(owner, value)` | replaces an entry (same key, aliases kept) and returns the previous value |
| `WritableRegistry#registerOrReplace(owner, value[, aliases])` | registers, or replaces when the key exists |
| `WritableRegistry#compose(owner, key, wrapper)` | wraps the current value, for example to add logging around a built-in action |
| `RegistryManager#create(RegistryType)` | creates your own registry, with owners, reload and cleanup like zMenu's |
| `RegistryManager#listen(type, RegistryListener)` | tells you about registrations, replacements, removals and reloads; returns a `Runnable` that stops listening |

```java
RegistryManager registries = plugin.getInventoryManager().getRegistries();
registries.writable(Registries.ACTION).compose(this, ZMenuKeys.key("message"), loader -> new LoggingActionLoader(loader));
```

When the plugin that replaced or wrapped an entry disables, the previous value comes back instead of the entry being
removed.

### Moved into registries

| Before | Now |
|---|---|
| `TitleAnimationService#registerLoader(String, TitleAnimationLoader)`, `#getLoader(String)` | `Registries.TITLE_ANIMATION`. `TitleAnimationLoader` is `Keyed`: its constructor takes the `Key` menus name it by (`title-animation.plugin`, read with `ZMenuKeys.parse`: `packet-events` is `zmenu:packet_events`). `getFirstLoader()` stays and reads the registry |
| (new) material tags of the `tag` rule | `Registries.MATERIAL_TAG` holds `api.rule.MaterialTag(Key, Tag<Material>)`; zMenu registers every material `Tag` constant by its field name (`WOOL` is `zmenu:wool`), an addon registers its own with `MaterialTag.of(name, tag)` |
| `PatternManager`'s maps of patterns and action patterns | `Registries.PATTERN` and `Registries.ACTION_PATTERN`, reloadable. `Pattern` and `ActionPattern` are `Keyed` (`key()` reads `name()` like `ZMenuKeys.parse`). `PatternManager`'s methods are unchanged and read the registries; a pattern given to `registerPattern`, or loaded with `loadPattern` from a file outside zMenu's `patterns` folder, is kept by each reload |
| `DialogService`'s map of zMenu's dialogs | `Registries.DIALOG`, reloadable: `zmenu:<file>`, or `zmenu:<path>` for a file of a sub folder. A file that cannot be read keeps its previous version. Dialogs other plugins load are not in it. `DialogService`'s methods are unchanged |
| `BedrockService`'s map of zMenu's forms | `Registries.BEDROCK_INVENTORY`, the same way as dialogs |
| `TextService.get().flow().tags(...)` for an addon's MiniMessage tags | (still works) `Registries.TEXT_TAG`: `TextTag.of(name, tag)` or `TextTag.of(id, resolver)`; the tags are added to the text engine while the entry is registered, and removed with their owner |
| `LocalPlaceholder`'s list of `%zmenu_...%` placeholders | `Registries.PLACEHOLDER` of `ZMenuPlaceholder` (keyed by its name). `MenuPlugin#registerPlaceholder` still works (owned by zMenu); an addon registering in the registry gets its placeholders removed when it disables |
| `InventoryTypeRegistry`, `DialogInventoryTypeRegistry` (core, static) | `CoreRegistries.CONTAINER_TYPE` and `CoreRegistries.DIALOG_TYPE` in core, entries `TypeLoader(Key, loader)` keyed `zmenu:<type>` (`zmenu:anvil`, `zmenu:notice`) |
| `BedrockInventoryTypeRegistry` (Bedrock hook, static) | `BedrockRegistries.BEDROCK_TYPE` in the Bedrock hook |

The type loaders return core types, so their registries are declared in core rather than in `Registries`: an addon
depending on zMenu's core can register, replace or wrap them like any other entry.

`Registries.SLOT_ANIMATION` no longer refuses registrations once the server has loaded: no registry of zMenu is
static any more. A registry an addon creates with `RegistryType.createStatic` still refuses changes after
`ServerLoadEvent`.

### Auto-registration for addons

An addon can use zMenu's `@Auto*` annotations (`@AutoActionLoader`, `@AutoButtonLoader`, `@AutoRuleLoader`,
`@AutoListener`…) like zMenu does. Add zMenu's annotation processor to your build, which writes the index of your
annotated classes into your jar:

```kotlin
dependencies {
    compileOnly("fr.maxlego08.menu:zmenu-api:<version>")
    annotationProcessor("fr.maxlego08.menu:zmenu-processor:<version>")
}
```

then register them from your `onEnable`:

```java
AutoRegistration result = menuPlugin.registerAutoClasses(this);
```

Only your jar's index is read. The entries are owned by your plugin and removed when it disables; listeners are
registered for your plugin. A class is built with a constructor taking the `MenuPlugin`, your plugin class, a
`Plugin`, or nothing. Name clashes and failures are in `AutoRegistration#failures()` instead of being thrown.
`@AutoHook` and `@AutoFontImage` are not supported for addons.

### `PluginVersion` compares versions segment by segment

`PluginVersion` (used by `@RequiresPlugin(version = …)`) no longer drops leading `0` segments, and a missing
segment counts as `0`: `0.9.5` is older than `1.0` (it was read as `9.5` and passed a `>= 1.0` check), and `2.0`
equals `2.0.0` (it was older). `equals` and `hashCode` follow: `1.0` and `1.0.0` are equal, `0.61.2` and `61.2` are
not. Check the `version` of your `@RequiresPlugin` annotations if they relied on the old ordering.

### Registering an addon: `RegistrationContext`

`MenuPlugin#registerAddon(Plugin, Consumer<RegistrationContext>)` gives an addon a context where everything is owned
by the addon, so no call needs the plugin again:

```java
@Override
public void onLoad() {
    MenuPlugin zMenu = (MenuPlugin) getServer().getPluginManager().getPlugin("zMenu");
    zMenu.registerAddon(this, context -> {
        context.registry(Registries.BUTTON).register(new MyButtonLoader(this));
        context.reloadable(Registries.PATTERN, reload -> reload.register(myPattern));
        context.registerAutoClasses();
    });
}
```

| Context method | What it does |
|---|---|
| `registry(type)` | an `OwnedRegistry` of an open registry: `register(value, aliases...)`, `replace`, `registerOrReplace`, `compose`, `unregister`, plus reading |
| `createRegistry(type)` | a registry of the addon's own |
| `reloadable(type, provider)`, `validator(type, validator)` | a provider or validator of a reloadable registry, run at each reload with zMenu's |
| `registerAutoClasses()` | the addon's `@Auto*` classes |

Called from `onLoad`, the callback runs once zMenu has registered its own types, before it reads its patterns,
inventories, dialogs, Bedrock forms and commands: those can use what the addon adds from their first load, without
waiting. Called later, it runs at once and the registries that got a provider or validator are reloaded. When the
addon disables, its entries are removed, its replacements and wrappers undone, and its providers and validators
removed, their registries reloaded without them (this last part also applies to `RegistryManager#provider` and
`#validator` called directly).

## Text and placeholders

### `PaperMetaUpdater` merged into `MetaUpdater`

`MetaUpdater` was the text API for Spigot and `PaperMetaUpdater` added the Component methods. zMenu only runs on
Paper, so the two are now one interface: `MetaUpdater` holds every method `PaperMetaUpdater` had (`getComponent`,
`render`, `withTagResolver`, `withValueTag`, `updateDisplayName(ItemMeta, Component)`, `updateLoreComponents`,
`createInventory(Component, …)`, `getTextService`, `getMiniMessage`…), and `PaperMetaUpdater` is removed.

```java
// Before
if (plugin.getMetaUpdater() instanceof PaperMetaUpdater paper) {
    Component title = paper.getComponent(text);
}

// After
Component title = plugin.getMetaUpdater().getComponent(text);
```

Every signature that took or returned `PaperMetaUpdater` now uses `MetaUpdater`: `DialogRenderContext<…, MetaUpdater, …>`
in the dialog buttons, `DialogInventory#buildDialog`, `CanvasRenderContext`, `PlayerTitleAnimation#getMetaUpdater`,
`ResolvableComponent` and `ItemComponentLoader#toResolvableComponent`. Implementations of `MetaUpdater` must implement
the Component methods; `clearCache()` is no longer a default method.

The deprecated `MetaUpdater#updateLore(ItemMeta, List<String>, Player)` and `(ItemMeta, List<String>, OfflinePlayer)`
are removed: use `updateLoreComponents` with rendered lines, or `updateLore(ItemMeta, List<String>, LoreType)`.

### Text as written: read it from the compiled template

Configured texts are compiled once into templates. The getters that returned the text as written, deprecated in
1.1.2.2, are removed; read the source from the template (`Template#source()`, `TextService.sources(TemplateList)`),
or render the template for a player.

| Removed | Use instead |
|---|---|
| `MenuItemStackContext#getDisplayName()` | `getDisplayNameTemplate(null)`, then `.source()` (null when the item has no name) |
| `MenuItemStackContext#getLore()` | `TextService.sources(getLoreTemplate(null))` |
| `MenuItemStackContext#getTranslatedDisplayName()`, `getTranslatedLore()` | `getDisplayNameTemplate(locale)` / `getLoreTemplate(locale)` (they fall back to the default text); set translations with `setTranslatedDisplayName` / `setTranslatedLore` |
| `MenuItemStackContext#isNeedPlaceholderAPI()` | `!isStatic()` |
| `TitleAnimationSettings#titles()` | `TextService.sources(frames())` |
| `VanillaDialogInput#getLabel()` | `getLabelTemplate().source()` |
| `ActionButtonRecord#label()`, `tooltip()` | `labelTemplate().source()`, `tooltipTemplate().source()` |
| `ActionButtonRecord#parse(Player)` | render `labelTemplate()` / `tooltipTemplate()` for the player |
| `DialogListBackButton#label()`, `tooltip()` | `labelTemplate().source()`, `tooltipTemplate().source()` |
| `SingleOption#id()`, `display()` | `idTemplate().source()`, `displayTemplate().source()` |
| `BedrockSimpleOption#optionName()` | `optionNameTemplate().source()` |
| `Button#getMessages()` | `TextService.sources(...)` of the compiled messages; `Button#setMessages(List<String>)` still compiles them. `Button#getPlayerHead()` now returns `getPlayerHeadTemplate().source()` |

`MenuItemStackContext#getDisplayNameTemplate`, `getLoreTemplate` and `isStatic` are no longer default methods: an
implementation must provide them.

### Old placeholder API

| Removed | Use instead |
|---|---|
| `api.placeholder.Placeholder` and its `Api`, `Local`, `Placeholders` classes | `TextService.get().flow()` (`format`, `formatText`), `MetaUpdater#render`, or `MenuPlugin#parse(…)` |
| `Placeholders#placeholders()` | `flatten()` |
| `Placeholders#parse(String, String, String)` | `register(key, value)`, then `parse(String)` |

### `%zmenu_…%` placeholders: `ZMenuPlaceholder` and `PlaceholderService`

`LocalPlaceholder` and `AutoPlaceholder` are removed. `Registries.PLACEHOLDER` holds `ZMenuPlaceholder`, built with
`ZMenuPlaceholder.exact(name)` or `prefix(name)`, and `PlaceholderService` resolves them.
`MenuPlugin#registerPlaceholder(String, BiFunction)` keeps its signature and registers a prefix whose function gets
the player (null when there is none) and the rest of the key, as before. The zMenu PlaceholderAPI expansion
(`DistantPlaceholder`) is internal and unchanged for PlaceholderAPI users: `%zmenu_…%` still works.

| Before | After |
|---|---|
| `KeyedRegistry<AutoPlaceholder>` from `registry(Registries.PLACEHOLDER)` | `KeyedRegistry<ZMenuPlaceholder>` |
| `new AutoPlaceholder("name_", (player, argument) -> …)` | `ZMenuPlaceholder.prefix("name_").text(context -> …)` (`context.player()`, `context.argument()`), or `exact("name")` for a name without argument |
| `LocalPlaceholder.getInstance().register(name, function)` | `MenuPlugin#registerPlaceholder(name, function)`, or the registry through `MenuPlugin#registerAddon` so the placeholder goes when your plugin disables |
| reading `player == null` in the function | `.withoutPlayer("0")`: the function only runs with a player |
| `LocalPlaceholder.getInstance().onRequest(player, key)` | `MenuService#getPlaceholderService().resolve(key, player)` (a `PlaceholderValue`; `asText()` for text or null) |
| `LocalPlaceholder.getInstance().setPlaceholders(player, text)` | `PlaceholderService#parse(text, player)` |
| `LocalPlaceholder.getInstance().getPlugin()` | your own reference to zMenu, or `PlaceholderService.installed()` for the service |

```java
// Before
registry.register(new AutoPlaceholder("coins", (player, argument) -> String.valueOf(coins(player))));

// After
registry.register(ZMenuPlaceholder.exact("coins")
        .withoutPlayer("0")
        .text(context -> String.valueOf(coins(context.player()))));
```

An exact name wins over a prefix, and the longest prefix wins over a shorter one, whatever the registration order.
A value is `text` (formatted text, as before), `plain` (shown as written) or `component`. In zMenu's text engine a
`plain` value and a `component` are inserted without being parsed; through PlaceholderAPI, which takes text, a
component is given as legacy text.

A placeholder that throws no longer fails the text: it is left as written and the error is logged once.
`PlaceholderService.installed()` gives zMenu's service from code that has no `MenuPlugin` at hand.

## Configuration

### `Configuration` is filled from `ZMenuSettings`

- **Change**: `Configuration#getInstance()`, `#load(FileConfiguration)`, `#save(FileConfiguration, File)` and the
  `updated` field are removed. zMenu's options are declared once in `ZMenuSettings` (`api.configuration`) and read,
  written and checked by the settings API (`api.settings`); `Configuration.apply(SettingsView)` copies them into the
  static fields, which keep their names and stay up to date.
- **Before**

  ```java
  Configuration.getInstance().load(plugin.getConfig());
  boolean debug = Configuration.enableDebug;
  ```

- **After**

  ```java
  Settings settings = menuPlugin.getSettingsService().get(menuPlugin, "zmenu").orElseThrow();
  boolean debug = settings.get(ZMenuSettings.DEBUG);
  settings.listen(ZMenuSettings.DEBUG, (oldValue, newValue) -> { });
  ```

  Reading `Configuration.enableDebug` still works. To change an option, commit a transaction instead of setting the
  field (a field set by hand is replaced at the next reload):

  ```java
  settings.edit().set(ZMenuSettings.DEBUG, true).commit(null);
  ```

- **Why**: an option was written four times (field, path enum, `load`, `save`); `config.yml` was only written on
  `/zm reload` or shutdown, and an edit made by hand meanwhile was overwritten.

### Your own settings: `@ConfigOption` and `ConfigDialogBuilder` are removed

- **Change**: declare your options as `Setting<T>` constants in a `SettingsSchema` and register it with
  `SettingsService#register(plugin, schema)` instead of `ConfigManagerInt#registerConfig(builder, Class, plugin)`.
  Removed: `@ConfigOption`, `@ConfigUpdate` (`api.configuration.annotation`), `ConfigDialogBuilder`
  (`api.configuration.dialog`), `ConfigFieldProcessor`, `ConfigManagerInt` and `DialogService#getConfigManager()`.
  Players edit registered settings with `/zm settings <plugin>:<schema>` (the dialog is built from the schema: one page
  per category, a review before applying), the console with `/zm settings get|set|add|remove|reset|reload`.
  A custom value type replaces a `ConfigFieldProcessor`: implement `SettingType<T>` (read from the file, write, parse
  typed text, format) and declare the setting with `Setting.of(id, type)`.
- **Before**

  ```java
  public class MyConfig {
      @ConfigOption(type = DialogInputType.NUMBER_RANGE, label = "Delay", startRange = 0, endRange = 100)
      public static int delay = 20;
      @ConfigUpdate
      public static boolean updated;
  }
  configManager.registerConfig(new ConfigDialogBuilder("My plugin", "My plugin"), MyConfig.class, plugin);
  ```

- **After**

  ```java
  public static final Setting<Integer> DELAY = Setting.integer("delay").defaultValue(20).range(0, 100).build();
  public static final SettingsSchema SCHEMA = SettingsSchema.builder("myplugin").settings(DELAY).build();

  Settings settings = menuPlugin.getSettingsService().register(plugin, SCHEMA);
  int delay = settings.get(DELAY);
  ```

  The schema reads `config.yml` of your plugin (`SettingsSchema.Builder#file` for another file) and writes the
  changed values back at once, keeping the other keys and the comments. A validator returns a `SettingMessage`
  (`SettingMessages.message(key, …)` for the built-in texts, `SettingMessage.of("text")` for your own), and server owners
  translate your labels, descriptions and messages in zMenu's `lang/<language>/settings-texts.yml`; read texts through
  `SettingsService#texts()` when you show them yourself.
- **Why**: annotations only take constants (no validator, no computed choices, no translated label), work on static
  fields by reflection, in no guaranteed order, and need the load and save code written again by hand.

## Dialog canvases

### `CanvasManager#regenerate` returns before the pack is ready

`regenerate(String)` generates the pack off the server thread and returns at once. Right after the call,
`getGeneratedPack()` and `getProblems()` still give the previous pack. Calls made while a generation runs are merged
into one more generation. A pack plugin that needs the files while it builds its own pack keeps calling
`generateForPackBuild(String)`, which still generates on the calling thread and returns the pack.

```java
// Before
canvasManager.regenerate("my addon changed its glyphs");
GeneratedPack pack = canvasManager.getGeneratedPack().orElseThrow();

// After: generate and read it on your own thread
canvasManager.generateForPackBuild("my addon changed its glyphs").ifPresent(pack -> { ... });
```

## Commands

### Command files (`commands/*.yml`)

Commands are Brigadier commands with typed arguments. Every command and sub-command has the same keys.

A file of the previous format is converted when zMenu loads it: the file is rewritten in the new format, the original
is kept next to it as `<name>.yml.old`, and the console lists what could not be kept exactly (a `location` is now three
numbers, an unknown argument type takes any text). Comments inside a converted command are not kept. Files an addon
loads with `CommandManager#loadCommand` are converted the same way. The table below is what the conversion does, for
files written by hand.

| Before | Now |
|---|---|
| `command` | `name` (default: the section name) |
| `console-can-use: true` | `sender: any` (the default); `sender: player` for players only, `sender: console` for the console only |
| `inventory`, `actions`, `actions-requirements` | `executes.inventory`, `executes.actions`, `executes.requirements` (each requirement runs its `success` or `deny` actions; the command goes on either way) |
| argument `is-required: false` | `optional: true` (arguments are required by default) |
| argument `default-value` | `default` |
| argument `auto-completion` | `suggestions` (a list, or `value: tooltip`) |
| argument `inventory`, `actions` | the argument's `executes.inventory`, `executes.actions`: they run when it is the last argument given |
| argument `perform-main-action: false` | `main-executes: false`: the command's own `executes` does not run when this argument is the last one given |
| `"name,required,inventory"` arguments | `- name: <name>` sections |
| `console-can-use` left out (players only) | `sender: player` |
| an optional argument followed by a required one | required (it always had to be typed) |
| argument type `online-player` | `player` |
| argument type `player` (any name) | `offline-player` (a known player) or `word` |
| `int`, `boolean`, `material` | `integer`, `bool`, `item` |
| `entity-type`, `block` | `resource` with `registry: entity-type` / `registry: block` |
| `bedrock-player` | `bedrock-player` (unchanged; now also completes only Bedrock players) |
| `location` (`x,y,z` in one word) | `location` (three numbers, `~` allowed) |
| `string`, no type, or an unknown type | `word` (one word), or `greedy` (the rest of the line) for the last argument; `string` is now a quoted string |

New keys: `description`, `flags` (`--name`, after the arguments, or before them when the last argument is `greedy`
or `message`), `usage`. An unknown key is an error.

```yaml
# Before
commands:
  punish:
    command: punish
    permission: admin.punish
    inventory: example_punish
    arguments:
      - name: target
        type: online-player
      - name: reason
        auto-completion: [cheat, chat]
        actions:
          - type: message
            messages: ["%target% for %reason%"]

# After
commands:
  punish:
    permission: admin.punish
    sender: player
    arguments:
      - name: target
        type: player
      - name: reason
        suggestions: [cheat, chat]
    executes:
      inventory: example_punish
      actions:
        - type: message
          messages: ["%target% for %reason%"]
```

### API

| Removed | Use instead |
|---|---|
| `api.command.Command` | `api.command.node.CommandNodeDefinition` (a record; sub-commands are nodes too), registered as a `RegisteredCommand` |
| `api.command.CommandArgument` | `CommandArgumentDefinition` (`type()` is a `CommandArgumentType`, `optional()`, `defaultValue()`, `suggestions()`, `executes()`, `mainExecutes()`) |
| `CommandArgumentValidator`, `@AutoCommandArgumentValidator`, `Registries.COMMAND_ARGUMENT_VALIDATOR` | `CommandArgumentType`, `@AutoCommandArgumentType`, `Registries.COMMAND_ARGUMENT_TYPE`: build a Brigadier `ArgumentType` from the argument's options and read the parsed value as a `CommandArgumentValue` |
| `CommandManager#registerCommand(Command)` | `register(Plugin, CommandNodeDefinition)` |
| `CommandManager#unregisterCommands(Command)` | `unregister(RegisteredCommand)` |
| `CommandManager#getCommand(Menu)` | `getCommands()` and `definition().executes().inventory()` |
| `CommandManager#getArgumentValidator(String)` | `getRegistries().registry(Registries.COMMAND_ARGUMENT_TYPE).get(ZMenuKeys.parse(type))` |
| `CommandManager#loadCommand(Plugin, File)` returning nothing | returns the registered commands; invalid ones are logged |

`getCommands`, `getCommand(String)` and `reload` now take and return `RegisteredCommand`. `getPlayerArgument` and
`setPlayerArgument` are unchanged.

Register a command from code with the builder:

```java
KeyedRegistry<CommandArgumentType> types = menuPlugin.getInventoryManager().getRegistries().registry(Registries.COMMAND_ARGUMENT_TYPE);
CommandNodeDefinition shop = CommandNodeDefinition.builder("shop")
        .description("Open the shop")
        .permission("myaddon.shop")
        .sender(CommandSenderType.PLAYER)
        .optionalArgument("category", types.getOrThrow(ZMenuKeys.parse("word")), "blocks")
        .switchFlag("silent", "s")
        .opens("shop")
        .build();
menuPlugin.getCommandManager().register(this, shop);
```

Add an argument type (usable by arguments and by typed flags, `type: myaddon:level`) without writing a class:

```java
menuPlugin.getInventoryManager().getRegistries().writable(Registries.COMMAND_ARGUMENT_TYPE).register(this,
        CommandArgumentType.of("myaddon:level", options -> IntegerArgumentType.integer(1, options.getInt("max", 100)),
                (context, name) -> {
                    int level = context.getArgument(name, Integer.class);
                    return new CommandArgumentValue(level, String.valueOf(level));
                }));
```

Read a value with the `name` given to `read`: a flag's value is stored under another name than the flag's.

## Buttons and items

### Loaders take a `LoadContext`

`Loader<T>#load(YamlConfiguration configuration, String path, Object... objects)` is now `load(LoadContext context)`.
The context (`api.config.load`) gives everything the `Object...` arguments carried by position:

| `LoadContext` | What it gives |
|---|---|
| `configuration()`, `path()` | the whole file and the section's path (ending with a dot), as before |
| `section()` | the section itself |
| `file()`, `owner()`, `plugin()` | the file, the plugin it belongs to, zMenu |
| `registries()` | the registries |
| `menu()`, `buttonDefaults()` | the menu being loaded and the defaults of its buttons, when there are |
| `report()` | a `LoadReporter` (`warn`, `error`) that logs with the file and the path |
| `child(key)`, `at(path)`, `withMenu`, `withButtonDefaults` | the context of another section |

```java
// Before
public TitleAnimation load(YamlConfiguration configuration, String path, Object... objects) {
    File file = (File) objects[0];
    ...
}

// After
public TitleAnimation load(LoadContext context) {
    YamlConfiguration configuration = context.configuration();
    String path = context.path();
    File file = context.file();
    ...
}
```

This applies to every `Loader<T>`, including `TitleAnimationLoader` and the `Loader<Button>` of
`ButtonService#getLoaderButton`: it names the button after the last key of the context's path and takes the button
defaults from `withButtonDefaults` (the menu's when there are none). The class of the menu to build, given before as an
`Object...` argument, is a constructor argument of zMenu's inventory loaders.

### `MenuItem` is read-only: build items with `MenuItemBuilder`

The setters of `MenuItem` (`setMaterial`, `setDisplayName`, `setLore`, `setAmount`, `setGlowing`, `setModelID`...,
`setDisplayNameTemplate`, `setLoreTemplate`, and `addItemComponent`, 48 methods) are removed. A built item no longer
changes: build a new one.

| Before | Now |
|---|---|
| create an item and call its setters | `itemStackService.newItem().material("DIAMOND").displayName("<aqua>Shop")...build()` |
| change an item: `item.setDisplayName("Other")` | `item.toBuilder().displayName("Other").build()`, a copy; `item` does not change |
| `item.addItemComponent(component)` | `item.with(component)`, a copy |

`MenuItemBuilder` has one method per removed setter, named without `set` (`setModelID` → `modelId`,
`setToolTipStyle` → `tooltipStyle`, `addItemComponent` → `component`). A builder builds once. Items read from menu
files are unchanged, and every getter stays.

`ItemComponent#getParentLoader()` is `@Nullable`: a component built in code without a loader has none.

### Button loaders: `load(LoadContext)` and `buttonDefaults`

`ButtonLoader` keeps `load(YamlConfiguration, String, DefaultButtonValue)`, and zMenu now calls
`ButtonLoader#load(LoadContext)`, which by default calls it with the context's file, path and a copy of the button
defaults. The defaults are the immutable `ButtonDefaults` record (`from(DefaultButtonValue)`, `toValue()`).

Changing the `DefaultButtonValue` given to `load` no longer changes the defaults zMenu reads afterwards (slot, page,
permanent...). A type that changes them overrides `buttonDefaults(ButtonDefaults)`, called before `load`:

```java
@Override
public @NotNull ButtonDefaults buttonDefaults(@NotNull ButtonDefaults defaults) {
    DefaultButtonValue value = defaults.toValue();
    value.setPermanent(true);
    return ButtonDefaults.from(value);
}
```

## Opening menus and the player session

Menus are opened with a typed `MenuOpenRequest` (`api.menu.open`) instead of positional `Object...` arguments, and
each player has a `MenuSession` (`api.menu.session`) holding the menu they see, its page and the menus they came
through (`MenuHistory`, immutable, each entry with its page). The session is the single source of truth: buttons and
actions no longer copy and change lists of menus.

```java
// Before
List<Menu> oldInventories = inventoryEngine.getOldInventories();
oldInventories.add(inventoryEngine.getMenuInventory());
menuService.openInventory(player, target, 1, oldInventories);

// After
menuService.openFromCurrent(player, target, 1);

// Or, with every option
menuService.open(MenuOpenRequest.builder(player, target)
        .page(2)
        .history(menuService.session(player).historyForNextMenu())
        .cause(OpenCause.OPEN)
        .build());
```

| Before | After |
|---|---|
| `MenuService#openInventory(Player, Menu)`, `(Player, Menu, int)`, `(Player, Key)`, `(Player, Key, int)` | `open(...)` with the same arguments; returns an `OpenResult` |
| `MenuService#openInventory(Player, Menu, int, List<Menu>)` | `open(MenuOpenRequest)` |
| `MenuService#openInventoryWithOldInventories(Player, Menu, int)` | `openFromCurrent(Player, Menu, int)` |
| going back by removing the last menu of `getOldInventories()` | `MenuService#back(Player)`: the previous menu, on the page the player left it |
| going home by opening `getOldInventories().getFirst()` with an empty list | `MenuService#home(Player)` |
| opening another page of the same menu with its old inventories | `MenuService#openPage(Player, int)` |
| `MenuService#updateInventory(Player)`, `updateInventory(Player, Plugin)` | `reopen(Player)`, `reopen(Player, Plugin)` |
| `MenuService#updateInventoryCurrentPage(Player)` | `reopen(Player)` |
| `MenuService#getCurrentPlayerInventory(Player)` | `session(player).currentMenu()`, an `Optional<Menu>` |
| `PaginationManager#getMenuPage(UUID)`, `getMenuMaxPage(UUID)`, `setMenuPage(UUID, int, int)` | `findSession(uuid)` then `page()`, `maxPage()`; zMenu sets them when a menu opens |
| `InventoryEngine#getOldInventories()` (a live, changeable list) | `getHistory()` (the history the view was opened with) or `session(player).history()` |
| `BaseInventory#getArgs()` | `getOpenRequest()` |
| `api.menu.engine.OpenCause` (enum `OPEN`, `REFRESH`) | `api.menu.open.OpenCause` (`OPEN`, `REFRESH`, `PAGE`, `BACK`, `HOME`, `RELOAD`, or your own with `OpenCause.of(key)`); `InventoryEngine#getOpenCause()` |
| `Menu#getMaxPage(Collection<Pattern>, Player, Object...)`, `sortButtons(int, Object...)`, `sortPatterns(Pattern, int, Object...)` | the same without the `Object...` |
| `MenuListener#onInventoryPreOpen(Player, BaseInventory, int, Object...)` | `onInventoryPreOpen(Player, BaseInventory, MenuOpenRequest)` |
| `DialogService#openDialog(Player, DialogInventory, List<Menu>)`, `BedrockService#openBedrockInventory(Player, BedrockInventory, List<Menu>)` | the same with a `MenuHistory` (`session(player).historyForNextMenu()` to come back to the current menu); for dialogs, `DialogService#open(MenuOpenRequest)`, which also takes `OpenData` and returns an `OpenResult` |
| menu arguments (`arguments` of the `inventory` and `dialog` actions, `%zmenu_argument_<name>%`) to pass a value to one menu | still work; for a value of this opening only, `OpenData` (`MenuOpenRequest.Builder#data(key, value)`, or `data:` on the actions), read as `%open_<key>%` |
| `Button#onBackClick(...)` | listen to `MenuOpenEvent` and check `OpenCause.BACK.equals(event.getCause())` (`OpenCause` is a record: compare with `equals`) |

`MenuOpenEvent` (named `PlayerOpenInventoryEvent` in 1.1.x, see [Menu events](#menu-events-and-menulistener)) holds the request: `getRequest()`/`setRequest(...)`, plus `getPage`/`setPage`,
`getHistory`/`setHistory` and `getCause()`. `getOldInventories()`/`setOldInventories(...)` are removed. Dialogs and
Bedrock forms now use the page and history a listener sets.

A request carries `OpenData`: values for this opening (`%open_<key>%` in the menu, shown as written) and, for a
dialog, its initial canvas state. They are kept by pages, refreshes and canvas clicks (`MenuSession#data()`) and in
the history (`MenuHistory.Entry#data()`), so `back` and `home` give them back.

The session is emptied when the player leaves the menus (closes the last one, dies, opens an inventory that is not a
zMenu one) and removed when they quit, so `back` after leaving does nothing. The `jump` button keeps the history like
`next` and `previous` (it used to clear it), and `back` returns to the page the player was on (it used to open page 1).

## Immutable menus: `ContainerMenu`, `MenuType`, `MenuOption`

Chest-like menus are immutable and built with a builder. The setters are gone; change a menu with `toBuilder()`,
which gives a copy. The container types are renamed:

| Before | After |
|---|---|
| `api.menu.type.ContainerInventory` | `api.menu.type.ContainerMenu` |
| `api.menu.type.ChestInventory` | `api.menu.type.ChestMenu` |
| `api.menu.type.AnvilInventory` | `api.menu.type.AnvilMenu` (`getRenameRequirements()` reads the `AnvilMenu.RENAME_REQUIREMENTS` attribute) |
| `ContainerInventory#setTitleAnimation`, `setSlotAnimation`, `setCloseAnimation`, `Menu#setInventoryReplacement` | the builder: `titleAnimation`, `openAnimation`, `closeAnimation`, `replacement` |
| `ContainerInventory#getFillItemStack()`, `isFillItemUseCache()` | `fillItem()`, a `FillItem(item, useCache)` record |
| `ContainerInventory#cleanInventory()` | `clearInventory()` |

`Menu` only keeps what every menu has (chest menus, dialogs, Bedrock forms). These moved to `ContainerMenu`, so dialogs
and Bedrock forms no longer stub them:

| Before (`Menu`) | After (`ContainerMenu`) |
|---|---|
| `getButtons()`, `getButtons(Class)`, `getPatterns()`, `getUpdateInterval()` | the same |
| `getOpenWithItem()` | `openItem()`, a [`ClickItem`](#the-item-that-opens-a-menu-clickitem) |
| `getMaxPage(Collection<Pattern>, Player)` | `maxPage(Player)` |
| `sortButtons(int)`, `sortPatterns(Pattern, int)` | `buttonsOn(int)`, `patternButtonsOn(Pattern, int)` |
| `openInventory`, `postOpenInventory`, `closeInventory` | the same (called by the chest view) |

```java
// Before
if (menu.getOpenWithItem() != null) { ... }

// After
if (menu.openItem() != null) { ... }
```

Building a menu from code:

```java
MenuType chest = menuService.getRegistries().registry(Registries.MENU_TYPE).get(ZMenuKeys.key("chest")).orElseThrow();
ContainerMenu menu = menuService.newContainerMenu(chest, plugin, "shop")
        .name("<gold>Shop")
        .size(27)
        .buttons(buttons)
        .build();
menuService.open(player, menu);
```

**Custom menu classes.** `MenuService#loadInventory(Plugin, String|File, Class<? extends Menu>)` and
`loadInventoryOrSaveResource(Plugin, String, Class)` are removed, with the reflective `(Plugin, String, String, int, List)`
constructor zMenu called. Register a `MenuType` instead (registry `Registries.MENU_TYPE`): it reads its own keys into
the builder, and a menu file picks it with `menu-type: <key>`. Without `menu-type`, a file uses `zmenu:<inventory type>`
(`zmenu:chest`, `zmenu:anvil`), or a plain type for an inventory type nothing is registered for.

```java
public final class ShopType implements MenuType {
    public static final MenuAttribute<Double> DISCOUNT = MenuAttribute.of(Key.key("myshop", "discount"), Double.class);

    public @NotNull Key key() { return Key.key("myshop", "shop"); }
    public @NotNull InventoryType inventoryType() { return InventoryType.CHEST; }
    public void load(@NotNull LoadContext context, @NotNull ContainerMenu.Builder builder) {
        builder.attribute(DISCOUNT, context.configuration().getDouble(context.path() + "discount"));
    }
}
```

**Options.** `MenuOption` is `Keyed` and registered as an instance in `Registries.MENU_OPTION` (was `INVENTORY_OPTION`
holding `MenuOptionType`s whose class zMenu built by reflection). It reads a `LoadContext` into a `MenuOptionTarget`
(conditional names, attributes) instead of changing the menu through setters; for a chest menu the target is the
`ContainerMenu.Builder`. Data without a dedicated field goes in a `MenuAttribute<T>`, read back with
`Menu#attribute(attribute)`.

```java
// Before
public void loadInventory(Menu inventory, File file, YamlConfiguration configuration, MenuService menus, ButtonService buttons) {
    if (inventory instanceof ContainerInventory container) container.setSlotAnimation(...);
}

// After
public void load(LoadContext context, MenuOptionTarget target) {
    if (target instanceof ContainerMenu.Builder builder) builder.openAnimation(...);
}
```

## The item that opens a menu: `ClickItem`

`OpenWithItem` is replaced by `ClickItem` (`api.item.click`), built with a builder and set with
`ContainerMenu.Builder#openItem`. `ClickItemService` (`MenuPlugin#getClickItemService()`, also a Bukkit service) builds
and gives the item, and finds the menu of an item.

| Before (`OpenWithItem`) | After |
|---|---|
| `new OpenWithItem(item, actions, similar)` | `ClickItem.builder(item).filter(ClickFilter.ofActions(actions)).comparison(similar).build()` |
| `ContainerMenu#getOpenWithItem()` | `Menu#openItem()`: a dialog or a Bedrock form can have one too |
| `getItemStack()` | `item()`, null for a custom item (`itemId()`) |
| `getActions()` | `filter()`, a `ClickFilter`: the clicks, what is clicked (`ClickTarget`) and the hand (`ClickHand`) |
| `getItemStackSimilar()` | `comparison()` |
| `shouldTrigger(event)` | removed: zMenu finds the menu of a click itself, by the tag of the item first. Listen to `ClickItemUseEvent`, or use `ClickItemService#find(ItemStack)` |

```java
// Before
ItemStack item = container.getOpenWithItem().getItemStack().build(player);
player.getInventory().addItem(item);

// After: the item has the tag of zMenu, and what does not fit is dropped
menuPlugin.getClickItemService().give(player, menu);
```

`ClickItemUseEvent` is called when a player clicks with an item that opens a menu or has the `on-click` mechanic, and
can be cancelled. A class that implements `CustomItemService` must add `createItem(Player, String)`.

`BedrockService#open(MenuOpenRequest)` opens a form with `OpenData` and returns an `OpenResult`, as `DialogService#open`
does. The `openBedrockInventory` methods call it, so a class that implements `BedrockService` only has to add `open`.

The key of a dialog or a Bedrock form loaded for another plugin has the name of that plugin (`zessentials:homes`), no
longer `zmenu`.

## The view of an open menu: `MenuView`

The runtime side of an open menu is one interface, `api.menu.view.MenuView`, which merges `InventoryEngine` and
`BaseInventory`. The `api.menu.engine` package is now `api.menu.view` (the OpenRewrite recipe migrates the names).

| Before | After |
|---|---|
| `api.menu.engine.InventoryEngine`, `api.menu.engine.BaseInventory` | `api.menu.view.MenuView` |
| `api.menu.engine.AnvilInventoryEngine` | `api.menu.view.AnvilMenuView` |
| `api.menu.engine.ItemButton` | `api.menu.view.PlacedItem` |
| `api.menu.engine.InventoryResult`, `Pagination` | same names in `api.menu.view` |
| `BaseInventory#isClose()` | `MenuView#isClosed()`, or `state()` (`ViewState.OPENING`, `OPEN`, `CLOSED`) |
| `BaseInventory#setTitleAnimation`, `setClearInvType`, `setClickLimiterEnabled` | removed: the view reads them from its `ContainerMenu` |
| `MenuListener` methods taking `BaseInventory` | the same taking `MenuView` |
| every other method taking `InventoryEngine` (`Button#checkPermission`, `Button#onRender`, `renderElement`, `BedrockInventory#buildForm`…) | the same taking `MenuView`; the recipe changes the type |
| `ContainerMenu#closeInventory(Player, MenuView)` | `closeInventory(Player, MenuView, CloseReason)` |
| `api.menu.option.EnumInventory` | removed |

A view closes once, through `MenuView#close(CloseReason)` (`CLOSED`, `SWITCH`, `DEATH`, `QUIT`): it stops its tasks,
gives the player inventory back when they leave the menus, and runs the close actions. A second call does nothing and
returns `false`.

**Settings per menu.** `ContainerMenu#getSettings()`, `ContainerMenu.Builder#settings(MenuSettings)` and
`MenuView#setting(Setting)` are new abstract methods: a class implementing these interfaces must add them
(`MenuSettings.EMPTY` keeps the server's values). A menu file changes the settings declared
`SettingBuilder#menuOverridable()` in its `settings` section; code that reads such a setting for an open menu reads
`view.setting(ZMenuSettings.X)` instead of the `Configuration` field, so the menu's value applies. Today:
`close-on-move`, `max-move-distance`, `close-on-damage`, `enable-cooldown-click`, `cooldown-click-milliseconds`,
`disable-double-click-event`, `enforce-click-types`, `skip-close-actions-on-inventory-switch`, `enable-toast`,
`enable-packet-event-click-limiter`, `packet-event-click-limiter-milliseconds` and `all-clicks-type`. `Configuration.values()` gives the
current values of `config.yml` as a `SettingsView`; writing one of these `Configuration` fields directly no longer
changes what the views do: apply a snapshot (`Configuration.apply(snapshot.with(…))`) or change the settings through
`Settings#edit()`.

An addon's own settings work the same way: declare them `menuOverridable()` in the schema it registers with
`SettingsService#register`, read them with `view.setting(MY_SETTING)`, and menu files set them under the name of the
addon's plugin in lower case. A menu using that section waits for the addon to register its settings before it loads.

```yaml
settings:
  close-on-move: false
  myaddon:
    max-claims: 3
```

`Menu#getSettings()` and `Menu#getEffectiveSettings()` are new default methods (`MenuSettings.EMPTY`); dialogs and
Bedrock forms return the settings of their own `settings` section, which only takes `enable-toast`. A
`Pattern` has `settings()` (default `MenuSettings.EMPTY`); `ContainerMenu#getEffectiveSettings()` merges the settings
of its patterns, in order, then its own (`MenuSettings#withAll`), and is what `view.setting` reads. Code that read
`ContainerMenu#getSettings()` to know the value for a menu reads `getEffectiveSettings()` instead. In core,
`ClickTypeParser.parse(names, all)` takes the click types `ALL` means, and `RequirementLoader` passes the menu's
`all-clicks-type`.

**Packet click limiter.** `ContainerMenu#isClickLimiterEnabled()`, `ContainerMenu.Builder#clickLimiter(boolean)` and
`MenuView#isClickLimiterEnabled()` are removed: read `view.setting(ZMenuSettings.PACKET_CLICK_LIMITER)` and
`PACKET_CLICK_LIMITER_MILLISECONDS`. In menu files, `click-limiter-enabled: false` is replaced by
`settings.enable-packet-event-click-limiter: false`; the old key still works, with a warning in the console. A menu
can now also turn the limiter on when `config.yml` has it off, and set its own `packet-event-click-limiter-milliseconds`.
The limiter of an open menu is read when the menu opens: a change of `config.yml` applies from the next opening.

In core (for addons that depend on it, like zMenu's NMS module): `VInventory` is `view.BaseMenuView`,
`InventoryDefault` is `view.ContainerMenuView`, `VInventoryManager` is split into `view.MenuOpener` (opens) and
`view.MenuViewListener` (events; `ZPlugin#getMenuViewListener()`). The views of a menu type are created by a
`view.ViewFactory` registered in `CoreRegistries.VIEW_FACTORY` (or `HookContext#registerViewFactory`), replacing
`registerInventory(int id, InventoryType, VInventory)` and the reflective `clone()`. A view overrides
`onClosed(CloseReason)` instead of `onClose(InventoryCloseEvent, …)` and `onInventorySwitch(…)`.

## Actions and requirements run in a `MenuContext`

Actions, permissibles and requirements take one `api.menu.context.MenuContext` instead of
`(Player, Button, InventoryEngine, Placeholders)`. The context holds the player, zMenu (`plugin()`), the placeholders,
the menu (chest menu, dialog or Bedrock form; null for a command or an item), the open view when there is one
(`view()`, an `Optional`), the player's history, the button and the `MenuTrigger` (`CLICK`, `OPEN`, `CLOSE`, `RENDER`,
`DIALOG`, `BEDROCK`, `COMMAND`, `ITEM`, `ANIMATION`, `OTHER`). Outside a chest view (dialogs, Bedrock forms, commands,
item mechanics, canvases) there is no view: an action no longer receives a fake inventory.

```java
// Before
@Override
protected void execute(Player player, Button button, InventoryEngine inventory, Placeholders placeholders) {
    inventory.getPlugin().getScheduler().runAtEntity(player, task -> player.sendMessage(placeholders.parse("%name%")));
    inventory.cancel(button.getSlot());
}

// After
@Override
protected void execute(MenuContext context) {
    Player player = context.player();
    context.plugin().getScheduler().runAtEntity(player, task -> player.sendMessage(context.placeholders().parse("%name%")));
    context.view().ifPresent(view -> view.cancel(context.button().getSlot()));
}
```

| Before | After |
|---|---|
| `Action#execute(Player, Button, InventoryEngine, Placeholders)` | `execute(MenuContext)` |
| `Action#preExecute(…)`, `preExecuteChain(…)`, `executeChain(…)` | the same taking a `MenuContext`; `Action.runAll(actions, context)` runs a list until one stops it |
| `Permissible#hasPermission(Player, Button, InventoryEngine, Placeholders)` | `hasPermission(MenuContext)` |
| `Requirement#execute(…)`, `RefreshRequirement#needRefresh(…)`, `canRefresh(…)`, `ConditionalName#hasPermission(…)` | the same taking a `MenuContext` |
| `Menu#getName(Player, InventoryEngine, Placeholders)`, `getNameTemplate(…)` | `getName(MenuContext)`, `getNameTemplate(MenuContext)` |
| `MenuService#getFakeInventory()` | for actions and requirements: `MenuService#context(player, menu, placeholders, trigger)` (no view, the player's history); `detachedView()` is only for rendering buttons outside a chest until the button redesign |
| running actions for another player with the same values | `context.withPlayer(other)` (also `withButton`, `withPlaceholders`, `withTrigger`) |

Build a context yourself with `MenuContext.of(view, player, button, placeholders, trigger)` in a view, or
`MenuContext.builder(player, plugin)` anywhere else. The built-in `close`, `back`, `inventory`, `dialog` and `bedrock`
actions work without a view (from a dialog, `back` returns to the chest menu); `refresh`, `refresh-slot`, `set-item`
do nothing without one, and `check-inventory` fails.

### `ItemPermissible#getAmount()` returns a `ResolvableInt`

- **Change**: `ItemPermissible#getAmount()` returns `@NotNull ResolvableInt` instead of `int`: the `item` requirement
  reads `amount` as a number or a placeholder expression, like `take-item`. An amount below 1 requires one item.
- **Before / After**: `int amount = permissible.getAmount();` →
  `int amount = Resolvable.resolveOrDefault(buildContext, permissible.getAmount(), 1);` (or `getResolvedValue()` when
  `isDynamic()` is false).
- **Why**: a placeholder amount was read as 0, and an amount of 0 let every player through.

## Clearing the player inventory: `ClearInventoryMode`

The `ClearInvType` enum is replaced by `ClearInventoryMode` (`api.menu.option`), a registry of modes,
`Registries.CLEAR_INVENTORY_MODE`. zMenu registers `zmenu:default` (`ClearInventoryMode.DEFAULT`) and `zmenu:nms`
(hides the inventory with zMenu's packet handler, recommended), the PacketEvents hook `zmenu:packet_event`. Menu files keep `clear-inventory-type: PACKET_EVENT` (read as `zmenu:packet_event`, case ignored);
a mode nobody registered falls back to the default. An addon adds its own mode by registering an instance:

```java
menuService.getRegistries().writable(Registries.CLEAR_INVENTORY_MODE).register(plugin, new MyMode());
```

| Before | After |
|---|---|
| `ClearInvType.DEFAULT`, `ClearInvType.PACKET_EVENT` | `ClearInventoryMode.DEFAULT`; the packet mode is the hook's, compare with `storesInventory()` or the key |
| `ClearInvType#setOnInventoryClose`, `setOnButtonClear`, `setRemoveItem` (changing the shared constant) | implement `reveal`, `clearButtonSlot`, `hideSlot` in your own mode |
| `getRequiredPlugin()`, `hasRequiredPlugin()` | register the mode only when its plugin is there |
| `ContainerMenu#getClearInvType()`, `MenuView#getClearInvType()` | `getClearInventoryMode()` |
| `ContainerMenu.Builder#clearInvType(ClearInvType)` | `clearInventoryMode(ClearInventoryMode)` |

A mode only decides how the slots look: taking the items out, keeping them and giving them back is done by zMenu, the
same way for every mode. `ClearInventoryMode#restore(Player, InventoriesPlayer)` is replaced by `reveal(Player)`,
called after zMenu gave the inventory back; a mode no longer touches the saved inventory. `ClearInventoryMode.DEFAULT`
empties nothing itself any more (`hideSlot` and `clearButtonSlot` do nothing): zMenu takes the items out.

`CloseReason.OPEN_FAILED` is new: a view that was never shown (another plugin cancelled the opening, building it
failed) is closed with it, without its close actions; `leavesTheMenus()` is false for it. A `switch` over
`CloseReason` needs the new case.

### `InventoriesPlayer` → `ClearedInventoryService`

`InventoriesPlayer` and `InventoryPlayer` are removed. The emptied inventory is no longer kept in memory and in the
`saved_inventories` table: it is written in the player's own persistent data, in the same tick the inventory is
emptied, so the server saves both together and a crash can never keep one without the other. `ClearedInventoryService`
(`api.menu.saved`, `MenuPlugin#getClearedInventoryService()`, also a Bukkit service) has the whole lifecycle:

| Before | After |
|---|---|
| `MenuPlugin#getInventoriesPlayer()`, the `InventoriesPlayer` Bukkit service | `getClearedInventoryService()`, the `ClearedInventoryService` Bukkit service |
| `storeInventory(Player)`, `storeInventoryTemporary(Player, mode)`, `storeInventoryTemporaryOrClear(Player, mode)` | `enter(Player, ClearInventoryMode)` (does nothing when already emptied by that mode, gives back first when emptied by another) |
| `giveInventory(Player)`, `forceGiveInventory(Player)` | `leave(Player, LeaveReason)`: puts the items back in their slots, adds what the player got meanwhile, keeps what does not fit as pending items given back later |
| `hasSavedInventory(UUID)`, `getPlayerInventory(UUID)`, `getInventory(UUID)` | `state(Player)`: a read-only `ClearedInventory` (mode, stored, slots, server, time) |
| an addon writing over a player item from a menu | `stash(Player, slot, ItemStack)` first: the item is given back in that slot (or where there is room) with the inventory, in menus without `clear-inventory` too |
| `clearInventorie(UUID)` | removed: forgetting a saved inventory loses the items; `leave` gives them back |
| `loadInventories()`, `restoreAllInventories()` | removed: the data travels with the player; `leaveAll(LeaveReason.SHUTDOWN)` runs on disable |
| `InventoryPlayer` (`setItems`, `toInventoryString`, `isPermanent`…) | removed |
| `StorageManager#storeInventory(UUID, InventoryPlayer)`, `#removeInventory(UUID)` | removed; zMenu only reads the rows zMenu 1.1 left in `saved_inventories`, gives them back when the player joins and deletes them |


Anti-dupe alerts are zMenu actions now (`anti-dupe-actions` in `config.yml`):

| Before | After |
|---|---|
| `api.item.dupe.DupeItem` (unused) | removed; listen to `MenuItemRemovedEvent` (`api.event`): player, a copy of the item, `RemovalSource`, location, menu key; cancelling it skips `anti-dupe-actions` |
| `Configuration.enableAntiDupeDiscordNotification`, `antiDupeDiscordWebhookUrl`, `antiDupeMessage` | removed; the keys are still read from `config.yml` while `anti-dupe-actions` is empty; `Configuration.antiDupeActionsCooldown` is new |
| a `switch` over `MenuTrigger` | add `ANTI_DUPE` (actions run by `anti-dupe-actions`) |

Menu items are marked with the view that shows them: `DupeManager#protectItem(ItemStack, int owner)` and
`DupeManager#getOwner(ItemStack)` are new, and `DupeManager.NO_OWNER` is the owner `protectItem(ItemStack)` writes. A
`DupeManager` implemented outside zMenu must add both methods. Items zMenu writes in the player inventory are always
marked, whatever `enable-anti-dupe` says, and `isDupeItem` is true for them: an addon telling the player's own items
from menu items with `isDupeItem` keeps working.

## Menu events and `MenuListener`

`PlayerOpenInventoryEvent` is renamed `MenuOpenEvent` (same request, page and history setters; `getInventory()` is
`getMenu()`). A page change is a `MenuOpenEvent` whose `getCause()` is `OpenCause.PAGE`. Two events are new:
`MenuOpenedEvent` once a chest-like menu is shown (asynchronous openings included), and `MenuCloseEvent` once when its
view closes, with the `CloseReason` (`CLOSED`, `SWITCH`, `DEATH`, `QUIT`).

`MenuListener` methods take the view instead of the player (`view.getPlayer()`):

| Before | After |
|---|---|
| `addItem(MenuView, boolean inPlayerInventory, PlacedItem, boolean antiDupe)` | `onPlaceItem(MenuView, PlacedItem, boolean antiDupe)`; `item.isInPlayerInventory()` |
| `updateItem(MenuView, boolean inPlayerInventory, PlacedItem)` | `onUpdateItem(MenuView, PlacedItem)` |
| `onInventoryPreOpen(Player, MenuView, MenuOpenRequest)` | `onPreOpen(MenuView, MenuOpenRequest)` |
| `onInventoryPostOpen(Player, MenuView)` | `onOpened(MenuView)`, now also for asynchronous openings |
| `onInventoryClose(Player, MenuView)` (only when leaving the menus) | `onClose(MenuView, CloseReason)`, on every close; `reason.leavesTheMenus()` for the old behaviour |
| `onButtonClick(Player, PlacedItem)` | `onButtonClick(MenuView, PlacedItem)` |
| `onInventorySwitch(Player, MenuView, MenuView)` | `onSwitch(MenuView from, MenuView to)` |

New: `onAnimatePlayerSlot(MenuView, int slot, ItemStack)` is called when a slot animation draws in a player inventory
slot; return true when you showed it yourself (a mode that only hides the inventory, like `zmenu:packet_event`), and
zMenu leaves the real item in the slot.

## Dialog canvases

`CanvasRenderContext` has a new record component, `scope` (`CanvasScope`): what one drawing of a canvas shares, a
cache asked once per drawing (`scope().cached(key, supplier)`) and the list entry an element is drawn for
(`scope().entry()`). Code calling the canonical constructor (eleven arguments) adds `CanvasScope.create()`; the
seven-argument constructor is unchanged. `with(Map)` keeps the scope; `withEntry(list, entry, index)` is the context of
an entry of a `CanvasSource`.

New defaults, nothing to change: `CanvasVariants#entryIcons()` and `#entryIcon(glyph, y)` (an element drawing the
item of a list entry declares the source's icons through them; `entryIcon` calls `glyph` by default) and
`CanvasBuilder#hasGlyph(glyph, y)` (true by default).

New abstract methods, for the few addons that implement these interfaces themselves (zMenu is their only known
implementation):

- `CanvasManager#click(context, element, actions)`: the click event of a canvas element. Its click runs
  `CanvasClickEvent`, the click handlers, then the element's own actions. An element calling
  `callback(player, consumer)` still works, but nothing can listen to its clicks. Custom elements should use
  `context.click(name(), player -> { ...; return refresh; })`, where returning `true` draws the dialog again.
- `CanvasManager#hasClickHandlers(context, element)`
- `CanvasManager#change(player, dialog, element, key, previous, value)`: called before a widget writes a value. A
  custom widget calls it and writes nothing when it returns `false`.
- `DialogService#name(dialog)`, `#handlers(plugin)`, `#register(plugin, name, supplier)` and
  `#registerDefault(plugin, name, supplier)`
- `CanvasManager#condition(raw)`: reads a condition written like `visible` (`CanvasCondition`).

Widgets have a base in the API, `api.dialog.canvas.widget`: `CanvasWidget`, `AbstractCanvasWidget`,
`AbstractPagedCanvasWidget`, `CanvasWidgetSettings`, `CanvasWidgetPart` and `PageNavigation`, with `CanvasSections`
for the checks of a loader. They replace zMenu's own `WidgetElement`, `PagedWidget`, `WidgetSettings`, `WidgetPart` and
`PageNavigation` of `fr.maxlego08.menu.dialog.canvas.widget`, which were never API; code that used them anyway:

| Before (zMenu jar) | After (`fr.maxlego08.menu.api.dialog.canvas…`) |
|---|---|
| `widget.WidgetElement` | `widget.AbstractCanvasWidget`; `value(context)` is public |
| `widget.PagedWidget` | `widget.AbstractPagedCanvasWidget` |
| `widget.WidgetSettings` | `widget.CanvasWidgetSettings`; `enabled()` is a `CanvasCondition` |
| `widget.WidgetPart` | `widget.CanvasWidgetPart` |
| `widget.PageNavigation` | `widget.PageNavigation` |
| `element.ElementSections` | `CanvasSections` |
| `CanvasStateActions.isValidKey(key)` | `CanvasStateService.isValidKey(key)` |

The dialogs a plugin loaded (`loadDialog`, `loadInventory`) are removed when the plugin disables. A plugin that loads
them again in `onEnable` needs no change.

A dialog's name is now `<plugin>:<name>` with the plugin that loaded it. `Menu#getPlugin()` of a dialog is always
zMenu, so it no longer gives the name: use `DialogService#name(dialog)`.

## Storage and variables

_Nothing yet._
