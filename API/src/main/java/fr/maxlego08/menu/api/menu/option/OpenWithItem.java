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

    public OpenWithItem(@NotNull MenuItem menuItemStack,@NotNull List<Action> actions,@NotNull ItemStackSimilar itemStackSimilar) {
        this.menuItemStack = menuItemStack;
        this.actions = actions;
        this.itemStackSimilar = itemStackSimilar;
    }

    @NotNull
    public MenuItem getItemStack() {
        return this.menuItemStack;
    }

    @NotNull
    public List<Action> getActions() {
        return this.actions;
    }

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