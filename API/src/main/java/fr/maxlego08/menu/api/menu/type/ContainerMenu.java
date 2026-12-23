package fr.maxlego08.menu.api.menu.type;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.animation.slot.settings.SlotAnimationSettings;
import fr.maxlego08.menu.api.animation.title.TitleAnimation;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.menu.MenuAttribute;
import fr.maxlego08.menu.api.menu.MenuOptionTarget;
import fr.maxlego08.menu.api.menu.view.CloseReason;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.menu.view.InventoryResult;
import fr.maxlego08.menu.api.menu.option.ClearInventoryMode;
import fr.maxlego08.menu.api.menu.option.InventoryReplacement;
import fr.maxlego08.menu.api.menu.option.MenuSettings;
import fr.maxlego08.menu.api.menu.option.OpenWithItem;
import fr.maxlego08.menu.api.menu.pattern.Pattern;
import fr.maxlego08.menu.api.requirement.ConditionalName;
import fr.maxlego08.menu.api.requirement.Requirement;
import net.kyori.adventure.key.Key;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * A menu shown in a Bukkit inventory: a chest, an anvil, a hopper... Immutable: change one with {@link #toBuilder()},
 * which gives a copy.
 *
 * @since 1.2.0.0 (was {@code ContainerInventory})
 */
public interface ContainerMenu extends Menu {

    /**
     * Returns the type that built this menu.
     *
     * @return the type that built this menu
     */
    @Contract(pure = true)
    @NotNull MenuType menuType();

    /**
     * Returns the size of the inventory.
     *
     * @return the number of slots of the inventory
     */
    @Contract(pure = true)
    int size();

    /**
     * Returns the Bukkit inventory type.
     *
     * @return the Bukkit inventory the menu is shown in
     */
    @Contract(pure = true)
    @NotNull InventoryType getType();

    /**
     * Returns the buttons declared by the menu itself.
     *
     * @return the buttons of the menu, without the ones of its patterns, unmodifiable
     */
    @Contract(pure = true)
    @NotNull Collection<Button> getButtons();

    /**
     * Returns the buttons of the menu that are instances of a class.
     *
     * @param type a button class
     * @param <T>  the button type
     * @return the buttons of this type, without the ones of the patterns
     */
    @NotNull <T extends Button> List<T> getButtons(@NotNull Class<T> type);

    /**
     * Returns the patterns applied to the menu.
     *
     * @return the patterns of the menu, unmodifiable
     */
    @Contract(pure = true)
    @NotNull Collection<Pattern> getPatterns();

    /**
     * Counts the pages of the menu for a player.
     *
     * @param player the player the pages are counted for (pagination buttons may depend on them)
     * @return the number of pages, at least 1
     */
    int maxPage(@NotNull Player player);

    /**
     * Returns the buttons of the menu shown on a page.
     *
     * @param page a page, from 1
     * @return the buttons of the menu shown on this page; a player inventory button counts the 36 slots of the player
     * inventory as its page
     */
    @NotNull List<Button> buttonsOn(int page);

    /**
     * Returns the buttons of a pattern shown on a page.
     *
     * @param pattern a pattern of this menu
     * @param page    a page, from 1
     * @return the buttons of the pattern shown on this page
     */
    @NotNull List<Button> patternButtonsOn(@NotNull Pattern pattern, int page);

    /**
     * Returns the fill item.
     *
     * @return the item put in every slot before the buttons, null for none
     */
    @Contract(pure = true)
    @Nullable FillItem fillItem();

    /**
     * Returns the default refresh interval of the buttons.
     *
     * @return the default refresh interval of the buttons, in milliseconds
     */
    @Contract(pure = true)
    int getUpdateInterval();

    /**
     * Returns the item that opens this menu.
     *
     * @return the item that opens this menu when used, null for none
     */
    @Contract(pure = true)
    @Nullable OpenWithItem getOpenWithItem();

    /**
     * Tells whether the player inventory is cleared while the menu is open.
     *
     * @return true when the player's inventory is stored while the menu is open
     */
    @Contract(pure = true)
    boolean clearInventory();

    /**
     * Returns how the player inventory is cleared.
     *
     * @return how the player inventory is emptied while the menu is open, when {@link #clearInventory()}
     */
    @Contract(pure = true)
    @NotNull ClearInventoryMode getClearInventoryMode();

    /**
     * Tells whether the player is kept from picking up items from the ground while the menu is open (always the case
     * when {@link #clearInventory()}).
     *
     * @return true to cancel item pickups while the menu is open
     */
    @Contract(pure = true)
    boolean shouldCancelItemPickup();

    /**
     * Returns the menu's own settings.
     *
     * @return the settings written in the {@code settings} section of this menu, {@link MenuSettings#EMPTY} to keep
     * the server's
     */
    @Override
    @Contract(pure = true)
    @NotNull MenuSettings getSettings();

    /**
     * Returns the settings that apply to this menu.
     *
     * @return the settings of the patterns of this menu, in their order (a later pattern wins), then the menu's own
     */
    @Override
    @Contract(pure = true)
    default @NotNull MenuSettings getEffectiveSettings() {
        MenuSettings settings = MenuSettings.EMPTY;
        for (Pattern pattern : this.getPatterns()) {
            settings = settings.withAll(pattern.settings());
        }
        return settings.withAll(this.getSettings());
    }

    /**
     * Returns the animation of the inventory title.
     *
     * @return the title animation, null for a static title
     */
    @Contract(pure = true)
    @Nullable TitleAnimation getTitleAnimation();

    /**
     * Tells whether the title is centered in the window, with spaces measured in the client's default font. Only
     * chest-like and hopper inventories, whose title starts from the left. Each frame of a title animation is centered
     * too.
     *
     * @return true when the title is centered
     */
    @Contract(pure = true)
    boolean isCenterName();

    /**
     * Tells whether the menu is shown again to a player who closes its window with Escape or the inventory key. Their
     * client always closes the window first, so they may see it flicker. Anything else still closes the menu: a button,
     * an action, another menu, another plugin, a teleport, a death. So do the permission
     * {@code zmenu.prevent-close.bypass}, and a player closing it many times in a few seconds.
     *
     * @return true when players cannot close the menu themselves
     * @since 1.2.0.0
     */
    @Contract(pure = true)
    boolean isPreventClose();

    /**
     * Returns the open animation.
     *
     * @return the animation played when the menu opens, null to show it at once
     */
    @Contract(pure = true)
    @Nullable SlotAnimationSettings getSlotAnimation();

    /**
     * Returns the close animation.
     *
     * @return the animation played when the menu closes itself, null to close at once
     */
    @Contract(pure = true)
    @Nullable SlotAnimationSettings getCloseAnimation();

    /**
     * Checks the open requirement, stores the player inventory and runs the open actions. Called by the view before it
     * is built.
     *
     * @param player the player opening the menu
     * @param view   the view being opened
     * @return whether the menu may open, and why not
     */
    @NotNull InventoryResult openInventory(@NotNull Player player, @NotNull MenuView view);

    /**
     * Called by the view once it is shown.
     *
     * @param player the player who opened the menu
     * @param view   the view now shown
     */
    void postOpenInventory(@NotNull Player player, @NotNull MenuView view);

    /**
     * Gives the player inventory back when they leave the menus, and runs the close actions. Called once by the view
     * when it closes.
     *
     * @param player the player
     * @param view   the view that closes
     * @param reason why it closes: on a switch the inventory stays as the next menu set it, and the close actions of
     *               {@code skip-close-actions-on-inventory-switch} are skipped
     */
    void closeInventory(@NotNull Player player, @NotNull MenuView view, @NotNull CloseReason reason);

    /**
     * Copies this menu into a builder.
     *
     * @return a builder holding every value of this menu, to build a changed copy
     */
    @Contract(pure = true)
    @NotNull Builder toBuilder();

    /**
     * Builds a {@link ContainerMenu}. Get one from {@link fr.maxlego08.menu.api.menu.MenuService#newContainerMenu} or
     * {@link #toBuilder()}. A builder builds once.
     */
    interface Builder extends MenuOptionTarget {

        /**
         * Returns the type the menu is built for.
         *
         * @return the menu type
         */
        @NotNull MenuType menuType();

        /**
         * Sets the key of the menu.
         *
         * @param key the key
         * @return this builder
         */
        @NotNull Builder key(@NotNull Key key);

        /**
         * Sets the inventory title, a MiniMessage text.
         *
         * @param name the title
         * @return this builder
         */
        @NotNull Builder name(@NotNull String name);

        /**
         * Sets the titles by locale, used instead of {@link #name(String)} for players of these locales.
         *
         * @param translatedNames the titles, by locale
         * @return this builder
         */
        @NotNull Builder translatedNames(@NotNull Map<String, String> translatedNames);

        @Override
        @NotNull Builder conditionalName(@NotNull ConditionalName conditionalName);

        /**
         * Sets whether the inventory title is centered, see {@link ContainerMenu#isCenterName()}.
         *
         * @param centerName true to center the title
         * @return this builder
         */
        @NotNull Builder centerName(boolean centerName);

        /**
         * Sets whether players cannot close the menu themselves, see {@link ContainerMenu#isPreventClose()}. Give the
         * menu a button that closes it or opens another one.
         *
         * @param preventClose true to show the menu again when its player closes it
         * @return this builder
         * @since 1.2.0.0
         */
        @NotNull Builder preventClose(boolean preventClose);

        /**
         * Sets the number of slots of the inventory.
         *
         * @param size the number of slots
         * @return this builder
         */
        @NotNull Builder size(int size);

        /**
         * Returns the number of slots set so far.
         *
         * @return the number of slots
         */
        int size();

        /**
         * Sets the file the menu was loaded from.
         *
         * @param file the file, null for a menu built from code
         * @return this builder
         */
        @NotNull Builder file(@Nullable File file);

        /**
         * Sets the buttons of the menu, replacing the previous ones.
         *
         * @param buttons the buttons
         * @return this builder
         */
        @NotNull Builder buttons(@NotNull List<Button> buttons);

        /**
         * Returns the buttons set so far, which a {@link fr.maxlego08.menu.api.menu.MenuOption} can read to check what it loads.
         *
         * @return the buttons of the menu, unmodifiable
         */
        @NotNull List<Button> buttons();

        /**
         * Sets the patterns applied to the menu, in their order.
         *
         * @param patterns the patterns
         * @return this builder
         */
        @NotNull Builder patterns(@NotNull List<Pattern> patterns);

        /**
         * Sets the item put in every slot before the buttons.
         *
         * @param fillItem the fill item, null for none
         * @return this builder
         */
        @NotNull Builder fillItem(@Nullable FillItem fillItem);

        /**
         * Sets the default refresh interval of the buttons.
         *
         * @param updateInterval the interval, in milliseconds
         * @return this builder
         */
        @NotNull Builder updateInterval(int updateInterval);

        /**
         * Sets whether the player inventory is stored while the menu is open.
         *
         * @param clearInventory true to clear the player inventory
         * @return this builder
         */
        @NotNull Builder clearInventory(boolean clearInventory);

        /**
         * Sets how the player inventory is emptied when {@link #clearInventory(boolean)} is on.
         *
         * @param clearInventoryMode the mode
         * @return this builder
         */
        @NotNull Builder clearInventoryMode(@NotNull ClearInventoryMode clearInventoryMode);

        /**
         * Sets whether item pickups are cancelled while the menu is open.
         *
         * @param cancelItemPickup true to cancel them
         * @return this builder
         */
        @NotNull Builder cancelItemPickup(boolean cancelItemPickup);

        /**
         * Sets the menu's own settings.
         *
         * @param settings the settings, {@link MenuSettings#EMPTY} to keep the server's
         * @return this builder
         */
        @NotNull Builder settings(@NotNull MenuSettings settings);

        /**
         * Sets the placeholder that gives the name of the player the menu's placeholders are parsed for.
         *
         * @param placeholder the placeholder, {@code %player_name%} by default
         * @return this builder
         */
        @NotNull Builder targetPlayerNamePlaceholder(@NotNull String placeholder);

        /**
         * Sets the requirement checked before the menu opens.
         *
         * @param requirement the requirement, null for none
         * @return this builder
         */
        @NotNull Builder openRequirement(@Nullable Requirement requirement);

        /**
         * Sets the item that opens the menu when used.
         *
         * @param openWithItem the item, null for none
         * @return this builder
         */
        @NotNull Builder openWithItem(@Nullable OpenWithItem openWithItem);

        /**
         * Sets the actions run when the menu opens.
         *
         * @param actions the actions
         * @return this builder
         */
        @NotNull Builder openActions(@NotNull List<Action> actions);

        /**
         * Sets the actions run when the menu closes.
         *
         * @param actions the actions
         * @return this builder
         */
        @NotNull Builder closeActions(@NotNull List<Action> actions);

        /**
         * Sets the menu opened instead of this one for Bedrock players.
         *
         * @param replacement the replacement, null for none
         * @return this builder
         */
        @NotNull Builder replacement(@Nullable InventoryReplacement replacement);

        /**
         * Sets the animation of the inventory title.
         *
         * @param titleAnimation the animation, null for a static title
         * @return this builder
         */
        @NotNull Builder titleAnimation(@Nullable TitleAnimation titleAnimation);

        /**
         * Sets the animation played when the menu opens.
         *
         * @param animation the animation, null to show the menu at once
         * @return this builder
         */
        @NotNull Builder openAnimation(@Nullable SlotAnimationSettings animation);

        /**
         * Sets the animation played when the menu closes itself.
         *
         * @param animation the animation, null to close at once
         * @return this builder
         */
        @NotNull Builder closeAnimation(@Nullable SlotAnimationSettings animation);

        @Override
        <T> @NotNull Builder attribute(@NotNull MenuAttribute<T> attribute, @NotNull T value);

        /**
         * Builds the menu.
         *
         * @return the menu
         * @throws IllegalStateException when the builder already built
         */
        @NotNull ContainerMenu build();
    }

    /**
     * Creates a fill item that uses the item cache.
     *
     * @param item the fill item
     * @return a fill item using the cache
     */
    static @NotNull FillItem fill(@NotNull MenuItem item) {
        return new FillItem(item, true);
    }
}
