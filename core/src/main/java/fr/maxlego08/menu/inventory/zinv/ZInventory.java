package fr.maxlego08.menu.inventory.zinv;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionResult;
import fr.maxlego08.menu.api.animation.title.TitleAnimation;
import fr.maxlego08.menu.api.animation.slot.settings.SlotAnimationSettings;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.button.PaginateButton;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.menu.engine.InventoryResult;
import fr.maxlego08.menu.api.menu.type.ContainerInventory;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.menu.MenuOption;
import fr.maxlego08.menu.api.menu.MenuOptionType;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.menu.option.ClearInvType;
import fr.maxlego08.menu.api.menu.option.InventoryReplacement;
import fr.maxlego08.menu.api.menu.option.OpenWithItem;
import fr.maxlego08.menu.api.menu.pattern.Pattern;
import fr.maxlego08.menu.api.menu.saved.InventoriesPlayer;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.requirement.ConditionalName;
import fr.maxlego08.menu.api.requirement.Permissible;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.common.utils.ZUtils;
import fr.maxlego08.menu.inventory.inventories.InventoryDefault;
import fr.maxlego08.menu.inventory.setter.ContainerInventorySetter;
import fr.robie.minimessageflow.Template;
import fr.robie.minimessageflow.TextTemplate;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.*;

public class ZInventory extends ZUtils implements ContainerInventorySetter {

    private final Plugin plugin;
    private final String name;
    private final String fileName;
    private final int size;
    private final List<Button> buttons;
    private final List<ConditionalName> conditionalNames = new ArrayList<>();
    private Key key;
    private InventoryReplacement inventoryReplacement;
    private Map<String, String> translatedNames = new HashMap<>();
    private final transient Map<String, Template> nameTemplates = new java.util.concurrent.ConcurrentHashMap<>();
    private List<Pattern> patterns = new ArrayList<>();
    private MenuItem fillItemStack;
    private boolean fillItemUseCache = true;
    private int updateInterval;
    private File file;
    private boolean clearInventory;
    private ClearInvType clearInvType = ClearInvType.DEFAULT;
    private boolean ItemPickupDisabled;
    private boolean isClickLimiterEnabled = true;
    private Requirement openRequirement;
    private OpenWithItem openWithItem;
    private InventoryType type = InventoryType.CHEST;
    private @Nullable TextTemplate targetPlayerName;
    private TitleAnimation titleAnimation;
    private SlotAnimationSettings slotAnimation;
    private SlotAnimationSettings closeAnimation;
    private List<Action> openActions = new ArrayList<>();
    private List<Action> closeActions = new ArrayList<>();

    /**
     * @param plugin   The plugin where the inventory comes from
     * @param name     Inventory name
     * @param fileName Inventory file name
     * @param size     Inventory size
     * @param buttons  List of {@link Button}
     */
    public ZInventory(Plugin plugin, String name, String fileName, int size, List<Button> buttons) {
        super();
        this.plugin = plugin;
        this.name = name;
        this.fileName = fileName;
        this.size = size;
        this.buttons = buttons;
    }

    @Override
    public @NotNull Key key() {
        return this.key == null ? ContainerInventorySetter.super.key() : this.key;
    }

    @Override
    public void setKey(Key key) {
        this.key = key;
    }

    @Override
    public int size() {
        return this.size;
    }

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public String getName(@NotNull Player player, InventoryEngine inventoryDefault, Placeholders placeholders) {

        if (!this.conditionalNames.isEmpty()) {
            ConditionalName selected = null;
            int highestPriority = Integer.MIN_VALUE;
            for (ConditionalName conditionalName : this.conditionalNames) {
                if (conditionalName.hasPermission(player, null, inventoryDefault, placeholders)) {
                    if (selected == null || conditionalName.priority() > highestPriority) {
                        selected = conditionalName;
                        highestPriority = conditionalName.priority();
                    }
                }
            }

            if (selected != null) {
                return selected.name();
            }
        }

        String locale = this.findPlayerLocale(player);
        return locale == null ? this.name : this.translatedNames.getOrDefault(locale, this.name);
    }

