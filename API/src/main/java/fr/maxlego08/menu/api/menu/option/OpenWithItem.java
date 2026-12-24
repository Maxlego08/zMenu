package fr.maxlego08.menu.api.menu.option;

import fr.maxlego08.menu.api.config.SectionSerializable;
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
    private final boolean convert;
    private final boolean usable;
    private final boolean liveText;

    /**
     * Creates an item that opens a menu.
     *
     * @param menuItemStack    the item
     * @param actions          the interactions (left or right click, on a block or in the air) that open the menu
     * @param itemStackSimilar how the held item is compared to the built item
     */
    public OpenWithItem(@NotNull MenuItem menuItemStack,@NotNull List<Action> actions,@NotNull ItemStackSimilar itemStackSimilar) {
        this(menuItemStack, actions, itemStackSimilar, true, false, true);
    }

    /**
     * Creates an item that opens a menu.
     *
     * @param menuItemStack    the item
     * @param actions          the interactions (left or right click, on a block or in the air) that open the menu
     * @param itemStackSimilar how a held item without the tag of zMenu is compared to the built item
     * @param convert          whether such an item gets the tag on its first click
     * @param usable           whether a tagged item can still be placed, eaten, thrown or used in a craft
     * @param liveText         whether the placeholders of the name and the lore stay up to date once the item is given
     * @since 1.2.0.0
     */
    public OpenWithItem(@NotNull MenuItem menuItemStack, @NotNull List<Action> actions, @NotNull ItemStackSimilar itemStackSimilar, boolean convert, boolean usable,
                        boolean liveText) {
        this.menuItemStack = menuItemStack;
        this.actions = actions;
        this.itemStackSimilar = itemStackSimilar;
        this.convert = convert;
        this.usable = usable;
        this.liveText = liveText;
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
     * Returns whether an item recognised by its look gets the tag of zMenu on its first click. It then opens the menu
     * whatever its text becomes. Only done with the comparison {@code full}, for an item with a name, a lore or a model.
     *
     * @return true to tag it
     * @since 1.2.0.0
     */
    public boolean isConvert() {
        return this.convert;
    }

    /**
     * Returns whether a tagged item can still be used as any other item.
     *
     * @return true when it can be placed, eaten, thrown or used in a craft
     * @since 1.2.0.0
     */
    public boolean isUsable() {
        return this.usable;
    }

    /**
     * Returns whether the placeholders of the name and the lore stay up to date once the item is given. When they do not,
     * the item keeps the text it was given with.
     *
     * @return true by default
     * @since 1.2.0.0
     */
    public boolean isLiveText() {
        return this.liveText;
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
     * Writes this item to a section: {@code item}, {@code actions}, and the other options when they are not the default.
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
        if (this.itemStackSimilar instanceof SectionSerializable options) options.serialize(section);
        if (!this.convert) section.set("convert", false);
        if (this.usable) section.set("usable", true);
        if (!this.liveText) section.set("live-text", false);
    }
}