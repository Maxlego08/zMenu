package fr.maxlego08.menu.inventory.zinv;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionResult;
import fr.maxlego08.menu.api.animation.slot.settings.SlotAnimationSettings;
import fr.maxlego08.menu.api.animation.title.TitleAnimation;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.button.PaginateButton;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.menu.MenuAttribute;
import fr.maxlego08.menu.api.menu.MenuOption;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.menu.engine.InventoryResult;
import fr.maxlego08.menu.api.menu.option.ClearInvType;
import fr.maxlego08.menu.api.menu.option.InventoryReplacement;
import fr.maxlego08.menu.api.menu.option.OpenWithItem;
import fr.maxlego08.menu.api.menu.pattern.Pattern;
import fr.maxlego08.menu.api.menu.saved.InventoriesPlayer;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.type.FillItem;
import fr.maxlego08.menu.api.menu.type.MenuType;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.requirement.ConditionalName;
import fr.maxlego08.menu.api.requirement.Permissible;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.common.utils.ZUtils;
import fr.maxlego08.menu.inventory.inventories.InventoryDefault;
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
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * zMenu's chest-like menu: every value is set by its {@link ZContainerMenuBuilder} and never changes. The compiled
 * names are a cache filled on first use.
 */
public class ZContainerMenu extends ZUtils implements ContainerMenu {

    private static final int PLAYER_INVENTORY_SIZE = 36;

    private final MenuType menuType;
    private final Plugin plugin;
    private final Key key;
    private final String name;
    private final String fileName;
    private final int size;
    private final File file;
    private final List<Button> buttons;
    private final List<Pattern> patterns;
    private final Map<String, String> translatedNames;
    private final List<ConditionalName> conditionalNames;
    private final FillItem fillItem;
    private final int updateInterval;
    private final boolean clearInventory;
    private final ClearInvType clearInvType;
    private final boolean cancelItemPickup;
    private final boolean clickLimiter;
    private final TextTemplate targetPlayerName;
    private final Requirement openRequirement;
    private final OpenWithItem openWithItem;
    private final List<Action> openActions;
    private final List<Action> closeActions;
    private final InventoryReplacement replacement;
    private final TitleAnimation titleAnimation;
    private final SlotAnimationSettings openAnimation;
    private final SlotAnimationSettings closeAnimation;
    private final Map<MenuAttribute<?>, Object> attributes;
    private final transient Map<String, Template> nameTemplates = new ConcurrentHashMap<>();

    protected ZContainerMenu(@NotNull ZContainerMenuBuilder builder) {
        this.menuType = builder.menuType();
        this.plugin = builder.owner();
        this.fileName = builder.fileName();
        this.key = builder.key();
        this.name = builder.name();
        this.size = builder.size();
        this.file = builder.file();
        this.buttons = List.copyOf(builder.buttons());
        this.patterns = List.copyOf(builder.patterns());
        this.translatedNames = Map.copyOf(builder.translatedNames());
        this.conditionalNames = List.copyOf(builder.conditionalNames());
        this.fillItem = builder.fillItem();
        this.updateInterval = builder.updateInterval();
        this.clearInventory = builder.clearInventory();
        this.clearInvType = builder.clearInvType();
        this.cancelItemPickup = builder.cancelItemPickup();
        this.clickLimiter = builder.clickLimiter();
        this.targetPlayerName = TextService.text(builder.targetPlayerNamePlaceholder());
        this.openRequirement = builder.openRequirement();
        this.openWithItem = builder.openWithItem();
        this.openActions = List.copyOf(builder.openActions());
        this.closeActions = List.copyOf(builder.closeActions());
        this.replacement = builder.replacement();
        this.titleAnimation = builder.titleAnimation();
        this.openAnimation = builder.openAnimation();
        this.closeAnimation = builder.closeAnimation();
        this.attributes = Map.copyOf(builder.attributes());
    }