    @Override
    public @NotNull Template getNameTemplate(@NotNull Player player, InventoryEngine inventoryDefault, Placeholders placeholders) {
        return this.nameTemplates.computeIfAbsent(this.getName(player, inventoryDefault, placeholders), name -> TextService.get().flow().compile(name));
    }

    @Override
    public InventoryType getType() {
        return this.type;
    }

    @Override
    public void setType(@NotNull InventoryType type) {
        this.type = type;
    }

    @Override
    public boolean shouldCancelItemPickup() {
        return this.ItemPickupDisabled;
    }

    @Override
    public void setCancelItemPickup(boolean ItemPickupDisabled) {
        this.ItemPickupDisabled = ItemPickupDisabled;
    }

    @Override
    public String getFileName() {
        return this.fileName;
    }

    @Override
    public Collection<Button> getButtons() {
        return Collections.unmodifiableCollection(this.buttons);
    }

    @Override
    public <T extends Button> List<T> getButtons(Class<T> type) {
        List<T> filtered = new ArrayList<>();
        for (Button button : this.getButtons()) {
            if (type.isAssignableFrom(button.getClass())) {
                filtered.add(type.cast(button));
            }
        }
        return filtered;
    }

    @Override
    public Plugin getPlugin() {
        return this.plugin;
    }

    @Override
    public int getMaxPage(Collection<Pattern> patterns, Player player, Object... objects) {
        List<Button> buttons = new ArrayList<>(this.buttons);
        patterns.forEach(pattern -> buttons.addAll(pattern.buttons()));

        int maxSlotInventory = -1;
        for (Button button : buttons) {
            if (!button.isPlayerInventory()) {
                maxSlotInventory = Math.max(maxSlotInventory, button.getSlot());
            }
        }
        int maxPageInventory = (maxSlotInventory >= 0) ? (maxSlotInventory / this.size) + 1 : 1;

        int maxSlotPlayerInventory = -1;
        for (Button button : buttons) {
            if (button.isPlayerInventory()) {
                maxSlotPlayerInventory = Math.max(maxSlotPlayerInventory, button.getSlot());
            }
        }
        int maxPagePlayerInventory = (maxSlotPlayerInventory >= 0) ? (maxSlotPlayerInventory / 36) + 1 : 1;

        final int maxPageFinal = Math.max(maxPageInventory, maxPagePlayerInventory);

        PaginateButton selected = null;
        int maxPaginationSize = Integer.MIN_VALUE;
        for (Button button : buttons) {
            if (button instanceof PaginateButton paginateButton) {
                int paginationSize = paginateButton.getPaginationSize(player);
                if (selected == null || paginationSize > maxPaginationSize) {
                    selected = paginateButton;
                    maxPaginationSize = paginationSize;
                }
            }
        }

        if (selected != null) {
            int slotsSize = selected.getSlots().size();
            if (slotsSize > 0) {
                int calculated = (int) Math.ceil((double) maxPaginationSize / slotsSize);
                return Math.max(maxPageFinal, calculated);
            }
        }
        return maxPageFinal;
    }

    @Override
    public List<Button> sortButtons(int page, Object... objects) {
        List<Button> sorted = new ArrayList<>();
        for (Button button : this.buttons) {
            int size = button.isPlayerInventory() ? 36 : this.size;
            int slot = button.getRealSlot(size, page);
            if (slot >= 0 && slot < size) {
                sorted.add(button);
            }
        }
        return sorted;
    }

    @Override
    public List<Button> sortPatterns(Pattern pattern, int page, Object... objects) {
        if (!pattern.enableMultiPage()) return new ArrayList<>(pattern.buttons());
        List<Button> sorted = new ArrayList<>();
        for (Button button : pattern.buttons()) {
            int slot = button.getRealSlot(this.size, page);
            if (slot >= 0 && slot < this.size) {
                sorted.add(button);
            }
        }
        return sorted;
    }

