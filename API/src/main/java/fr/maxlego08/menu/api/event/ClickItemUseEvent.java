package fr.maxlego08.menu.api.event;

import fr.maxlego08.menu.api.item.click.ClickTarget;
import fr.maxlego08.menu.api.menu.Menu;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Called when a player clicks with an item that opens a menu ({@code open-with-item}) or runs actions (the
 * {@code on-click} mechanic of a custom item), before its requirements are checked. Not called during its cooldown.
 *
 * <p>When cancelled, the item does nothing and no cooldown starts. The click itself stays refused to the server when the
 * item refuses it, so an item that opens a menu is still not placed.</p>
 *
 * @since 1.2.0.0
 */
public class ClickItemUseEvent extends CancelledMenuEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final ItemStack itemStack;
    private final EquipmentSlot hand;
    private final ClickType click;
    private final ClickTarget target;
    private final Menu menu;
    private final String itemId;

    /**
     * Creates the event.
     *
     * @param player    the player who clicks
     * @param itemStack the item in the hand
     * @param hand      the hand
     * @param click     the click
     * @param target    what is clicked: the air, a block or an entity
     * @param menu      the menu to open, null when the item runs actions
     * @param itemId    the id of the custom item, null when it is not one
     */
    public ClickItemUseEvent(@NotNull Player player, @NotNull ItemStack itemStack, @NotNull EquipmentSlot hand, @NotNull ClickType click,
                             @NotNull ClickTarget target, @Nullable Menu menu, @Nullable String itemId) {
        this.player = player;
        this.itemStack = itemStack;
        this.hand = hand;
        this.click = click;
        this.target = target;
        this.menu = menu;
        this.itemId = itemId;
    }

    /**
     * Returns the player who clicks.
     *
     * @return the player
     */
    @Contract(pure = true)
    public @NotNull Player getPlayer() {
        return this.player;
    }

    /**
     * Returns the item in the hand.
     *
     * @return a copy of the item
     */
    @Contract(pure = true)
    public @NotNull ItemStack getItemStack() {
        return this.itemStack.clone();
    }

    /**
     * Returns the hand that holds the item.
     *
     * @return {@link EquipmentSlot#HAND} or {@link EquipmentSlot#OFF_HAND}
     */
    @Contract(pure = true)
    public @NotNull EquipmentSlot getHand() {
        return this.hand;
    }

    /**
     * Returns the click.
     *
     * @return {@code LEFT} or {@code RIGHT}, {@code SHIFT_LEFT} or {@code SHIFT_RIGHT} for a player who sneaks
     */
    @Contract(pure = true)
    public @NotNull ClickType getClick() {
        return this.click;
    }

    /**
     * Returns what is clicked.
     *
     * @return {@link ClickTarget#AIR}, {@link ClickTarget#BLOCK} or {@link ClickTarget#ENTITY}
     */
    @Contract(pure = true)
    public @NotNull ClickTarget getTarget() {
        return this.target;
    }

    /**
     * Returns the menu the item opens.
     *
     * @return the menu, or null when the item runs the actions of its {@code on-click} mechanic
     */
    @Contract(pure = true)
    public @Nullable Menu getMenu() {
        return this.menu;
    }

    /**
     * Returns the id of the custom item.
     *
     * @return the id, or null when the item is not a custom item
     */
    @Contract(pure = true)
    public @Nullable String getItemId() {
        return this.itemId;
    }

    /**
     * Returns the handler list of this event, as required by Bukkit.
     *
     * @return the handler list
     */
    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }
}
