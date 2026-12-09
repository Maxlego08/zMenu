package fr.maxlego08.menu.api.button;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionResult;
import fr.maxlego08.menu.api.action.data.ActionPlayerData;
import fr.maxlego08.menu.api.animation.slot.settings.ButtonAnimationSettings;
import fr.maxlego08.menu.api.animation.slot.settings.idle.ButtonIdleAnimation;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.api.menu.option.OpenLink;
import fr.maxlego08.menu.api.menu.option.TextChange;
import fr.maxlego08.menu.api.menu.view.AnvilMenuView;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.menu.view.Pagination;
import fr.maxlego08.menu.api.requirement.Permissible;
import fr.maxlego08.menu.api.requirement.RefreshRequirement;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.api.requirement.type.PermissionPermissible;
import fr.maxlego08.menu.api.requirement.type.PlaceholderPermissible;
import fr.maxlego08.menu.api.sound.SoundOption;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.Template;
import fr.robie.minimessageflow.TemplateList;
import fr.robie.minimessageflow.TextTemplate;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;

/**
 * Base class of every menu button: the item it shows, its slots, and what happens when a player clicks it
 * (messages, sound, requirements, actions, options).
 */
@SuppressWarnings("unused")
public abstract class Button extends PlaceholderButton {

    private MenuPlugin plugin;
    private String buttonName;
    private MenuItem itemStack;
    private boolean isPermanent = false;
    private boolean closeInventory = false;
    private boolean useCache = true;
    private @Nullable TemplateList messageTemplates;
    private SoundOption soundOption;
    private @Nullable TextTemplate playerHeadTemplate;
    private OpenLink openLink;
    private boolean isUpdated = false;
    private boolean isMasterButtonUpdated = false;
    private boolean refreshOnClick = false;
    private boolean refreshOnDrag = false;
    private List<ActionPlayerData> datas = new ArrayList<>();
    private boolean updateOnClick = false;
    private boolean isOpenAsync = false;
    private List<Requirement> clickRequirements = new ArrayList<>();
    private Requirement viewRequirement;
    private List<Action> actions = new ArrayList<>();
    private List<ButtonOption> options = new ArrayList<>();
    private RefreshRequirement refreshRequirement;
    private int priority; // only use for convert DeluxeMenus config to zmenu object
    private boolean isInPlayerInventory;
    private ButtonAnimationSettings animationSettings = ButtonAnimationSettings.DEFAULT;
    private ButtonIdleAnimation idleAnimation;

    /**
     * Returns the name of this button, its key in the menu configuration.
     *
     * @return the button name, or null if none was set
     */
    @Contract(pure = true)
    @Nullable
    public String getName() {
        return this.buttonName;
    }

    /**
     * Returns the item this button displays.
     *
     * @return the item, or null if none was set
     */
    @Contract(pure = true)
    @Nullable
    public MenuItem getItemStack() {
        return this.itemStack;
    }

    /**
     * Sets the item this button displays.
     *
     * @param itemStack the item, or null for none
     * @return this button
     */
    @Contract("_ -> this")
    public Button setItemStack(@Nullable MenuItem itemStack) {
        this.itemStack = itemStack;
        return this;
    }

    /**
     * Builds the item shown to a player.
     *
     * @param player       the viewer
     * @param useCache     whether a cached build of the item may be reused
     * @param placeholders the placeholders rendered into the item
     * @return the built item, a stone block if this button has no item
     */
    @Contract(pure = true)
    @NotNull
    public ItemStack getCustomItemStack(@NotNull Player player, boolean useCache, @NotNull Placeholders placeholders) {
        return this.itemStack == null ? new ItemStack(Material.STONE) : this.itemStack.build(player, useCache, placeholders);
    }

    /**
     * Returns the first slot of this button.
     *
     * @return the first slot
     */
    public int getSlot() {
        return this.slots.getFirst();
    }

    /**
     * Replaces the slots of this button with a single slot.
     *
     * @param slot the slot
     * @return this button
     */
    @Contract("_ -> this")
    public Button setSlot(int slot) {
        this.slots = new ArrayList<>();
        this.slots.add(slot);
        return this;
    }

    /**
     * Returns whether clicks on this button are handled.
     *
     * @return true by default
     */
    public boolean isClickable() {
        return true;
    }

