package fr.maxlego08.menu.api.menu.option;

import fr.maxlego08.menu.api.item.ItemStackSimilar;
import fr.maxlego08.menu.api.item.MenuItem;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;


/**
 * Represents an item and associated player actions that, when interacted with, trigger opening a specific menu.
 */
public class OpenWithItem {
    private final MenuItem menuItemStack;
    private final List<Action> actions;
    private final ItemStackSimilar itemStackSimilar;

    /**
     * Creates an item that opens a menu.
     *
     * @param menuItemStack    the item
     * @param actions          the interactions (left or right click, on a block or in the air) that open the menu
     * @param itemStackSimilar how the held item is compared to the built item
     */
    public OpenWithItem(@NotNull MenuItem menuItemStack,@NotNull List<Action> actions,@NotNull ItemStackSimilar itemStackSimilar) {
        this.menuItemStack = menuItemStack;
        this.actions = actions;
        this.itemStackSimilar = itemStackSimilar;
    }

    /**
     * Returns the item that opens the menu.
     *
     * @return the item
     */
    @NotNull
    public MenuItem getItemStack() {
        return this.menuItemStack;
    }

    /**
     * Returns the interactions that open the menu.
     *
     * @return the interactions
     */
    @NotNull
    public List<Action> getActions() {
        return this.actions;
    }

    /**
     * Returns how the held item is compared to the item of this menu.
     *
     * @return the comparison
     * @since 1.2.0.0
     */
    @NotNull
    public ItemStackSimilar getItemStackSimilar() {
        return this.itemStackSimilar;
    }

    /**
     * Tells whether an interaction opens the menu: its action is one of {@link #getActions()} and the held item is
     * similar to the item built for the player.
     *
     * @param event the interaction
     * @return true when the menu must open
     */
    public boolean shouldTrigger(@NotNull PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (item == null) {
            return false;
        }

        if (!this.actions.contains(event.getAction())) {
            return false;
        }

        ItemStack itemStackA = this.menuItemStack.build(event.getPlayer());
        if (itemStackA == null) {
            return false;
        }
        return this.itemStackSimilar.isSimilar(itemStackA, item);
    }

    /**
     * Writes this item to a section: {@code item}, {@code actions} and {@code type} when it is not {@code full}.
     *
     * @param section the {@code open-with-item} section
     */
    public void serialize(@NotNull ConfigurationSection section) {
        this.menuItemStack.serialize(section.createSection("item"));
        List<String> actionNames = new ArrayList<>(this.actions.size());
        for (Action action : this.actions) {
            actionNames.add(action.name());
        }
        section.set("actions", actionNames);
        if (!"full".equals(this.itemStackSimilar.getName())) section.set("type", this.itemStackSimilar.getName());
    }
}