    @Override
    public InventoryResult openInventory(Player player, InventoryEngine inventoryDefault) {
        if (this.openRequirement != null && !this.openRequirement.execute(player, null, inventoryDefault, new Placeholders())) {
            return InventoryResult.PERMISSION;
        }

        InventoriesPlayer inventoriesPlayer = inventoryDefault.getPlugin().getInventoriesPlayer();
        InventoryHolder holder = player.getOpenInventory().getTopInventory().getHolder();

        if (holder instanceof InventoryDefault inventoryHolder) {
            this.clearPlayerInventoryButtons(player, inventoryHolder);

            if (inventoryHolder.getMenuInventory() instanceof ContainerInventory containerInventory && containerInventory.clearInventory() && !this.clearInventory) {
                inventoriesPlayer.giveInventory(player);
            } else if (this.clearInventory) {
                if (this.clearInvType == ClearInvType.DEFAULT){
                    inventoriesPlayer.storeInventory(player);
                } else {
                    inventoriesPlayer.storeInventoryTemporaryOrClear(player);
                }
            }
        } else if (this.clearInventory) {
            if (this.clearInvType == ClearInvType.DEFAULT) {
                inventoriesPlayer.storeInventory(player);
            } else {
                inventoriesPlayer.storeInventoryTemporary(player);
            }
        }

        var placeholders = new Placeholders();
        for (Action action : this.openActions) {
            if (action.preExecuteChain(player, null, inventoryDefault, placeholders) == ActionResult.STOP) {
                break;
            }
        }

        return InventoryResult.SUCCESS;
    }

    private void clearPlayerInventoryButtons(Player player, InventoryEngine inventoryDefault) {
        for (Button button : inventoryDefault.getButtons()) {
            if (button.isPlayerInventory()) {
                for (int slot : button.getSlots()) {
                    if (slot >= 0 && slot <= 36) {
                        this.clearInvType.getOnButtonClear().accept(player, slot);
                    }
                }
            }
        }
    }

    private List<ItemStack> collectSessionItems(Player player, InventoryEngine inventoryDefault) {
        Set<Integer> buttonSlots = new HashSet<>(inventoryDefault.getPlayerInventoryItems().keySet());
        for (Button button : inventoryDefault.getButtons()) {
            if (button.isPlayerInventory()) {
                buttonSlots.addAll(button.getSlots());
            }
        }

        List<ItemStack> sessionItems = new ArrayList<>();
        var playerInventory = player.getInventory();
        int storageSize = Math.min(playerInventory.getSize(), 36);
        for (int slot = 0; slot < storageSize; slot++) {
            if (buttonSlots.contains(slot)) continue;
            ItemStack item = playerInventory.getItem(slot);
            if (item != null && !item.getType().isAir()) {
                sessionItems.add(item.clone());
                playerInventory.setItem(slot, null);
            }
        }
        return sessionItems;
    }

    private void restoreSessionItems(Player player, List<ItemStack> sessionItems) {
        if (sessionItems.isEmpty()) return;
        Map<Integer, ItemStack> leftovers = player.getInventory().addItem(sessionItems.toArray(new ItemStack[0]));
        leftovers.values().forEach(leftover -> player.getWorld().dropItemNaturally(player.getLocation(), leftover));
    }

    @Override
    public void postOpenInventory(Player player, InventoryEngine inventoryDefault) {

    }