    /**
     * Returns whether this button is shown on every page instead of only its own.
     *
     * @return true if the button is permanent
     */
    @Contract(pure = true)
    public boolean isPermanent() {
        return this.isPermanent;
    }

    /**
     * Sets whether this button is shown on every page instead of only its own.
     *
     * @param isPermanent true to show it on every page
     * @return this button
     */
    @Contract("_ -> this")
    @NotNull
    public Button setPermanent(boolean isPermanent) {
        this.isPermanent = isPermanent;
        return this;
    }

    /**
     * Sets the messages sent to the player on click; they are compiled once here.
     *
     * @param messages the messages, empty for none
     * @return this button
     */
    @Contract("_ -> this")
    @NotNull
    public Button setMessages(@NotNull List<String> messages) {
        this.messageTemplates = messages.isEmpty() ? null : TextService.get().flow().compileList(messages);
        return this;
    }

    /**
     * Returns the slot of this button within the current page: a non-permanent button's configured slot
     * counts across pages and is shifted back by {@code (page - 1) * inventorySize}.
     *
     * @param inventorySize the size of the inventory, in slots
     * @param page          the current page, starting at 1
     * @return the slot within the inventory
     */
    @Contract(pure = true)
    public int getRealSlot(int inventorySize, int page) {
        int slot = this.getSlot();
        return this.isPermanent() ? slot : slot - ((page - 1) * inventorySize);
    }

    /**
     * Returns the sound played on click.
     *
     * @return the sound, or null for none
     */
    @Contract(pure = true)
    @Nullable
    public SoundOption getSound() {
        return this.soundOption;
    }

    /**
     * Returns whether this button covers more than one slot.
     *
     * @return true if the button has several slots
     */
    @Contract(pure = true)
    public boolean hasSpecialRender() {
        return this.getSlots().size() > 1;
    }

    /**
     * Returns the source of the head's owner, as configured.
     *
     * @return the player head source, or null without one
     */
    @Contract(pure = true)
    @Nullable
    public String getPlayerHead() {
        return this.playerHeadTemplate == null ? null : this.playerHeadTemplate.source();
    }

    /**
     * Sets the head's owner; placeholders are allowed and the text is compiled once here.
     *
     * @param playerHead the head's owner, or null for none
     * @return this button
     */
    @Contract("_ -> this")
    public Button setPlayerHead(@Nullable String playerHead) {
        this.playerHeadTemplate = playerHead == null ? null : TextService.get().flow().compileText(playerHead);
        return this;
    }

    /**
     * Returns the compiled head's owner.
     *
     * @return the head's owner compiled once, its placeholders read for the viewer, or null without one
     */
    @Contract(pure = true)
    public @Nullable TextTemplate getPlayerHeadTemplate() {
        return this.playerHeadTemplate;
    }

    /**
     * Draws this button in the view when it is on the current page or permanent.
     *
     * @param player          the viewer
     * @param inventoryEngine the view to draw into
     */
    @Contract(pure = true)
    public void onRender(Player player, MenuView inventoryEngine) {
        if (inventoryEngine.getPage() == this.getPage() || this.isPermanent()) {

            int inventorySize = inventoryEngine.getInventory().getSize();

            List<Integer> slotList = new ArrayList<>(this.getSlots());
            int[] slots = new int[slotList.size()];
            for (int i = 0; i < slotList.size(); i++) {
                int slot = slotList.get(i);
                if (!this.isPermanent) {
                    slot -= ((this.getPage() - 1) * inventorySize);
                }
                slots[i] = slot;
            }

            inventoryEngine.displayFinalButton(this, new Placeholders(), slots);
        }
    }

    /**
     * Called when the left mouse button is clicked
     *
     * @param player    the player
     * @param event     the inventory click event
     * @param inventory the inventory
     * @param slot      the slot
     */
    public void onLeftClick(@NotNull Player player, @NotNull InventoryClickEvent event, @NotNull MenuView inventory, int slot) {
    }

    /**
     * Called when the right mouse button is clicked
     *
     * @param player    the player
     * @param event     the inventory click event
     * @param inventory the inventory
     * @param slot      the slot
     */
    public void onRightClick(@NotNull Player player, @NotNull InventoryClickEvent event, @NotNull MenuView inventory, int slot) {
    }

