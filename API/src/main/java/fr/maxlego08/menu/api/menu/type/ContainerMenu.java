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
     * @return the type that built this menu
     */
    @Contract(pure = true)
    @NotNull MenuType menuType();

    /**
     * @return the number of slots of the inventory
     */
    @Contract(pure = true)
    int size();

    /**
     * @return the Bukkit inventory the menu is shown in
     */
    @Contract(pure = true)
    @NotNull InventoryType getType();

    /**
     * @return the buttons of the menu, without the ones of its patterns, unmodifiable
     */
    @Contract(pure = true)
    @NotNull Collection<Button> getButtons();

    /**
     * @param type a button class
     * @param <T>  the button type
     * @return the buttons of this type, without the ones of the patterns
     */
    @NotNull <T extends Button> List<T> getButtons(@NotNull Class<T> type);

    /**
     * @return the patterns of the menu, unmodifiable
     */
    @Contract(pure = true)
    @NotNull Collection<Pattern> getPatterns();

    /**
     * @param player the player the pages are counted for (pagination buttons may depend on them)
     * @return the number of pages, at least 1
     */
    int maxPage(@NotNull Player player);

    /**
     * @param page a page, from 1
     * @return the buttons of the menu shown on this page; a player inventory button counts the 36 slots of the player
     * inventory as its page
     */
    @NotNull List<Button> buttonsOn(int page);

    /**
     * @param pattern a pattern of this menu
     * @param page    a page, from 1
     * @return the buttons of the pattern shown on this page
     */
    @NotNull List<Button> patternButtonsOn(@NotNull Pattern pattern, int page);

    /**
     * @return the item put in every slot before the buttons, null for none
     */
    @Contract(pure = true)
    @Nullable FillItem fillItem();

    /**
     * @return the default refresh interval of the buttons, in milliseconds
     */
    @Contract(pure = true)
    int getUpdateInterval();

    /**
     * @return the item that opens this menu when used, null for none
     */
    @Contract(pure = true)
    @Nullable OpenWithItem getOpenWithItem();

    /**
     * @return true when the player's inventory is stored while the menu is open
     */
    @Contract(pure = true)
    boolean clearInventory();

    /**
     * @return how the player inventory is emptied while the menu is open, when {@link #clearInventory()}
     */
    @Contract(pure = true)
    @NotNull ClearInventoryMode getClearInventoryMode();

    @Contract(pure = true)
    boolean shouldCancelItemPickup();

    /**
     * @return the settings written in the {@code settings} section of this menu, {@link MenuSettings#EMPTY} to keep
     * the server's
     */
    @Override
    @Contract(pure = true)
    @NotNull MenuSettings getSettings();

    /**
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

    @Contract(pure = true)
    @Nullable TitleAnimation getTitleAnimation();

    /**
     * @return the animation played when the menu opens, null to show it at once
     */
    @Contract(pure = true)
    @Nullable SlotAnimationSettings getSlotAnimation();

    /**
     * @return the animation played when the menu closes itself, null to close at once
     */
    @Contract(pure = true)
    @Nullable SlotAnimationSettings getCloseAnimation();

    /**
     * Checks the open requirement, stores the player inventory and runs the open actions. Called by the view before it
     * is built.
     */
    @NotNull InventoryResult openInventory(@NotNull Player player, @NotNull MenuView view);

    /**
     * Called by the view once it is shown.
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
     * @return a builder holding every value of this menu, to build a changed copy
     */
    @Contract(pure = true)
    @NotNull Builder toBuilder();

    /**
     * Builds a {@link ContainerMenu}. Get one from {@link fr.maxlego08.menu.api.menu.MenuService#newContainerMenu} or
     * {@link #toBuilder()}. A builder builds once.
     */
    interface Builder extends MenuOptionTarget {

        @NotNull MenuType menuType();

        @NotNull Builder key(@NotNull Key key);

        @NotNull Builder name(@NotNull String name);

        @NotNull Builder translatedNames(@NotNull Map<String, String> translatedNames);

        @Override
        @NotNull Builder conditionalName(@NotNull ConditionalName conditionalName);

        @NotNull Builder size(int size);

        int size();

        @NotNull Builder file(@Nullable File file);

        @NotNull Builder buttons(@NotNull List<Button> buttons);

        @NotNull Builder patterns(@NotNull List<Pattern> patterns);

        @NotNull Builder fillItem(@Nullable FillItem fillItem);

        @NotNull Builder updateInterval(int updateInterval);

        @NotNull Builder clearInventory(boolean clearInventory);

        @NotNull Builder clearInventoryMode(@NotNull ClearInventoryMode clearInventoryMode);

        @NotNull Builder cancelItemPickup(boolean cancelItemPickup);

        @NotNull Builder settings(@NotNull MenuSettings settings);

        @NotNull Builder targetPlayerNamePlaceholder(@NotNull String placeholder);

        @NotNull Builder openRequirement(@Nullable Requirement requirement);

        @NotNull Builder openWithItem(@Nullable OpenWithItem openWithItem);

        @NotNull Builder openActions(@NotNull List<Action> actions);

        @NotNull Builder closeActions(@NotNull List<Action> actions);

        @NotNull Builder replacement(@Nullable InventoryReplacement replacement);

        @NotNull Builder titleAnimation(@Nullable TitleAnimation titleAnimation);

        @NotNull Builder openAnimation(@Nullable SlotAnimationSettings animation);

        @NotNull Builder closeAnimation(@Nullable SlotAnimationSettings animation);

        @Override
        <T> @NotNull Builder attribute(@NotNull MenuAttribute<T> attribute, @NotNull T value);

        /**
         * @return the menu
         * @throws IllegalStateException when the builder already built
         */
        @NotNull ContainerMenu build();
    }

    /**
     * @param item the fill item
     * @return a fill item using the cache
     */
    static @NotNull FillItem fill(@NotNull MenuItem item) {
        return new FillItem(item, true);
    }
}
