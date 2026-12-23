package fr.maxlego08.menu.inventory.zinv;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.animation.slot.settings.SlotAnimationSettings;
import fr.maxlego08.menu.api.animation.title.TitleAnimation;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.MenuAttribute;
import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import fr.maxlego08.menu.api.menu.option.InventoryReplacement;
import fr.maxlego08.menu.api.menu.option.MenuSettings;
import fr.maxlego08.menu.api.menu.option.OpenWithItem;
import fr.maxlego08.menu.api.menu.pattern.Pattern;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.type.FillItem;
import fr.maxlego08.menu.api.menu.type.MenuType;
import fr.maxlego08.menu.api.requirement.ConditionalName;
import fr.maxlego08.menu.api.requirement.Requirement;
import net.kyori.adventure.key.Key;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Builds zMenu's chest-like menus. The defaults are the ones of a menu file without the key.
 */
public class ZContainerMenuBuilder implements ContainerMenu.Builder {

    private final MenuType menuType;
    private final Plugin owner;
    private final String fileName;
    private Key key;
    private String name = "";
    private Map<String, String> translatedNames = Map.of();
    private final List<ConditionalName> conditionalNames = new ArrayList<>();
    private boolean centerName;
    private boolean preventClose;
    private int size;
    private File file;
    private List<Button> buttons = List.of();
    private List<Pattern> patterns = List.of();
    private FillItem fillItem;
    private int updateInterval = 1000;
    private boolean clearInventory;
    private ClearInventoryMode clearInventoryMode = ClearInventoryMode.DEFAULT;
    private boolean cancelItemPickup;
    private MenuSettings settings = MenuSettings.EMPTY;
    private String targetPlayerNamePlaceholder = "%player_name%";
    private Requirement openRequirement;
    private OpenWithItem openWithItem;
    private List<Action> openActions = List.of();
    private List<Action> closeActions = List.of();
    private InventoryReplacement replacement;
    private TitleAnimation titleAnimation;
    private SlotAnimationSettings openAnimation;
    private SlotAnimationSettings closeAnimation;
    private final Map<MenuAttribute<?>, Object> attributes = new HashMap<>();
    private boolean built;

    public ZContainerMenuBuilder(@NotNull MenuType menuType, @NotNull Plugin owner, @NotNull String fileName) {
        this.menuType = Objects.requireNonNull(menuType, "menuType");
        this.owner = Objects.requireNonNull(owner, "owner");
        this.fileName = Objects.requireNonNull(fileName, "fileName");
        this.key = ZMenuKeys.fileKey(owner.getName(), fileName);
        InventoryType type = menuType.inventoryType();
        this.size = type == InventoryType.CHEST ? 54 : type.getDefaultSize();
    }

    @Override
    public @NotNull MenuType menuType() {
        return this.menuType;
    }

    public @NotNull Plugin owner() {
        return this.owner;
    }

    public @NotNull String fileName() {
        return this.fileName;
    }

    public @NotNull Key key() {
        return this.key;
    }

    @Override
    public @NotNull ZContainerMenuBuilder key(@NotNull Key key) {
        this.key = Objects.requireNonNull(key, "key");
        return this;
    }

    public @NotNull String name() {
        return this.name;
    }

    @Override
    public @NotNull ZContainerMenuBuilder name(@NotNull String name) {
        this.name = Objects.requireNonNull(name, "name");
        return this;
    }

    public @NotNull Map<String, String> translatedNames() {
        return this.translatedNames;
    }

    @Override
    public @NotNull ZContainerMenuBuilder translatedNames(@NotNull Map<String, String> translatedNames) {
        this.translatedNames = Map.copyOf(translatedNames);
        return this;
    }

    public @NotNull List<ConditionalName> conditionalNames() {
        return this.conditionalNames;
    }

    @Override
    public @NotNull ZContainerMenuBuilder conditionalName(@NotNull ConditionalName conditionalName) {
        this.conditionalNames.add(Objects.requireNonNull(conditionalName, "conditionalName"));
        return this;
    }

    public boolean centerName() {
        return this.centerName;
    }

    @Override
    public @NotNull ZContainerMenuBuilder centerName(boolean centerName) {
        this.centerName = centerName;
        return this;
    }

    public boolean preventClose() {
        return this.preventClose;
    }

    @Override
    public @NotNull ZContainerMenuBuilder preventClose(boolean preventClose) {
        this.preventClose = preventClose;
        return this;
    }

    @Override
    public int size() {
        return this.size;
    }

    @Override
    public @NotNull ZContainerMenuBuilder size(int size) {
        this.size = size;
        return this;
    }

    public @Nullable File file() {
        return this.file;
    }

    @Override
    public @NotNull ZContainerMenuBuilder file(@Nullable File file) {
        this.file = file;
        return this;
    }

    @Override
    public @NotNull List<Button> buttons() {
        return this.buttons;
    }

    @Override
    public @NotNull ZContainerMenuBuilder buttons(@NotNull List<Button> buttons) {
        this.buttons = List.copyOf(buttons);
        return this;
    }

    public @NotNull List<Pattern> patterns() {
        return this.patterns;
    }