    /**
     * Called when the player changes the text of an anvil menu; does nothing by default.
     *
     * @param player          the player
     * @param inventoryEngine the anvil view
     * @param textChange      the text change
     * @param placeholders    the placeholders
     */
    public void onAnvilTextChange(@NotNull Player player, AnvilMenuView inventoryEngine, TextChange textChange, Placeholders placeholders) {}

    /**
     * Called when the middle mouse button is clicked
     *
     * @param player    the player
     * @param event     the inventory click event
     * @param inventory the inventory
     * @param slot      the slot
     */
    public void onMiddleClick(@NotNull Player player, @NotNull InventoryClickEvent event, @NotNull MenuView inventory, int slot) {
    }

    /**
     * Called when the inventory is closed
     *
     * @param player    the player
     * @param inventory the inventory
     */
    public void onInventoryClose(@NotNull Player player, @NotNull MenuView inventory) {
    }

    /**
     * Handles a click: closes the inventory if set, runs the data, sends the messages and sound, checks the click
     * requirements matching the click type, runs the actions and options, then the button's own behaviour if the
     * requirements passed.
     *
     * @param player       the player
     * @param event        the inventory click event
     * @param inventory    the view
     * @param slot         the clicked slot
     * @param placeholders the placeholders
     */
    @Contract(pure = true)
    public void onClick(@NotNull Player player, @NotNull InventoryClickEvent event, @NotNull MenuView inventory, int slot, @NotNull Placeholders placeholders) {
        AtomicBoolean isSuccess = this.handleClickCommon(player, inventory, event.getClick(), placeholders, true);
        this.options.forEach(option -> option.onClick(this, player, event, inventory, slot, isSuccess.get()));

        if (isSuccess.get()) {
            this.execute(this.plugin, event.getClick(), placeholders, player);
        }
    }

    /**
     * Used for bedrock inventory click, because bedrock inventory click event doesn't have click type, so we need to use this method to handle the click.
     * @param player the player
     * @param inventory the inventory
     * @param slot the slot
     * @param placeholders the placeholders
     */
    public void onClick(@NotNull Player player, @NotNull MenuView inventory, int slot, @NotNull Placeholders placeholders) {
        ClickType clickType = ClickType.LEFT; // Default to left click for this method
        AtomicBoolean isSuccess = this.handleClickCommon(player, inventory, clickType, placeholders, false);

        if (isSuccess.get()) {
            this.execute(this.plugin, clickType, placeholders, player);
        }
    }

    private AtomicBoolean handleClickCommon(@NotNull Player player, @NotNull MenuView inventory, @NotNull ClickType clickType, @NotNull Placeholders placeholders, boolean clickRequirementsCheck) {
        if (this.closeInventory()) {
            player.closeInventory();
        }

        for (ActionPlayerData actionPlayerData : this.datas) {
            actionPlayerData.execute(player, placeholders);
        }

        TemplateList messageTemplates = this.messageTemplates;
        if (messageTemplates != null) {
            if (this.openLink != null) {
                this.openLink.send(player, TextService.sources(messageTemplates), placeholders);
            } else {
                for (Component message : messageTemplates.render(placeholders.values(), player)) {
                    player.sendMessage(message);
                }
            }
        }

        if (this.soundOption != null) {
            this.soundOption.play(player);
        }

        AtomicBoolean isSuccess = new AtomicBoolean(true);

        if (clickRequirementsCheck) {
            this.clickRequirements.forEach(requirement -> {
                if (requirement.getClickTypes().contains(clickType)) {
                    isSuccess.set(isSuccess.get() & requirement.execute(MenuContext.of(inventory, player, this, placeholders, MenuTrigger.CLICK)));
                }
            });
        } else {
            this.clickRequirements.forEach(requirement -> {
                isSuccess.set(isSuccess.get() & requirement.execute(MenuContext.of(inventory, player, this, placeholders, MenuTrigger.CLICK)));
            });
        }

        if (isSuccess.get()) {
            for (Action action : this.actions) {
                if (action.preExecuteChain(MenuContext.of(inventory, player, this, placeholders, MenuTrigger.CLICK)) == ActionResult.STOP) {
                    break;
                }
            }
        }

        return isSuccess;
    }

    /**
     * Called when the inventory is opened
     *
     * @param player       the player
     * @param inventory    the inventory
     * @param placeholders the placeholders
     */
    public void onInventoryOpen(@NotNull Player player, @NotNull MenuView inventory, @NotNull Placeholders placeholders) {

    }