    @Override
    public @NotNull ContainerMenu.Builder toBuilder() {
        ZContainerMenuBuilder builder = new ZContainerMenuBuilder(this.menuType, this.plugin, this.fileName)
                .key(this.key)
                .name(this.name)
                .translatedNames(this.translatedNames)
                .size(this.size)
                .file(this.file)
                .buttons(this.buttons)
                .patterns(this.patterns)
                .fillItem(this.fillItem)
                .updateInterval(this.updateInterval)
                .clearInventory(this.clearInventory)
                .clearInvType(this.clearInvType)
                .cancelItemPickup(this.cancelItemPickup)
                .clickLimiter(this.clickLimiter)
                .targetPlayerNamePlaceholder(this.getTargetPlayerNamePlaceholder())
                .openRequirement(this.openRequirement)
                .openWithItem(this.openWithItem)
                .openActions(this.openActions)
                .closeActions(this.closeActions)
                .replacement(this.replacement)
                .titleAnimation(this.titleAnimation)
                .openAnimation(this.openAnimation)
                .closeAnimation(this.closeAnimation);
        this.conditionalNames.forEach(builder::conditionalName);
        builder.putAttributes(this.attributes);
        return builder;
    }

    @Override
    public @NotNull MenuType menuType() {
        return this.menuType;
    }