    @Override
    public @NotNull ZContainerMenuBuilder patterns(@NotNull List<Pattern> patterns) {
        this.patterns = List.copyOf(patterns);
        return this;
    }

    public @Nullable FillItem fillItem() {
        return this.fillItem;
    }

    @Override
    public @NotNull ZContainerMenuBuilder fillItem(@Nullable FillItem fillItem) {
        this.fillItem = fillItem;
        return this;
    }

    public int updateInterval() {
        return this.updateInterval;
    }

    @Override
    public @NotNull ZContainerMenuBuilder updateInterval(int updateInterval) {
        this.updateInterval = updateInterval;
        return this;
    }

    public boolean clearInventory() {
        return this.clearInventory;
    }

    @Override
    public @NotNull ZContainerMenuBuilder clearInventory(boolean clearInventory) {
        this.clearInventory = clearInventory;
        return this;
    }

    public @NotNull ClearInventoryMode clearInventoryMode() {
        return this.clearInventoryMode;
    }

    @Override
    public @NotNull ZContainerMenuBuilder clearInventoryMode(@NotNull ClearInventoryMode clearInventoryMode) {
        this.clearInventoryMode = Objects.requireNonNull(clearInventoryMode, "clearInventoryMode");
        return this;
    }

    public boolean cancelItemPickup() {
        return this.cancelItemPickup;
    }

    @Override
    public @NotNull ZContainerMenuBuilder cancelItemPickup(boolean cancelItemPickup) {
        this.cancelItemPickup = cancelItemPickup;
        return this;
    }

    public @NotNull MenuSettings settings() {
        return this.settings;
    }

    @Override
    public @NotNull ZContainerMenuBuilder settings(@NotNull MenuSettings settings) {
        this.settings = Objects.requireNonNull(settings, "settings");
        return this;
    }

    public @NotNull String targetPlayerNamePlaceholder() {
        return this.targetPlayerNamePlaceholder;
    }

    @Override
    public @NotNull ZContainerMenuBuilder targetPlayerNamePlaceholder(@NotNull String placeholder) {
        this.targetPlayerNamePlaceholder = Objects.requireNonNull(placeholder, "placeholder");
        return this;
    }

    public @Nullable Requirement openRequirement() {
        return this.openRequirement;
    }

    @Override
    public @NotNull ZContainerMenuBuilder openRequirement(@Nullable Requirement requirement) {
        this.openRequirement = requirement;
        return this;
    }

    public @Nullable OpenWithItem openWithItem() {
        return this.openWithItem;
    }

    @Override
    public @NotNull ZContainerMenuBuilder openWithItem(@Nullable OpenWithItem openWithItem) {
        this.openWithItem = openWithItem;
        return this;
    }

    public @NotNull List<Action> openActions() {
        return this.openActions;
    }

    @Override
    public @NotNull ZContainerMenuBuilder openActions(@NotNull List<Action> actions) {
        this.openActions = List.copyOf(actions);
        return this;
    }

    public @NotNull List<Action> closeActions() {
        return this.closeActions;
    }

    @Override
    public @NotNull ZContainerMenuBuilder closeActions(@NotNull List<Action> actions) {
        this.closeActions = List.copyOf(actions);
        return this;
    }

    public @Nullable InventoryReplacement replacement() {
        return this.replacement;
    }

    @Override
    public @NotNull ZContainerMenuBuilder replacement(@Nullable InventoryReplacement replacement) {
        this.replacement = replacement;
        return this;
    }

    public @Nullable TitleAnimation titleAnimation() {
        return this.titleAnimation;
    }

    @Override
    public @NotNull ZContainerMenuBuilder titleAnimation(@Nullable TitleAnimation titleAnimation) {
        this.titleAnimation = titleAnimation;
        return this;
    }

    public @Nullable SlotAnimationSettings openAnimation() {
        return this.openAnimation;
    }

    @Override
    public @NotNull ZContainerMenuBuilder openAnimation(@Nullable SlotAnimationSettings animation) {
        this.openAnimation = animation;
        return this;
    }

    public @Nullable SlotAnimationSettings closeAnimation() {
        return this.closeAnimation;
    }

    @Override
    public @NotNull ZContainerMenuBuilder closeAnimation(@Nullable SlotAnimationSettings animation) {
        this.closeAnimation = animation;
        return this;
    }

    public @NotNull Map<MenuAttribute<?>, Object> attributes() {
        return this.attributes;
    }

    @Override
    public <T> @NotNull ZContainerMenuBuilder attribute(@NotNull MenuAttribute<T> attribute, @NotNull T value) {
        this.attributes.put(attribute, attribute.cast(value));
        return this;
    }

    void putAttributes(@NotNull Map<MenuAttribute<?>, Object> attributes) {
        this.attributes.putAll(attributes);
    }

    @Override
    public @NotNull ContainerMenu build() {
        if (this.built) throw new IllegalStateException("this builder already built its menu");
        this.built = true;
        return switch (this.menuType.inventoryType()) {
            case CHEST -> new ZChestMenu(this);
            case ANVIL -> new ZAnvilMenu(this);
            default -> new ZContainerMenu(this);
        };
    }
}