    @Override
    public void closeInventory(Player player, InventoryEngine inventoryDefault) {

        MenuPlugin menuPlugin = inventoryDefault.getPlugin();
        menuPlugin.getScheduler().runAtEntityLater(player, task -> {
            InventoryHolder newHolder = player.getOpenInventory().getTopInventory().getHolder();
            boolean isInNewzMenuInventory = newHolder instanceof InventoryDefault;
            // A null holder is still another inventory (InvUI windows, Bukkit.createInventory(null, ...)), not a zMenu one
            if (!isInNewzMenuInventory) {

                List<ItemStack> sessionItems = this.clearInventory && this.clearInvType != ClearInvType.PACKET_EVENT ? this.collectSessionItems(player, inventoryDefault) : Collections.emptyList();

                this.clearPlayerInventoryButtons(player, inventoryDefault);

                if (this.clearInventory) {
                    InventoriesPlayer inventoriesPlayer = menuPlugin.getInventoriesPlayer();
                    this.clearInvType.getOnInventoryClose().accept(inventoriesPlayer, player);
                    this.restoreSessionItems(player, sessionItems);
                }
            }
            var placeholders = new Placeholders();
            if (isInNewzMenuInventory) {
                for (Action action : this.closeActions) {
                    if (!Configuration.skipCloseActionsOnInventorySwitch.contains(action.getType())) {
                        if (action.preExecuteChain(player, null, inventoryDefault, placeholders) == ActionResult.STOP) {
                            break;
                        }
                    }
                }
            } else {
                for (Action action : this.closeActions) {
                    if (action.preExecuteChain(player, null, inventoryDefault, placeholders) == ActionResult.STOP) {
                        break;
                    }
                }
            }
        }, 1);

    }

    @Override
    public MenuItem getFillItemStack() {
        return this.fillItemStack;
    }

    @Override
    public boolean isFillItemUseCache() {
        return this.fillItemUseCache;
    }

    @Override
    public void setFillItemUseCache(boolean fillItemUseCache) {
        this.fillItemUseCache = fillItemUseCache;
    }

    @Override
    public void setFillItemStack(MenuItem fillItemStack) {
        this.fillItemStack = fillItemStack;
    }

    @Override
    public int getUpdateInterval() {
        return this.updateInterval;
    }

    @Override
    public void setUpdateInterval(int updateInterval) {
        this.updateInterval = updateInterval;
    }

    /**
     * @return the size
     */
    public int getSize() {
        return this.size;
    }

    /**
     * @return the file
     */
    public File getFile() {
        return this.file;
    }

    @Override
    public void setFile(File file) {
        this.file = file;
    }

    @Override
    public boolean cleanInventory() {
        return this.clearInventory;
    }

    @Override
    public Requirement getOpenRequirement() {
        return this.openRequirement;
    }

    @Override
    public void setOpenRequirement(Requirement openRequirement) {
        this.openRequirement = openRequirement;
    }

    @Override
    public OpenWithItem getOpenWithItem() {
        return this.openWithItem;
    }

    @Override
    public void setOpenWithItem(OpenWithItem openWithItem) {
        this.openWithItem = openWithItem;
    }

    @Override
    public Map<String, String> getTranslatedNames() {
        return this.translatedNames;
    }

    @Override
    public void setTranslatedNames(Map<String, String> translatedNames) {
        this.translatedNames = translatedNames;
    }

    @Override
    public List<ConditionalName> getConditionalNames() {
        return this.conditionalNames;
    }

    @Override
    public void setClearInventory(boolean clearInventory) {
        this.clearInventory = clearInventory;
    }

    @Override
    public List<Pattern> getPatterns() {
        return this.patterns;
    }

    @Override
    public void setPatterns(List<Pattern> patterns) {
        this.patterns = patterns;
    }

    @Override
    public @Nullable TextTemplate getTargetPlayerNameTemplate() {
        return this.targetPlayerName;
    }

    @Override
    public String getTargetPlayerNamePlaceholder() {
        return TextService.source(this.targetPlayerName);
    }

    @Override
    public void setTitleAnimation(TitleAnimation load) {
        this.titleAnimation = load;
    }

    @Override
    public TitleAnimation getTitleAnimation() {
        return this.titleAnimation;
    }

    @Override
    public SlotAnimationSettings getSlotAnimation() {
        return this.slotAnimation;
    }

    @Override
    public void setSlotAnimation(SlotAnimationSettings slotAnimation) {
        this.slotAnimation = slotAnimation;
    }

    @Override
    public SlotAnimationSettings getCloseAnimation() {
        return this.closeAnimation;
    }

    @Override
    public void setCloseAnimation(SlotAnimationSettings closeAnimation) {
        this.closeAnimation = closeAnimation;
    }

