package fr.maxlego08.menu.inventory.zinv;

import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.animation.slot.settings.SlotAnimationSettings;
import fr.maxlego08.menu.api.animation.title.TitleAnimation;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.button.PaginateButton;
import fr.maxlego08.menu.api.configuration.ZMenuSettings;
import fr.maxlego08.menu.api.menu.MenuAttribute;
import fr.maxlego08.menu.api.menu.MenuOption;
import fr.maxlego08.menu.api.menu.MenuService;
import fr.maxlego08.menu.api.menu.view.CloseReason;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.menu.view.InventoryResult;
import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import fr.maxlego08.menu.api.menu.option.InventoryReplacement;
import fr.maxlego08.menu.api.menu.option.MenuSettings;
import fr.maxlego08.menu.api.item.click.ClickItem;
import fr.maxlego08.menu.api.menu.pattern.Pattern;
import fr.maxlego08.menu.api.menu.saved.ClearedInventoryService;
import fr.maxlego08.menu.api.menu.saved.LeaveReason;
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
import fr.maxlego08.menu.settings.MenuSettingsSupport;
import fr.maxlego08.menu.view.ContainerMenuView;
import fr.maxlego08.menu.view.ShownMenus;
import fr.robie.minimessageflow.Template;
import fr.robie.minimessageflow.TextTemplate;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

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
    private final boolean centerName;
    private final boolean preventClose;
    private final FillItem fillItem;
    private final int updateInterval;
    private final boolean clearInventory;
    private final ClearInventoryMode clearInventoryMode;
    private final boolean cancelItemPickup;
    private final MenuSettings settings;
    private final MenuSettings effectiveSettings;
    private final TextTemplate targetPlayerName;
    private final Requirement openRequirement;
    private final ClickItem openItem;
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
        this.centerName = builder.centerName();
        this.preventClose = builder.preventClose();
        this.fillItem = builder.fillItem();
        this.updateInterval = builder.updateInterval();
        this.clearInventory = builder.clearInventory();
        this.clearInventoryMode = builder.clearInventoryMode();
        this.cancelItemPickup = builder.cancelItemPickup();
        this.settings = builder.settings();
        this.effectiveSettings = ContainerMenu.super.getEffectiveSettings();
        this.targetPlayerName = TextService.text(builder.targetPlayerNamePlaceholder());
        this.openRequirement = builder.openRequirement();
        this.openItem = builder.openItem();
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
                .centerName(this.centerName)
                .preventClose(this.preventClose)
                .size(this.size)
                .file(this.file)
                .buttons(this.buttons)
                .patterns(this.patterns)
                .fillItem(this.fillItem)
                .updateInterval(this.updateInterval)
                .clearInventory(this.clearInventory)
                .clearInventoryMode(this.clearInventoryMode)
                .cancelItemPickup(this.cancelItemPickup)
                .settings(this.settings)
                .targetPlayerNamePlaceholder(this.getTargetPlayerNamePlaceholder())
                .openRequirement(this.openRequirement)
                .openItem(this.openItem)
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
    public String getName(@NotNull MenuContext context) {
        ConditionalName selected = null;
        for (ConditionalName conditionalName : this.conditionalNames) {
            if ((selected == null || conditionalName.priority() > selected.priority()) && conditionalName.hasPermission(context)) {
                selected = conditionalName;
            }
        }
        if (selected != null) return selected.name();

        String locale = this.findPlayerLocale(context.player());
        return locale == null ? this.name : this.translatedNames.getOrDefault(locale, this.name);
    }

    @Override
    public @NotNull Template getNameTemplate(@NotNull MenuContext context) {
        return this.nameTemplates.computeIfAbsent(this.getName(context), name -> TextService.get().flow().compile(name));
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
        for (Button button : this.allButtons()) {
            maxPage = Math.max(maxPage, button.isPlayerInventory() ? pageOf(button) : button.getSlot() / this.size + 1);
            if (button instanceof PaginateButton paginateButton && !paginateButton.getSlots().isEmpty()) {
                int paginationSize = paginateButton.getPaginationSize(player);
                maxPage = Math.max(maxPage, (int) Math.ceil((double) paginationSize / paginateButton.getSlots().size()));
            }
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

    /**
     * The buttons shown on a page. Every slot is moved by the size of the menu per page, as the button loader wrote it;
     * a button in the player inventory, whose 36 slots are more than a small menu has, is on its own page only.
     */
    private List<Button> onPage(Collection<Button> buttons, int page) {
        List<Button> sorted = new ArrayList<>();
        for (Button button : buttons) {
            int pageSize = button.isPlayerInventory() ? PLAYER_INVENTORY_SIZE : this.size;
            if (button.isPlayerInventory() && !button.isPermanent() && pageOf(button) != page) continue;
            int slot = button.getRealSlot(this.size, page);
            if (slot >= 0 && slot < pageSize) sorted.add(button);
        }
        return sorted;
    }

    private static int pageOf(Button button) {
        return Math.max(1, button.getPage());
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
    public @Nullable ClickItem openItem() {
        return this.openItem;
    }

    @Override
    public boolean clearInventory() {
        return this.clearInventory;
    }

    @Override
    public @NotNull ClearInventoryMode getClearInventoryMode() {
        return this.clearInventoryMode;
    }

    @Override
    public boolean shouldCancelItemPickup() {
        return this.cancelItemPickup;
    }

    @Override
    public @NotNull MenuSettings getSettings() {
        return this.settings;
    }

    @Override
    public @NotNull MenuSettings getEffectiveSettings() {
        return this.effectiveSettings;
    }

    @Override
    public boolean isCenterName() {
        return this.centerName;
    }

    @Override
    public boolean isPreventClose() {
        return this.preventClose;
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
    public @NotNull InventoryResult openInventory(@NotNull Player player, @NotNull MenuView view) {
        if (this.openRequirement != null && !this.openRequirement.execute(MenuContext.of(view, player, null, new Placeholders(), MenuTrigger.OPEN))) {
            return InventoryResult.PERMISSION;
        }
        if (view instanceof ContainerMenuView containerView && !containerView.takeUse()) return InventoryResult.CLOSE;

        ClearedInventoryService clearedInventories = view.getPlugin().getClearedInventoryService();
        MenuView previous = ShownMenus.of(player);
        if (previous != null) {
            hidePlayerInventoryButtons(player, previous);
        }
        if (this.clearInventory) {
            clearedInventories.enter(player, this.clearInventoryMode);
        } else {
            clearedInventories.leave(player, LeaveReason.SWITCH);
        }

        this.runActions(this.openActions, MenuContext.of(view, player, null, new Placeholders(), MenuTrigger.OPEN), action -> true);
        return InventoryResult.SUCCESS;
    }

    @Override
    public void postOpenInventory(@NotNull Player player, @NotNull MenuView view) {
    }

    @Override
    public void closeInventory(@NotNull Player player, @NotNull MenuView view, @NotNull CloseReason reason) {
        if (reason == CloseReason.OPEN_FAILED) return;
        if (reason == CloseReason.CLOSED) {
            hidePlayerInventoryButtons(player, view);
            view.getPlugin().getClearedInventoryService().leave(player, LeaveReason.CLOSED);
        }
        boolean switched = reason == CloseReason.SWITCH;
        this.runActions(this.closeActions, MenuContext.of(view, player, null, new Placeholders(), MenuTrigger.CLOSE), action -> !switched || !view.setting(ZMenuSettings.SKIP_CLOSE_ACTIONS).contains(action.getType()));
    }

    private void runActions(List<Action> actions, MenuContext context, Predicate<Action> filter) {
        Action.runAll(actions, context, filter, null);
    }

    /**
     * Shows the player inventory slots of a view's buttons as empty, with the view's own mode, for modes that only show
     * their buttons. Buttons written in the real inventory are removed by the view itself, see
     * {@code BaseMenuView#removePlayerInventoryItems}.
     */
    private static void hidePlayerInventoryButtons(Player player, MenuView view) {
        ClearInventoryMode mode = view.getClearInventoryMode();
        if (mode.storesInventory()) return;
        int menuSize = view.getInventory().getSize();
        for (Button button : view.getButtons()) {
            if (!button.isPlayerInventory()) continue;
            int offset = button.isPermanent() ? 0 : (pageOf(button) - 1) * menuSize;
            for (int configured : button.getSlots()) {
                int slot = configured - offset;
                if (slot >= 0 && slot < PLAYER_INVENTORY_SIZE) mode.clearButtonSlot(player, slot);
            }
        }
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
        if (this.centerName) section.set("center-name", true);
        if (this.getType() != InventoryType.CHEST) section.set("type", this.getType().name());
        else section.set("size", this.size);
        if (!this.menuType.key().equals(ZMenuType.defaultKey(this.getType()))) section.set("menu-type", this.menuType.key().asString());

        if (this.updateInterval != 1000) section.set("update-interval", this.updateInterval);
        if (this.clearInventory) section.set("clear-inventory", true);
        if (this.clearInventoryMode != ClearInventoryMode.DEFAULT) section.set("clear-inventory-type", this.clearInventoryMode.key().asString());
        if (this.cancelItemPickup) section.set("cancel-item-pickup", true);
        if (this.preventClose) section.set("prevent-close", true);
        if (!"%player_name%".equals(this.getTargetPlayerNamePlaceholder())) {
            section.set("target-player-name-placeholder", this.getTargetPlayerNamePlaceholder());
        }
        if (!this.settings.isEmpty()) MenuSettingsSupport.write(this.settings, section.createSection(MenuSettings.SECTION), MenuSettingsSupport.service());

        if (!this.patterns.isEmpty()) {
            section.set("patterns", this.patterns.stream().map(Pattern::name).toList());
        }

        if (this.fillItem != null) this.fillItem.serialize(section.createSection("fill-item"));
        if (this.openItem != null) this.openItem.serialize(section.createSection("open-with-item"));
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