    @Override
    public @NotNull Key key() {
        return this.key;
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
    public String getName(@NotNull Player player, InventoryEngine inventoryEngine, Placeholders placeholders) {
        ConditionalName selected = null;
        for (ConditionalName conditionalName : this.conditionalNames) {
            if ((selected == null || conditionalName.priority() > selected.priority()) && conditionalName.hasPermission(player, null, inventoryEngine, placeholders)) {
                selected = conditionalName;
            }
        }
        if (selected != null) return selected.name();

        String locale = this.findPlayerLocale(player);
        return locale == null ? this.name : this.translatedNames.getOrDefault(locale, this.name);
    }

    @Override
    public @NotNull Template getNameTemplate(@NotNull Player player, InventoryEngine inventoryEngine, Placeholders placeholders) {
        return this.nameTemplates.computeIfAbsent(this.getName(player, inventoryEngine, placeholders), name -> TextService.get().flow().compile(name));
    }

    @Override
    public @NotNull InventoryType getType() {
        return this.menuType.inventoryType();
    }

    @Override
    public String getFileName() {
        return this.fileName;
    }

    @Override
    public Plugin getPlugin() {
        return this.plugin;
    }

    @Override
    public File getFile() {
        return this.file;
    }

    @Override
    public @NotNull Collection<Button> getButtons() {
        return this.buttons;
    }

    @Override
    public @NotNull <T extends Button> List<T> getButtons(@NotNull Class<T> type) {
        List<T> filtered = new ArrayList<>();
        for (Button button : this.buttons) {
            if (type.isInstance(button)) filtered.add(type.cast(button));
        }
        return filtered;
    }

    @Override
    public @NotNull Collection<Pattern> getPatterns() {
        return this.patterns;
    }

    @Override
    public int maxPage(@NotNull Player player) {
        int maxPage = 1;
        PaginateButton largest = null;
        int largestSize = Integer.MIN_VALUE;
        for (Button button : this.allButtons()) {
            int pageSize = button.isPlayerInventory() ? PLAYER_INVENTORY_SIZE : this.size;
            maxPage = Math.max(maxPage, button.getSlot() / pageSize + 1);
            if (button instanceof PaginateButton paginateButton) {
                int paginationSize = paginateButton.getPaginationSize(player);
                if (largest == null || paginationSize > largestSize) {
                    largest = paginateButton;
                    largestSize = paginationSize;
                }
            }
        }
        if (largest != null && !largest.getSlots().isEmpty()) {
            maxPage = Math.max(maxPage, (int) Math.ceil((double) largestSize / largest.getSlots().size()));
        }
        return maxPage;
    }

    @Override
    public @NotNull List<Button> buttonsOn(int page) {
        return this.onPage(this.buttons, page);
    }

    @Override
    public @NotNull List<Button> patternButtonsOn(@NotNull Pattern pattern, int page) {
        if (!pattern.enableMultiPage()) return new ArrayList<>(pattern.buttons());
        return this.onPage(pattern.buttons(), page);
    }

    private List<Button> onPage(Collection<Button> buttons, int page) {
        List<Button> sorted = new ArrayList<>();
        for (Button button : buttons) {
            int pageSize = button.isPlayerInventory() ? PLAYER_INVENTORY_SIZE : this.size;
            int slot = button.getRealSlot(pageSize, page);
            if (slot >= 0 && slot < pageSize) sorted.add(button);
        }
        return sorted;
    }

    private List<Button> allButtons() {
        List<Button> all = new ArrayList<>(this.buttons);
        this.patterns.forEach(pattern -> all.addAll(pattern.buttons()));
        return all;
    }

    @Override
    public @Nullable FillItem fillItem() {
        return this.fillItem;
    }

    @Override
    public int getUpdateInterval() {
        return this.updateInterval;
    }

    @Override
    public @Nullable OpenWithItem getOpenWithItem() {
        return this.openWithItem;
    }

    @Override
    public boolean clearInventory() {
        return this.clearInventory;
    }

    @Override
    public @NotNull ClearInvType getClearInvType() {
        return this.clearInvType;
    }

    @Override
    public boolean shouldCancelItemPickup() {
        return this.cancelItemPickup;
    }

    @Override
    public boolean isClickLimiterEnabled() {
        return this.clickLimiter;
    }

    @Override
    public @Nullable TitleAnimation getTitleAnimation() {
        return this.titleAnimation;
    }

    @Override
    public @Nullable SlotAnimationSettings getSlotAnimation() {
        return this.openAnimation;
    }

    @Override
    public @Nullable SlotAnimationSettings getCloseAnimation() {
        return this.closeAnimation;
    }

    @Override
    public Requirement getOpenRequirement() {
        return this.openRequirement;
    }

    @Override
    public Map<String, String> getTranslatedNames() {
        return this.translatedNames;
    }

    @Override
    public List<ConditionalName> getConditionalNames() {
        return this.conditionalNames;
    }

    @Override
    public String getTargetPlayerNamePlaceholder() {
        return TextService.source(this.targetPlayerName);
    }

    @Override
    public @Nullable TextTemplate getTargetPlayerNameTemplate() {
        return this.targetPlayerName;
    }

    @Override
    public List<Action> getOpenActions() {
        return this.openActions;
    }

    @Override
    public List<Action> getCloseActions() {
        return this.closeActions;
    }

    @Override
    public @Nullable InventoryReplacement getInventoryReplacement() {
        return this.replacement;
    }

    @Override
    public <T> @NotNull Optional<T> attribute(@NotNull MenuAttribute<T> attribute) {
        Object value = this.attributes.get(attribute);
        return value == null ? Optional.empty() : Optional.of(attribute.cast(value));
    }

    @Override
    public @NotNull InventoryResult openInventory(@NotNull Player player, @NotNull InventoryEngine view) {
        if (this.openRequirement != null && !this.openRequirement.execute(player, null, view, new Placeholders())) {
            return InventoryResult.PERMISSION;
        }

        InventoriesPlayer inventoriesPlayer = view.getPlugin().getInventoriesPlayer();
        InventoryHolder holder = player.getOpenInventory().getTopInventory() == null ? null : player.getOpenInventory().getTopInventory().getHolder();

        if (holder instanceof InventoryDefault previous) {
            this.clearPlayerInventoryButtons(player, previous);
            if (previous.getMenuInventory() instanceof ContainerMenu previousMenu && previousMenu.clearInventory() && !this.clearInventory) {
                inventoriesPlayer.giveInventory(player);
            } else if (this.clearInventory) {
                if (this.clearInvType == ClearInvType.DEFAULT) inventoriesPlayer.storeInventory(player);
                else inventoriesPlayer.storeInventoryTemporaryOrClear(player);
            }
        } else if (this.clearInventory) {
            if (this.clearInvType == ClearInvType.DEFAULT) inventoriesPlayer.storeInventory(player);
            else inventoriesPlayer.storeInventoryTemporary(player);
        }

        this.runActions(this.openActions, player, view, action -> true);
        return InventoryResult.SUCCESS;
    }

    @Override
    public void postOpenInventory(@NotNull Player player, @NotNull InventoryEngine view) {
    }

    @Override
    public void closeInventory(@NotNull Player player, @NotNull InventoryEngine view) {
        MenuPlugin menuPlugin = view.getPlugin();
        menuPlugin.getScheduler().runAtEntityLater(player, task -> {
            InventoryHolder newHolder = player.getOpenInventory().getTopInventory() == null ? null : player.getOpenInventory().getTopInventory().getHolder();
            boolean switched = newHolder instanceof InventoryDefault;
            if (!switched) {
                List<ItemStack> sessionItems = this.clearInventory && this.clearInvType != ClearInvType.PACKET_EVENT ? this.collectSessionItems(player, view) : Collections.emptyList();
                this.clearPlayerInventoryButtons(player, view);
                if (this.clearInventory) {
                    this.clearInvType.getOnInventoryClose().accept(menuPlugin.getInventoriesPlayer(), player);
                    this.restoreSessionItems(player, sessionItems);
                }
            }
            this.runActions(this.closeActions, player, view, action -> !switched || !Configuration.skipCloseActionsOnInventorySwitch.contains(action.getType()));
        }, 1);
    }

    private void runActions(List<Action> actions, Player player, InventoryEngine view, java.util.function.Predicate<Action> filter) {
        Placeholders placeholders = new Placeholders();
        for (Action action : actions) {
            if (filter.test(action) && action.preExecuteChain(player, null, view, placeholders) == ActionResult.STOP) break;
        }
    }

    private void clearPlayerInventoryButtons(Player player, InventoryEngine view) {
        for (Button button : view.getButtons()) {
            if (!button.isPlayerInventory()) continue;
            for (int slot : button.getSlots()) {
                if (slot >= 0 && slot < PLAYER_INVENTORY_SIZE) this.clearInvType.getOnButtonClear().accept(player, slot);
            }
        }
    }

    private List<ItemStack> collectSessionItems(Player player, InventoryEngine view) {
        Set<Integer> buttonSlots = new HashSet<>(view.getPlayerInventoryItems().keySet());
        for (Button button : view.getButtons()) {
            if (button.isPlayerInventory()) buttonSlots.addAll(button.getSlots());
        }

        List<ItemStack> sessionItems = new ArrayList<>();
        var playerInventory = player.getInventory();
        int storageSize = Math.min(playerInventory.getSize(), PLAYER_INVENTORY_SIZE);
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
    public void serialize(@NotNull ConfigurationSection section) {
        section.set("name", this.name);
        if (!this.translatedNames.isEmpty()) {
            List<Map<String, Object>> names = new ArrayList<>(this.translatedNames.size());
            this.translatedNames.forEach((locale, name) -> {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("locale", locale);
                entry.put("name", name);
                names.add(entry);
            });
            section.set("translated-name", names);
        }
        if (this.getType() != InventoryType.CHEST) section.set("type", this.getType().name());
        else section.set("size", this.size);
        if (!this.menuType.key().equals(ZMenuType.defaultKey(this.getType()))) section.set("menu-type", this.menuType.key().asString());

        if (this.updateInterval != 1000) section.set("update-interval", this.updateInterval);
        if (this.clearInventory) section.set("clear-inventory", true);
        if (this.clearInvType != ClearInvType.DEFAULT) section.set("clear-inventory-type", this.clearInvType.name());
        if (this.cancelItemPickup) section.set("cancel-item-pickup", true);
        if (!"%player_name%".equals(this.getTargetPlayerNamePlaceholder())) {
            section.set("target-player-name-placeholder", this.getTargetPlayerNamePlaceholder());
        }
        if (!this.clickLimiter) section.set("click-limiter-enabled", false);

        if (!this.patterns.isEmpty()) {
            section.set("patterns", this.patterns.stream().map(Pattern::name).toList());
        }

        if (this.fillItem != null) this.fillItem.serialize(section.createSection("fill-item"));
        if (this.openWithItem != null) this.openWithItem.serialize(section.createSection("open-with-item"));
        if (this.titleAnimation != null) this.titleAnimation.serialize(section.createSection("title-animation"));
        if (this.replacement != null) this.replacement.serialize(section.createSection("inventory-replacement"));
        if (this.openRequirement != null) this.openRequirement.serialize(section.createSection("open-requirement"));
        if (!this.openActions.isEmpty()) section.set("open-actions", Permissible.serializeActions(this.openActions));
        if (!this.closeActions.isEmpty()) section.set("close-actions", Permissible.serializeActions(this.closeActions));

        ConfigurationSection itemsSection = section.createSection("items");
        int index = 0;
        for (Button button : this.buttons) {
            String buttonKey = button.getName() == null || itemsSection.contains(button.getName()) ? "button-" + index : button.getName();
            button.serialize(itemsSection.createSection(buttonKey), this.size);
            index++;
        }

        MenuService menuService = Bukkit.getServicesManager().load(MenuService.class);
        if (menuService == null) return;
        for (MenuOption option : menuService.getRegistries().registry(Registries.MENU_OPTION)) {
            option.serialize(this, section);
        }
    }
}