    /**
     * Returns whether the inventory is closed when this button is clicked.
     *
     * @return true to close the inventory on click
     */
    @Contract(pure = true)
    public boolean closeInventory() {
        return this.closeInventory;
    }

    /**
     * Sets the name of this button.
     *
     * @param buttonName the button name
     * @return this button
     */
    @Contract("_ -> this")
    @NotNull
    public Button setButtonName(String buttonName) {
        this.buttonName = buttonName;
        return this;
    }

    /**
     * Sets whether the inventory is closed when this button is clicked.
     *
     * @param closeInventory true to close the inventory on click
     * @return this button
     */
    @Contract("_ -> this")
    @NotNull
    public Button setCloseInventory(boolean closeInventory) {
        this.closeInventory = closeInventory;
        return this;
    }

    /**
     * Sets the sound played on click.
     *
     * @param soundOption the sound, or null for none
     * @return this button
     */
    @Contract("_ -> this")
    @NotNull
    public Button setSoundOption(SoundOption soundOption) {
        this.soundOption = soundOption;
        return this;
    }

    /**
     * Returns the link sent with the click messages.
     *
     * @return the link, or null to send the messages as they are
     */
    @Contract(pure = true)
    public OpenLink getOpenLink() {
        return this.openLink;
    }

    /**
     * Sets the link sent with the click messages.
     *
     * @param openLink the link, or null for none
     */
    public void setOpenLink(OpenLink openLink) {
        this.openLink = openLink;
    }

    /**
     * Returns whether this button is redrawn on each update tick of the menu.
     *
     * @return true if the button is updated
     */
    @Contract(pure = true)
    public boolean isUpdated() {
        return this.isUpdated;
    }

    /**
     * Sets whether this button is redrawn on each update tick of the menu.
     *
     * @param isUpdated true to update the button
     */
    public void setUpdated(boolean isUpdated) {
        this.isUpdated = isUpdated;
    }

    /**
     * Returns whether the button is redrawn after a click.
     *
     * @return true to refresh on click
     */
    @Contract(pure = true)
    public boolean isRefreshOnClick() {
        return this.refreshOnClick;
    }

    /**
     * Sets whether the button is redrawn after a click.
     *
     * @param refreshOnClick true to refresh on click
     */
    public void setRefreshOnClick(boolean refreshOnClick) {
        this.refreshOnClick = refreshOnClick;
    }

    /**
     * Returns whether the button is redrawn after a drag.
     *
     * @return true to refresh on drag
     */
    @Contract(pure = true)
    @Nullable
    public boolean isRefreshOnDrag() {
        return this.refreshOnDrag;
    }

    /**
     * Sets whether the button is redrawn after a drag.
     *
     * @param refreshOnDrag true to refresh on drag
     */
    public void setRefreshOnDrag(boolean refreshOnDrag) {
        this.refreshOnDrag = refreshOnDrag;
    }

    /**
     * Returns the player data changes applied on click.
     *
     * @return the data actions
     */
    @Contract(pure = true)

    public List<ActionPlayerData> getData() {
        return this.datas;
    }

    /**
     * Sets the player data changes applied on click.
     *
     * @param datas the data actions
     */
    public void setDatas(@Nullable List<ActionPlayerData> datas) {
        this.datas = datas;
    }

