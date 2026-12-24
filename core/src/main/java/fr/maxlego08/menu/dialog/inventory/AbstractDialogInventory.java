package fr.maxlego08.menu.dialog.inventory;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.dialog.DialogRenderContext;
import fr.maxlego08.menu.api.dialog.DialogType;
import fr.maxlego08.menu.api.dialog.button.BodyButton;
import fr.maxlego08.menu.api.dialog.button.DialogButton;
import fr.maxlego08.menu.api.dialog.button.InputButton;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.dialog.option.DialogFallback;
import fr.maxlego08.menu.api.item.click.ClickItem;
import fr.maxlego08.menu.api.menu.MenuAttribute;
import fr.maxlego08.menu.api.menu.MenuOptionTarget;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.menu.option.InventoryReplacement;
import fr.maxlego08.menu.api.menu.option.MenuSettings;
import fr.maxlego08.menu.api.requirement.ConditionalName;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.itemstack.ZBuildContext;
import fr.robie.minimessageflow.Template;
import fr.robie.minimessageflow.TextTemplate;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import net.kyori.adventure.key.Key;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public abstract class AbstractDialogInventory implements DialogInventory, MenuOptionTarget {

    protected final MenuPlugin menuPlugin;
    private final String fileName;
    private File file;
    private InventoryReplacement inventoryReplacement;
    private DialogFallback fallbackInventory;

    private final Template name;
    private final TextTemplate nameText;
    private final Template externalTitle;
    private boolean canCloseWithEscape = true;
    private boolean pause = false;
    private ResolvableEnum<DialogBase.DialogAfterAction> afterAction = ResolvableEnum.of(DialogBase.DialogAfterAction.class, DialogBase.DialogAfterAction.CLOSE);
    protected final DialogType dialogType;
    private List<BodyButton> bodyButtons = new ArrayList<>();
    private List<InputButton> inputButtons = new ArrayList<>();

    private final List<ConditionalName> conditionalNames = new ArrayList<>();
    private final Map<MenuAttribute<?>, Object> attributes = new ConcurrentHashMap<>();
    private @Nullable TextTemplate targetPlayerName;
    private Requirement openRequirement;
    private MenuSettings settings = MenuSettings.EMPTY;
    private List<Action> openActions = List.of();
    private List<Action> closeActions = List.of();
    private @Nullable ClickItem openItem;
    private @Nullable Key key;

    /**
     * The key in {@link fr.maxlego08.menu.api.registry.Registries#DIALOG}: set from the dialog's path for a dialog of a
     * sub folder, so two files of the same name in different folders keep different keys.
     */
    @Override
    public @NotNull Key key() {
        return this.key == null ? DialogInventory.super.key() : this.key;
    }

    public void setKey(@Nullable Key key) {
        this.key = key;
    }

    @Override
    public @Nullable ClickItem openItem() {
        return this.openItem;
    }

    public void setOpenItem(@Nullable ClickItem openItem) {
        this.openItem = openItem;
    }

    public AbstractDialogInventory(@NotNull MenuPlugin plugin, @NotNull String name, @NotNull String fileName, @NotNull String externalTitle, DialogType dialogType) {
        this.menuPlugin = plugin;
        this.name = TextService.get().flow().compile(name);
        this.nameText = TextService.get().flow().compileText(name);
        this.fileName = fileName.endsWith(".yml") ? fileName.replace(".yml", "") : fileName;
        this.externalTitle = TextService.get().flow().compile(externalTitle);
        this.dialogType = dialogType;
    }

    @Override
    public String getName() {
        return this.name.source();
    }

    @Override
    public String getName(@NotNull MenuContext context) {
        if (!this.conditionalNames.isEmpty()) {
            Optional<ConditionalName> optional = this.conditionalNames.stream().filter(conditionalName -> conditionalName.hasPermission(context)).max(Comparator.comparingInt(ConditionalName::priority));

            if (optional.isPresent()) {
                ConditionalName conditionalName = optional.get();
                return conditionalName.name();
            }
        }
        return this.nameText.render(context.placeholders().values(), context.player());
    }

    @Override
    public String getFileName() {
        return this.fileName;
    }

    @Override
    public MenuPlugin getPlugin() {
        return this.menuPlugin;
    }

    @Override
    public File getFile() {
        return this.file;
    }

    public void setFile(File file) {
        this.file = file;
    }

    @Override
    public boolean isPause() {
        return this.pause;
    }

    @Override
    public void setPause(boolean pause) {
        this.pause = pause;
    }

    @Override
    public boolean canCloseWithEscape() {
        return this.canCloseWithEscape;
    }

    @Override
    public void setCanCloseWithEscape(boolean canCloseWithEscape) {
        this.canCloseWithEscape = canCloseWithEscape;
    }
    @Override
    public @NonNull String getExternalTitle() {
        return this.externalTitle.source();
    }

    @Override
    public DialogType getDialogType() {
        return this.dialogType;
    }

    @Override
    public List<BodyButton> getBodyButtons() {
        return this.bodyButtons;
    }

    @Override
    public List<InputButton> getInputButtons() {
        return this.inputButtons;
    }


    @Override
    public void setBodyButtons(List<BodyButton> bodyButtons) {
        this.bodyButtons = bodyButtons != null ? bodyButtons : new ArrayList<>();
    }

    @Override
    public void setInputButtons(List<InputButton> inputButtons) {
        this.inputButtons = inputButtons != null ? inputButtons : new ArrayList<>();
    }

    @Override
    public String getAfterAction() {
        return String.valueOf(this.afterAction.serialize());
    }

    @Override
    public void setAfterAction(String afterAction) {
        this.afterAction = ResolvableEnum.auto(DialogBase.DialogAfterAction.class, afterAction);
    }

    @Override
    public @NotNull ResolvableEnum<DialogBase.DialogAfterAction> getAfterActionResolvable() {
        return this.afterAction;
    }

    @Override
    public void setAfterActionResolvable(@NotNull ResolvableEnum<DialogBase.DialogAfterAction> afterAction) {
        this.afterAction = afterAction;
    }

    public void setOpenRequirement(Requirement openRequirement) {
        this.openRequirement = openRequirement;
    }

    @Override
    public Requirement getOpenRequirement() {
        return this.openRequirement;
    }

    @Override
    public List<ConditionalName> getConditionalNames() {
        return this.conditionalNames;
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
    public List<Action> getOpenActions() {
        return this.openActions;
    }

    public void setOpenActions(@NotNull List<Action> openActions) {
        this.openActions = List.copyOf(openActions);
    }

    @Override
    public List<Action> getCloseActions() {
        return this.closeActions;
    }

    @Override
    public @NotNull MenuSettings getSettings() {
        return this.settings;
    }

    public void setSettings(@NotNull MenuSettings settings) {
        this.settings = settings;
    }

    public void setCloseActions(@NotNull List<Action> closeActions) {
        this.closeActions = List.copyOf(closeActions);
    }

    @Override
    public @Nullable InventoryReplacement getInventoryReplacement() {
        return this.inventoryReplacement;
    }

    public void setInventoryReplacement(InventoryReplacement inventoryReplacement) {
        this.inventoryReplacement = inventoryReplacement;
    }

    @Override
    public @NotNull MenuOptionTarget conditionalName(@NotNull ConditionalName conditionalName) {
        this.conditionalNames.add(conditionalName);
        return this;
    }

    @Override
    public <T> @NotNull MenuOptionTarget attribute(@NotNull MenuAttribute<T> attribute, @NotNull T value) {
        this.attributes.put(attribute, attribute.cast(value));
        return this;
    }

    @Override
    public <T> @NotNull Optional<T> attribute(@NotNull MenuAttribute<T> attribute) {
        Object value = this.attributes.get(attribute);
        return value == null ? Optional.empty() : Optional.of(attribute.cast(value));
    }

    @Override
    public @Nullable DialogFallback getFallbackInventory() {
        return this.fallbackInventory;
    }

    @Override
    public void setFallbackInventory(@Nullable DialogFallback fallbackInventory) {
        this.fallbackInventory = fallbackInventory;
    }

    public void setTargetPlayerNamePlaceholder(String targetPlaceholder) {
        this.targetPlayerName = TextService.text(targetPlaceholder);
    }

    @Override
    public List<BodyButton> getDialogBodies() {
        return this.bodyButtons;
    }

    @Override
    public List<BodyButton> getDialogBodies(Player player) {
        return this.filterByViewRequirement(this.bodyButtons, player);
    }

    @Override
    public List<InputButton> getDialogInputs() {
        return this.inputButtons;
    }
    @Override
    public List<InputButton> getDialogInputs(Player player) {
        return this.filterByViewRequirement(this.inputButtons, player);
    }

    @SuppressWarnings("unchecked")
    protected <T extends DialogButton<?>> List<T> filterByViewRequirement(List<T> buttons, Player player) {
        List<T> visibleButtons = new ArrayList<>();
        for (T button : buttons) {
            Button masterParent = button.getMasterParentButton();
            if (button.getClass().isInstance(masterParent)) {
                T visible = this.getFirstVisibleButtonRecursive((T) masterParent, player);
                if (visible != null) {
                    visibleButtons.add(visible);
                }
            }
        }
        return visibleButtons;
    }

    @SuppressWarnings("unchecked")
    private <T extends DialogButton<?>> T getFirstVisibleButtonRecursive(T button, Player player) {
        if (button.hasPermission()) {
            boolean hasPermission = button.checkPermission(player, this.menuPlugin.getInventoryManager().detachedView(), new Placeholders());
            if (!hasPermission) {
                if (button.hasElseButton()) {
                    return this.getFirstVisibleButtonRecursive((T) button.getElseButton(), player);
                } else {
                    return null;
                }
            } else {
                return button;
            }
        } else {
            return button;
        }
    }

    protected DialogBase createDialogBase(@NotNull Player player, @NotNull List<DialogBody> dialogBodies,
                                          @NotNull List<DialogInput> dialogInputs, @NotNull Placeholders placeholders) {
        DialogBase.Builder builder = DialogBase.builder(this.name.render(placeholders.values(), player));
        if (!this.externalTitle.source().isEmpty()) {
            builder.externalTitle(this.externalTitle.render(placeholders.values(), player));
        }
        builder.canCloseWithEscape(this.canCloseWithEscape);
        builder.pause(this.pause);
        ZBuildContext context = new ZBuildContext.Builder().player(player).placeholders(placeholders).useCache(false).build();
        builder.afterAction(Resolvable.resolveOrDefault(context, this.afterAction, DialogBase.DialogAfterAction.CLOSE));
        builder.body(dialogBodies);
        builder.inputs(dialogInputs);
        return builder.build();
    }

    /**
     * @param placeholders The placeholders of this opening, shared with the footer buttons.
     */
    protected @NotNull List<DialogBody> getDialogBodiesForPlayer(@NotNull Player player, @NotNull MetaUpdater componentMeta, @NotNull Placeholders placeholders) {
        return this.buildDialogs(
                player,
                this.getDialogBodies(player),
                componentMeta,
                placeholders
        );
    }

    /**
     * @param placeholders The placeholders of this opening, shared with the footer buttons.
     */
    protected @NotNull List<DialogInput> getDialogInputsForPlayer(@NotNull Player player, @NotNull MetaUpdater componentMeta, @NotNull Placeholders placeholders) {
        return this.buildDialogs(
                player,
                this.getDialogInputs(player),
                componentMeta,
                placeholders
        );
    }

    protected <B extends DialogButton<T>, T> List<T> buildDialogs(
            Player player,
            List<B> buttons,
            @NotNull MetaUpdater paperMetaUpdater,
            @NotNull Placeholders placeholders
            ) {
        List<T> results = new ArrayList<>(buttons.size());
        DialogRenderContext<T, DialogInventory, MetaUpdater, MenuPlugin> context = new DialogRenderContext<>(results, player, this, paperMetaUpdater, placeholders, this.menuPlugin);
        for (B button : buttons) {
            if (button.hasCustomRender()) {
                button.onRender(context);
            } else {
                button.buildAll(context, results::add);
            }
        }
        return results;
    }
}