    @Override
    public void setTargetPlayerNamePlaceholder(String targetPlaceholder) {
        this.targetPlayerName = TextService.text(targetPlaceholder);
    }

    @Override
    public List<Action> getOpenActions() {
        return this.openActions;
    }

    @Override
    public void setOpenActions(List<Action> openActions) {
        this.openActions = openActions;
    }

    @Override
    public List<Action> getCloseActions() {
        return this.closeActions;
    }

    @Override
    public void setCloseActions(List<Action> closeActions) {
        this.closeActions = closeActions;
    }

    @Override
    public ClearInvType getClearInvType() {
        return this.clearInvType;
    }

    @Override
    public boolean isClickLimiterEnabled() {
        return this.isClickLimiterEnabled;
    }

    @Override
    public @Nullable InventoryReplacement getInventoryReplacement() {
        return this.inventoryReplacement;
    }

    @Override
    public void setInventoryReplacement(InventoryReplacement inventoryReplacement) {
        this.inventoryReplacement = inventoryReplacement;
    }

    @Override
    public void setClickLimiterEnabled(boolean enabled) {
        this.isClickLimiterEnabled = enabled;
    }

    @Override
    public void setClearInvType(ClearInvType clearInvType) {
        this.clearInvType = clearInvType;
    }

    @Override
    public void serialize(@NotNull ConfigurationSection section) {
        section.set("name", this.name);
        if (this.translatedNames != null && !this.translatedNames.isEmpty()) {
            List<Map<String, Object>> names = new ArrayList<>(this.translatedNames.size());
            this.translatedNames.forEach((locale, name) -> {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("locale", locale);
                entry.put("name", name);
                names.add(entry);
            });
            section.set("translated-name", names);
        }
        if (this.type != InventoryType.CHEST) section.set("type", this.type.name());
        else section.set("size", this.size);

        if (this.updateInterval != 1000) section.set("update-interval", this.updateInterval);
        if (this.clearInventory) section.set("clear-inventory", true);
        if (this.clearInvType != ClearInvType.DEFAULT) section.set("clear-inventory-type", this.clearInvType.name());
        if (this.shouldCancelItemPickup()) section.set("cancel-item-pickup", true);
        if (!"%player_name%".equals(TextService.source(this.targetPlayerName))) {
            section.set("target-player-name-placeholder", TextService.source(this.targetPlayerName));
        }
        if (!this.isClickLimiterEnabled) section.set("click-limiter-enabled", false);

        if (!this.getPatterns().isEmpty()) {
            List<String> patternNames = new ArrayList<>(this.getPatterns().size());
            this.getPatterns().forEach(pattern -> patternNames.add(pattern.name()));
            section.set("patterns", patternNames);
        }

        if (this.fillItemStack != null) this.fillItemStack.serialize(section.createSection("fill-item"));
        if (this.openWithItem != null) this.openWithItem.serialize(section.createSection("open-with-item"));
        if (this.titleAnimation != null) this.titleAnimation.serialize(section.createSection("title-animation"));
        if (this.inventoryReplacement != null) this.inventoryReplacement.serialize(section.createSection("inventory-replacement"));
        if (this.openRequirement != null) this.openRequirement.serialize(section.createSection("open-requirement"));
        if (!this.getOpenActions().isEmpty()) section.set("open-actions", Permissible.serializeActions(this.getOpenActions()));
        if (!this.getCloseActions().isEmpty()) section.set("close-actions", Permissible.serializeActions(this.getCloseActions()));

        ConfigurationSection itemsSection = section.createSection("items");
        int index = 0;
        for (Button button : this.buttons) {
            String key = button.getName() == null || itemsSection.contains(button.getName()) ? "button-" + index : button.getName();
            button.serialize(itemsSection.createSection(key), this.size);
            index++;
        }

        MenuService inventoryManager = Bukkit.getServicesManager().load(MenuService.class);
        if (inventoryManager == null) return;
        for (MenuOptionType type : inventoryManager.getRegistries().registry(Registries.INVENTORY_OPTION)) {
            MenuOption option = type.create();
            if (option != null) option.serialize(this, section);
        }
    }
}