    /**
     * Sets the plugin passed to the button's own behaviour on click.
     *
     * @param plugin the plugin
     */
    public void setPlugin(@Nullable MenuPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Returns whether the whole menu is updated after a click on this button.
     *
     * @return true to update on click
     */
    @Contract(pure = true)
    public boolean updateOnClick() {
        return this.updateOnClick;
    }

    /**
     * Sets whether the whole menu is updated after a click on this button.
     *
     * @param updateOnClick true to update on click
     */
    public void setUpdateOnClick(boolean updateOnClick) {
        this.updateOnClick = updateOnClick;
    }

    /**
     * Returns the lore of the item as configured, placeholders not rendered.
     *
     * @param player the viewer, unused by default
     * @return the lore sources
     */
    @Contract(pure = true)
    public List<String> buildLore(Player player) {
        return TextService.sources(this.itemStack.getLoreTemplate(null));
    }

    /**
     * Returns the display name of the item as configured, placeholders not rendered.
     *
     * @param player the viewer, unused by default
     * @return the display name source, or null without one
     */
    @Contract(pure = true)
    public String buildDisplayName(Player player) {
        Template name = this.itemStack.getDisplayNameTemplate(null);
        return name == null ? null : name.source();
    }


    /**
     * Returns the requirements checked on click; the button's behaviour runs only if they all pass.
     *
     * @return the click requirements
     */
    @Contract(pure = true)
    @Nullable
    public List<Requirement> getClickRequirements() {
        return this.clickRequirements;
    }

    /**
     * Sets the requirements checked on click.
     *
     * @param clickRequirements the click requirements
     */
    public void setClickRequirements(@Nullable List<Requirement> clickRequirements) {
        this.clickRequirements = clickRequirements;
    }

    /**
     * Returns the requirement a player must meet to see this button.
     *
     * @return the view requirement, or null for none
     */
    @Contract(pure = true)
    @Nullable
    public Requirement getViewRequirement() {
        return this.viewRequirement;
    }

    /**
     * Sets the requirement a player must meet to see this button.
     *
     * @param viewRequirement the view requirement, or null for none
     */
    public void setViewRequirement(@Nullable Requirement viewRequirement) {
        this.viewRequirement = viewRequirement;
    }

    @Contract(pure = true)
    @Override
    public boolean hasPermission() {
        return this.viewRequirement != null || super.hasPermission();
    }

    public boolean checkPermission(@NotNull Player player, @NotNull MenuView inventory, @NotNull Placeholders placeholders) {
        boolean permissionResult = super.checkPermission(player, inventory, placeholders);

        if (!permissionResult) return false;

        if (this.viewRequirement != null) {
            return this.viewRequirement.execute(MenuContext.of(inventory, player, this, placeholders, MenuTrigger.RENDER));
        }

        return true;
    }

    /**
     * Returns the actions run on click when the click requirements pass.
     *
     * @return the actions
     */
    @Contract(pure = true)
    @NotNull
    public List<Action> getActions() {
        return this.actions;
    }

    /**
     * Sets the actions run on click when the click requirements pass.
     *
     * @param actions the actions
     */
    public void setActions(@NotNull List<Action> actions) {
        this.actions = actions;
    }

    /**
     * Called when the inventory is dragged
     *
     * @param event            the inventory drag event
     * @param player           the player
     * @param inventoryDefault the inventory engine
     */
    public void onDrag(@NotNull InventoryDragEvent event, @NotNull Player player, @NotNull MenuView inventoryDefault) {
    }

    /**
     * Called when the inventory is clicked
     *
     * @param event            the inventory click event
     * @param player           the player
     * @param inventoryDefault the inventory engine
     */
    public void onInventoryClick(@NotNull InventoryClickEvent event, @NotNull Player player, @NotNull MenuView inventoryDefault) {
    }

    /**
     * Returns whether a cached build of the item may be reused.
     *
     * @return true to use the item cache
     */
    @Contract(pure = true)
    public boolean isUseCache() {
        return this.useCache;
    }

    /**
     * Sets whether a cached build of the item may be reused.
     *
     * @param useCache true to use the item cache
     */
    public void setUseCache(boolean useCache) {
        this.useCache = useCache;
    }

    /**
     * Returns the options attached to this button.
     *
     * @return the options, never null
     */
    @Contract(pure = true)
    @NotNull
    public List<ButtonOption> getOptions() {
        return this.options;
    }

    /**
     * Sets the options attached to this button.
     *
     * @param options the options, null for none
     */
    public void setOptions(@Nullable List<ButtonOption> options) {
        if (options == null) {
            options = new ArrayList<>();
        }
        this.options = options;
    }

    /**
     * Returns whether this button draws itself instead of using the default rendering.
     *
     * @return false by default
     */
    @Contract(pure = true)
    public boolean hasCustomRender() {
        return false;
    }

    /**
     * Returns whether the master button of this button (the one it is an else of) is updated.
     *
     * @return true if the master button is updated
     */
    @Contract(pure = true)
    public boolean isUpdatedMasterButton() {
        return this.isMasterButtonUpdated;
    }

    /**
     * Sets whether the master button of this button is updated.
     *
     * @param masterButtonUpdated true if the master button is updated
     */
    public void setMasterButtonUpdated(boolean masterButtonUpdated) {
        this.isMasterButtonUpdated = masterButtonUpdated;
    }

    /**
     * Returns whether the inventory opened by this button is opened asynchronously.
     *
     * @return true to open asynchronously
     */
    @Contract(pure = true)
    public boolean isOpenAsync() {
        return this.isOpenAsync;
    }

    /**
     * Sets whether the inventory opened by this button is opened asynchronously.
     *
     * @param openAsync true to open asynchronously
     */
    public void setOpenAsync(boolean openAsync) {
        this.isOpenAsync = openAsync;
    }

    /**
     * Returns whether this button has a refresh requirement.
     *
     * @return true if a refresh requirement is set
     */
    public boolean hasRefreshRequirement() {
        return this.refreshRequirement != null;
    }

    /**
     * Returns the requirement deciding when this button is refreshed.
     *
     * @return the refresh requirement, or null for none
     */
    @Contract(pure = true)
    @Nullable
    public RefreshRequirement getRefreshRequirement() {
        return this.refreshRequirement;
    }

    /**
     * Sets the requirement deciding when this button is refreshed.
     *
     * @param refreshRequirement the refresh requirement, or null for none
     */
    public void setRefreshRequirement(@Nullable RefreshRequirement refreshRequirement) {
        this.refreshRequirement = refreshRequirement;
    }

    /**
     * Returns how this button takes part in the opening animation of its inventory.
     *
     * @return the animation settings, never null
     */
    @Contract(pure = true)
    @NotNull
    public ButtonAnimationSettings getAnimationSettings() {
        if (this.animationSettings == ButtonAnimationSettings.DEFAULT && !this.allowsTemporaryItems()) {
            return ButtonAnimationSettings.NOT_COVERABLE;
        }
        return this.animationSettings;
    }

    /**
     * Returns the animation this button plays on its own slots for as long as the menu stays open.
     *
     * @return the idle animation, or null if it has none
     */
    @Contract(pure = true)
    @Nullable
    public ButtonIdleAnimation getIdleAnimation() {
        return this.idleAnimation;
    }

    /**
     * Sets the animation this button plays on its own slots for as long as the menu stays open.
     *
     * @param idleAnimation the idle animation, or null for none
     */
    public void setIdleAnimation(@Nullable ButtonIdleAnimation idleAnimation) {
        this.idleAnimation = idleAnimation;
    }

    /**
     * Returns whether a temporary item of an animation may be drawn over the slots of this button.
     *
     * <p>Buttons refuse by default: an animation drawing over a button hides it, and on a button
     * holding something a player can take it could hand out an item that was only ever decoration.
     * A button that is safe to cover, or that a placeholder is useful on, overrides this.</p>
     *
     * <p>This is the default the configuration starts from: a file may still set
     * {@code animation.allow-temporary-items} either way for a button of its own.</p>
     *
     * @return true if a temporary item may cover this button
     */
    @Contract(pure = true)
    public boolean allowsTemporaryItems() {
        return false;
    }

    /**
     * Sets how this button takes part in the opening animation of its inventory.
     *
     * @param animationSettings the animation settings, null resets it to the default
     */
    public void setAnimationSettings(@Nullable ButtonAnimationSettings animationSettings) {
        this.animationSettings = animationSettings == null ? ButtonAnimationSettings.DEFAULT : animationSettings;
    }

    /**
     * Returns the priority of this button, only used when converting DeluxeMenus configurations.
     *
     * @return the priority
     */
    @Contract(pure = true)
    public int getPriority() {
        return this.priority;
    }

    /**
     * Sets the priority of this button, only used when converting DeluxeMenus configurations.
     *
     * @param priority the priority
     */
    public void setPriority(int priority) {
        this.priority = priority;
    }

    /**
     * Paginate a given list of elements and set them as elements of this button
     * according to the page of the inventory.
     *
     * @param elements  the elements to paginate
     * @param inventory the inventory to get the page from
     * @param consumer  a consumer that will be used to set the elements, it will
     *                  be called with the slot of the element and the element
     *                  itself
     * @param <T>       the type of the elements
     */
    protected <T> void paginate(@NotNull List<T> elements, @NotNull MenuView inventory, @NotNull BiConsumer<Integer, T> consumer) {
        Pagination<T> pagination = new Pagination<>();
        elements = pagination.paginate(elements, this.slots.size(), inventory.getPage());

        for (int i = 0; i != Math.min(elements.size(), this.slots.size()); i++) {
            int slot = this.slots.get(i);
            T element = elements.get(i);
            consumer.accept(slot, element);
        }
    }

    /**
     * Returns whether this button is displayed in the player's inventory.
     *
     * @return true if this button is displayed in the player's inventory, false otherwise
     */
    @Contract(pure = true)
    public boolean isPlayerInventory() {
        return this.isInPlayerInventory;
    }

    /**
     * Sets whether this button is displayed in the player's inventory.
     *
     * @param inPlayerInventory true if this button is displayed in the player's inventory, false otherwise
     */
    public void setPlayerInventory(boolean inPlayerInventory) {
        this.isInPlayerInventory = inPlayerInventory;
    }

    /**
     * Returns whether this button allow draggable in the button slot.
     *
     * @return true if this button can allow drag in this button, false otherwise
     */
    public boolean isDraggable() {
        return false;
    }

    /**
     * Returns the button to display in the inventory. This method is called every
     * time the inventory is updated.
     * The default implementation of this method returns the button itself.
     *
     * @param inventoryEngine the inventory engine
     * @param player          the player to display the button for
     * @return the button to display
     */
    public Button getDisplayButton(MenuView inventoryEngine, Player player) {
        return this;
    }

    /**
     * Builds the item stack for the given player, with the owner of the skull
     * being the given offline player, and the given placeholders.
     *
     * @param player       the player to build the item stack for
     * @param owner        the owner of the skull
     * @param placeholders the placeholders to use
     * @return the built item stack
     */
    protected ItemStack buildAsOwner(@NotNull Player player, @NotNull OfflinePlayer owner, @NotNull Placeholders placeholders) {
        ItemStack itemStack = this.getItemStack().build(player, false, placeholders);
        SkullMeta skullMeta = (SkullMeta) itemStack.getItemMeta();
        skullMeta.setOwningPlayer(owner);
        itemStack.setItemMeta(skullMeta);
        return itemStack;
    }

    /**
     * Writes this button in the format the button loader reads. The options shared by every button
     * are written here, then {@link #serializeProperties} writes the ones specific to its type.
     * <p>
     * An else button is written relative to its parent, since the loader gives it its parent's
     * values as defaults.
     *
     * @param section       The section to write into.
     * @param inventorySize The size of the inventory the button is in, to write slots relative to their page.
     * @throws UnsupportedOperationException If this button, or something it holds, cannot be serialized.
     */
    public void serialize(@NotNull ConfigurationSection section, int inventorySize) {
        this.serializeProperties(section);

        Button parent = this.getParentButton();
        int pageOffset = (this.page - 1) * inventorySize;
        List<Integer> buttonSlots = new ArrayList<>(this.getSlots());
        if (buttonSlots.size() == 1) {
            section.set("slot", buttonSlots.getFirst() - pageOffset);
        } else if (!buttonSlots.isEmpty()) {
            section.set("slots", compressSlots(buttonSlots, pageOffset));
        }
        if (parent != null || this.page != 1) section.set("page", this.page);

        setIfDifferent(section, "is-permanent", this.isPermanent, parent != null && parent.isPermanent());
        setIfDifferent(section, "update-on-click", this.updateOnClick, parent != null && parent.updateOnClick());
        setIfDifferent(section, "close-inventory", this.closeInventory, false);
        setIfDifferent(section, "update", this.isUpdated, parent != null && parent.isUpdated());
        setIfDifferent(section, "update-master-button", this.isMasterButtonUpdated, parent != null && parent.isUpdatedMasterButton());
        setIfDifferent(section, "refresh-on-click", this.refreshOnClick, false);
        setIfDifferent(section, "refresh-on-drag", this.refreshOnDrag, false);
        setIfDifferent(section, "use-cache", this.useCache, parent == null || parent.isUseCache());
        setIfDifferent(section, "open-async", this.isOpenAsync, false);

        if (this.itemStack != null) this.itemStack.serialize(section.createSection("item"));
        if (this.playerHeadTemplate != null) section.set("player-head", this.playerHeadTemplate.source());
        if (this.messageTemplates != null) section.set("messages", TextService.sources(this.messageTemplates));
        if (this.openLink != null) this.openLink.serialize(section.createSection("open-link"));

        if (this.soundOption != null) {
            Map<String, Object> sound = new LinkedHashMap<>();
            this.soundOption.serialize(sound);
            sound.forEach(section::set);
        }

        List<ActionPlayerData> datas = this.getData();
        if (datas != null && !datas.isEmpty()) {
            ConfigurationSection datasSection = section.createSection("datas");
            for (int index = 0; index < datas.size(); index++) {
                datas.get(index).serialize(datasSection.createSection(String.valueOf(index)));
            }
        }

        setIfNotEmpty(section, "permissions", serializePermissions(this.getPermissions()));
        setIfNotEmpty(section, "or-permissions", serializePermissions(this.getOrPermission()));

        List<Map<String, Object>> placeholders = new ArrayList<>();
        for (PlaceholderPermissible placeholder : this.getPlaceholders()) {
            placeholders.add(placeholder.serialize());
        }
        setIfNotEmpty(section, "placeholders", placeholders);

        setIfNotEmpty(section, "commands", this.getCommands());
        setIfNotEmpty(section, "left-commands", this.getLeftCommands());
        setIfNotEmpty(section, "right-commands", this.getRightCommands());
        setIfNotEmpty(section, "console-commands", this.getConsoleCommands());
        setIfNotEmpty(section, "console-right-commands", this.getConsoleRightCommands());
        setIfNotEmpty(section, "console-left-commands", this.getConsoleLeftCommands());
        setIfNotEmpty(section, "console-permission-commands", this.getConsolePermissionCommands());
        if (this.getConsolePermission() != null) section.set("console-permission", this.getConsolePermission());

        if (this.viewRequirement != null) this.viewRequirement.serialize(section.createSection("view-requirement"));
        List<Requirement> clickRequirements = this.getClickRequirements();
        if (clickRequirements != null && !clickRequirements.isEmpty()) {
            ConfigurationSection clickSection = section.createSection("click-requirement");
            for (Requirement requirement : clickRequirements) {
                requirement.serialize(clickSection.createSection(requirementKey(requirement, clickSection)));
            }
        }

        if (this.refreshRequirement != null) this.refreshRequirement.serialize(section.createSection("refresh-requirements"));
        setIfNotEmpty(section, "actions", Permissible.serializeActions(this.getActions()));

        for (ButtonOption option : this.getOptions()) {
            option.serialize(this, section);
        }

        if (this.getElseButton() != null) {
            this.getElseButton().serialize(section.createSection("else"), inventorySize);
        }
    }

    /**
     * Writes the options specific to this type of button, starting with its {@code type} key when
     * it is not the default {@code NONE}.
     *
     * @param section The section of the button.
     * @throws UnsupportedOperationException If this type of button cannot be serialized.
     */
    protected void serializeProperties(@NotNull ConfigurationSection section) {
        throw new UnsupportedOperationException("The button " + this.buttonName + " of type " + this.getClass().getName() + " cannot be serialized yet");
    }

    private static List<Object> compressSlots(List<Integer> slots, int pageOffset) {
        List<Object> compressed = new ArrayList<>();
        int index = 0;
        while (index < slots.size()) {
            int start = slots.get(index) - pageOffset;
            int end = start;
            while (index + 1 < slots.size() && slots.get(index + 1) - pageOffset == end + 1) {
                end++;
                index++;
            }
            compressed.add(start == end ? start : start + "-" + end);
            index++;
        }
        return compressed;
    }

    private static List<String> serializePermissions(List<PermissionPermissible> permissions) {
        List<String> serialized = new ArrayList<>(permissions.size());
        for (PermissionPermissible permission : permissions) {
            serialized.add(permission.isReverse() ? "!" + permission.getPermission() : permission.getPermission());
        }
        return serialized;
    }

    private static String requirementKey(Requirement requirement, ConfigurationSection clickSection) {
        List<ClickType> clickTypes = requirement.getClickTypes();
        String base = new HashSet<>(clickTypes).equals(new HashSet<>(Configuration.allClicksType)) ? "all"
                : clickTypes.size() == 1 ? clickTypes.getFirst().name().toLowerCase(Locale.ROOT) : "requirement";
        String key = base;
        for (int suffix = 2; clickSection.contains(key); suffix++) {
            key = base + "-" + suffix;
        }
        return key;
    }

    private static void setIfDifferent(ConfigurationSection section, String key, boolean value, boolean defaultValue) {
        if (value != defaultValue) section.set(key, value);
    }

    private static void setIfNotEmpty(ConfigurationSection section, String key, List<?> values) {
        if (values != null && !values.isEmpty()) section.set(key, values);
    }
}
