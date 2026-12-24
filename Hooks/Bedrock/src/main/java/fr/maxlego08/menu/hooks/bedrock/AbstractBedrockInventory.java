package fr.maxlego08.menu.hooks.bedrock;

import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.robie.minimessageflow.Template;
import fr.robie.minimessageflow.TextTemplate;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.animation.title.TitleAnimation;
import fr.maxlego08.menu.api.bedrock.BedrockRenderContext;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.open.OpenData;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.bedrock.BedrockType;
import fr.maxlego08.menu.api.bedrock.inventory.BedrockInventory;
import fr.maxlego08.menu.api.item.click.ClickItem;
import fr.maxlego08.menu.api.menu.option.InventoryReplacement;
import fr.maxlego08.menu.api.menu.option.MenuSettings;
import fr.maxlego08.menu.api.requirement.ConditionalName;
import fr.maxlego08.menu.api.requirement.Requirement;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.form.Form;
import org.geysermc.cumulus.form.util.FormBuilder;
import org.geysermc.cumulus.response.FormResponse;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import fr.maxlego08.menu.api.menu.MenuAttribute;
import fr.maxlego08.menu.api.menu.MenuOptionTarget;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public abstract class AbstractBedrockInventory<B extends FormBuilder<B, F, R>, F extends Form, R extends FormResponse> implements BedrockInventory<B, F, R>, MenuOptionTarget {

    protected final MenuPlugin menuPlugin;
    private final String fileName;
    private File file;

    private final Template name;
    private final TextTemplate nameText;
    private final Map<ConditionalName, Template> conditionalTemplates = new ConcurrentHashMap<>();
    private final Map<ConditionalName, TextTemplate> conditionalTexts = new ConcurrentHashMap<>();
    private final BedrockType bedrockType;

    private final List<Requirement> actions = new ArrayList<>();
    private final List<ConditionalName> conditionalNames = new ArrayList<>();
    private final Map<MenuAttribute<?>, Object> attributes = new ConcurrentHashMap<>();
    private @Nullable TextTemplate targetPlayerName;
    private Requirement openRequirement;
    private InventoryReplacement inventoryReplacement;
    private @Nullable ClickItem openItem;
    private @Nullable Key key;

    /**
     * The key in {@link fr.maxlego08.menu.api.registry.Registries#BEDROCK_INVENTORY}: set from the form's path for a
     * form of a sub folder, so two files of the same name in different folders keep different keys.
     */
    @Override
    public @NotNull Key key() {
        return this.key == null ? BedrockInventory.super.key() : this.key;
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

    private MenuSettings settings = MenuSettings.EMPTY;
    private List<Action> openActions = new ArrayList<>();
    private List<Action> closeActions = new ArrayList<>();


    public AbstractBedrockInventory(@NotNull MenuPlugin plugin, @NotNull String fileName, @NotNull String name, @NotNull BedrockType bedrockType) {
        this.menuPlugin = plugin;
        this.name = TextService.get().flow().compile(name);
        this.nameText = TextService.get().flow().compileText(name);
        this.fileName = fileName.endsWith(".yml") ? fileName.replace(".yml", "") : fileName;
        this.bedrockType = bedrockType;
    }

    @Override
    public String getName() {
        return this.name.source();
    }

    @Override
    public String getName(@NotNull MenuContext context) {
        ConditionalName chosen = this.chosenName(context);
        TextTemplate text = chosen == null ? this.nameText
                : this.conditionalTexts.computeIfAbsent(chosen, conditional -> TextService.get().flow().compileText(conditional.name()));
        return text.render(context.placeholders().values(), context.player());
    }

    /**
     * The conditional name of highest priority the player has, or null for the inventory's own name.
     */
    private @Nullable ConditionalName chosenName(@NotNull MenuContext context) {
        if (!this.conditionalNames.isEmpty()) {
            Optional<ConditionalName> optional = this.conditionalNames.stream().filter(conditionalName -> conditionalName.hasPermission(context)).max(Comparator.comparingInt(ConditionalName::priority));
            if (optional.isPresent()) {
                return optional.get();
            }
        }
        return null;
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
    public @NotNull BedrockType getBedrockType() {
        return this.bedrockType;
    }

    public void setOpenRequirement(Requirement openRequirement) {
        this.openRequirement = openRequirement;
    }

    @Override
    public Requirement getOpenRequirement() {
        return this.openRequirement;
    }

    public void setInventoryReplacement(InventoryReplacement replacement) {
        this.inventoryReplacement = replacement;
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
    public InventoryReplacement getInventoryReplacement() {
        return this.inventoryReplacement;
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

    public void setOpenActions(List<Action> openActions) {
        this.openActions = openActions;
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

    public void setCloseActions(List<Action> closeActions) {
        this.closeActions = closeActions;
    }

    protected Placeholders createPlaceholders(Player player, MenuView view) {
        Placeholders placeholders = createPlaceholders(view.getOpenRequest() == null ? OpenData.empty() : view.getOpenRequest().data());
        placeholders.register("player", player.getName());
        return placeholders;
    }

    /**
     * @param data the values given to this opening
     * @return placeholders that read them as {@code %open_<key>%}
     */
    static Placeholders createPlaceholders(OpenData data) {
        Placeholders placeholders = new Placeholders();
        if (!data.values().isEmpty()) placeholders.registerRawLookup(OpenData.PLACEHOLDER_PREFIX, data.values()::get);
        return placeholders;
    }

    protected String getLegacyTitle(Player player, MenuView inventoryEngine, Placeholders placeholders) {
        ConditionalName chosen = this.chosenName(MenuContext.builder(player, this.menuPlugin).menu(this).placeholders(placeholders).trigger(MenuTrigger.BEDROCK).build());
        Template title = chosen == null ? this.name
                : this.conditionalTemplates.computeIfAbsent(chosen, conditional -> TextService.get().flow().compile(conditional.name()));
        return TextService.legacy(title, placeholders, player);
    }

    protected <C, T extends Button> List<C> renderButtons(
            List<T> buttons,
            Player player,
            Placeholders placeholders,
            java.util.function.BiConsumer<T, BedrockRenderContext<C>> renderLogic) {
        return this.renderButtons(buttons, player, placeholders, null, renderLogic);
    }

    protected <C, T extends Button> List<C> renderButtons(
            List<T> buttons,
            Player player,
            Placeholders placeholders,
            List<T> expandedButtons,
            java.util.function.BiConsumer<T, BedrockRenderContext<C>> renderLogic) {
        List<C> result = new ArrayList<>();
        BedrockRenderContext<C> context = new BedrockRenderContext<>(result, player, this, this.menuPlugin.getMetaUpdater(), placeholders, this.menuPlugin);

        for (T button : buttons) {
            int beforeSize = result.size();
            if (expandedButtons != null && button instanceof fr.maxlego08.menu.hooks.bedrock.button.BedrockDynamicButton dynamic) {
                dynamic.onRender(context, expandedButton -> expandedButtons.add((T) expandedButton));
            } else {
                renderLogic.accept(button, context);
                int afterSize = result.size();

                if (expandedButtons != null) {
                    for (int i = 0; i < (afterSize - beforeSize); i++) {
                        expandedButtons.add(button);
                    }
                }
            }
        }
        return result;
    }

    public void setTargetPlayerNamePlaceholder(String targetPlaceholder) {
        this.targetPlayerName = TextService.text(targetPlaceholder);
    }

    public void setRequirements(List<Requirement> actions) {
        this.actions.addAll(actions);
    }

    @Override
    public List<Requirement> getRequirements() {
        return this.actions;
    }

    @SuppressWarnings("unchecked")
    protected <T extends Button> List<T> filterByViewRequirement(List<T> buttons, Player player, MenuView inventoryEngine, Placeholders placeholders) {
        List<T> visibleButtons = new ArrayList<>();
        for (T button : buttons) {
            Button masterParent = button.getMasterParentButton();
            if (button.getClass().isInstance(masterParent)) {
                T visible = this.getFirstVisibleButtonRecursive((T) masterParent, player, placeholders, inventoryEngine);
                if (visible != null) {
                    visibleButtons.add(visible);
                }
            }
        }
        return visibleButtons;
    }

    @SuppressWarnings("unchecked")
    private <T extends Button> T getFirstVisibleButtonRecursive(T button, Player player, Placeholders placeholders, MenuView inventoryEngine) {
        if (button.hasPermission()) {
            boolean hasPermission = button.checkPermission(player, inventoryEngine, placeholders);
            if (!hasPermission) {
                if (button.hasElseButton()) {
                    return this.getFirstVisibleButtonRecursive((T) button.getElseButton(), player, placeholders, inventoryEngine);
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
}
