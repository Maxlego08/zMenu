package fr.maxlego08.menu.view;

import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.common.utils.ZUtils;
import fr.maxlego08.menu.api.animation.slot.*;
import fr.maxlego08.menu.api.animation.slot.settings.idle.ButtonIdleAnimation;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.configuration.ZMenuSettings;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.menu.view.PlacedItem;
import fr.maxlego08.menu.api.menu.view.SlotRef;
import fr.maxlego08.menu.api.requirement.RefreshRequirement;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.api.scheduler.MenuTask;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.common.utils.LoreWrapping;
import fr.maxlego08.menu.common.utils.TooltipCentering;

import fr.maxlego08.menu.zcore.logger.Logger;
import fr.robie.minimessageflow.Template;
import fr.robie.minimessageflow.TemplateList;
import fr.robie.minimessageflow.Values;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Builds the buttons of a {@link ContainerMenuView}: the button to show (else buttons, permissions, custom renders),
 * the item placed in each slot with its clicks, and the refresh of a slot's item by its timer.
 */
final class ButtonRenderer extends ZUtils {
    private static final ClassValue<Boolean> BUILDS_CONFIGURED_TEXT = new ClassValue<>() {
        @Override
        protected Boolean computeValue(@NotNull Class<?> type) {
            return buildsConfiguredText(type);
        }
    };

    private final ContainerMenuView view;

    ButtonRenderer(@NotNull ContainerMenuView view) {
        this.view = view;
    }

    void buildButton(Button button, @NonNull Placeholders placeholders) {
        if (button == null) {
            return;
        }
        final Player targetPlayer = this.view.getTargetPlayer();

        this.view.perfDebug.start("getDisplayButton." + button.getName());
        button = button.getDisplayButton(this.view, targetPlayer);
        this.view.perfDebug.end();
        if (button == null) {
            return;
        }

        if (button.hasPermission()) {
            this.view.perfDebug.start("checkPermission." + button.getName());
            boolean hasPermission = button.checkPermission(targetPlayer, this.view, placeholders);
            this.view.perfDebug.end();

            if (!hasPermission) {
                if (button.hasElseButton()) {
                    Button elseButton = button.getElseButton();
                    this.buildButton(elseButton, placeholders);
                }
            } else {
                this.render(button, targetPlayer, placeholders);
            }

        } else {
            this.render(button, targetPlayer, placeholders);
        }
    }

    private void render(Button button, Player targetPlayer, Placeholders placeholders) {
        if (!button.hasCustomRender()) {
            this.displayButton(button, placeholders);
            return;
        }
        this.onViewThread(() -> {
            this.view.perfDebug.start("onRender." + button.getName());
            button.onRender(targetPlayer, this.view);
            this.view.perfDebug.end();
        });
    }

    /**
     * Runs a write now, or queues it in the render plan while an asynchronous opening is being built.
     */
    private void onViewThread(Runnable write) {
        RenderPlan plan = this.view.renderPlan;
        if (plan != null) plan.add(write);
        else write.run();
    }

    void displayButton(@NotNull Button button, @NotNull Placeholders placeholders) {
        final Player targetPlayer = this.view.getTargetPlayer();
        if (button.hasSpecialRender()) {
            this.onViewThread(() -> {
                this.view.perfDebug.start("specialRender." + button.getName());
                button.onRender(targetPlayer, this.view);
                this.view.perfDebug.end();
            });
            return;
        }

        this.view.perfDebug.start("getRealSlot." + button.getName());
        int slot = button.getRealSlot(this.view.inventorySize(), this.view.page);
        this.view.perfDebug.end();

        RenderPlan plan = this.view.renderPlan;
        if (plan == null) {
            this.displayFinalButton(button, placeholders, slot);
            return;
        }

        ItemStack itemStack = this.buildItem(button, targetPlayer, placeholders);
        if (itemStack != null) plan.add(() -> this.placeButton(button, placeholders, itemStack, slot));
    }

    void displayFinalButton(@NotNull Button button, @NotNull Placeholders placeholders, int... slots) {
        ItemStack itemStack = this.buildItem(button, this.view.getTargetPlayer(), placeholders);
        if (itemStack != null) this.placeButton(button, placeholders, itemStack, slots);
    }

    /**
     * Builds the item of a button. Safe off the player's thread, where an asynchronous opening calls it.
     *
     * @return the item, null when the button built none
     */
    private ItemStack buildItem(Button button, Player targetPlayer, Placeholders placeholders) {
        this.view.perfDebug.start("getCustomItemStack." + button.getName());
        ItemStack itemStack = button.getCustomItemStack(targetPlayer, button.isUseCache(), placeholders);
        this.view.perfDebug.end();
        if (itemStack == null) {
            Logger.info("The button " + button.getName() + " of " + this.view.inventory.getFileName() + " built no item, it is not shown", Logger.LogType.ERROR);
        }
        return itemStack;
    }

    /**
     * Places the built item of a button in its slots, with its click handlers, refresh timer and idle animation. A slot
     * that showed another button first drops that button's refresh timer and idle animation. On the player's thread.
     */
    private void placeButton(Button button, Placeholders placeholders, ItemStack itemStack, int... slots) {
        final Player targetPlayer = this.view.getTargetPlayer();
        int maxSlotSize = button.isPlayerInventory() ? 36 : this.view.inventorySize();

        if (button.getPlayerHead() != null && itemStack.getItemMeta() instanceof SkullMeta) {
            ItemStack headItem = itemStack.clone();
            this.view.plugin.getScheduler().runAsync(w -> {
                var updatedItemStack = this.view.plugin.getItemStackService().applyPlayerHead(headItem, button, targetPlayer, placeholders);
                this.view.plugin.getScheduler().runAtEntity(this.view.player, w2 -> {
                    if (this.view.isClosed()) return;
                    for (int slot : slots) {
                        if (slot < 0 || slot >= maxSlotSize) continue;

                        int animationSlot = this.view.toAnimationSlot(button.isPlayerInventory(), slot);
                        if (this.view.slotStates.get(animationSlot).button() != button) continue;

                        if (!this.view.slotAnimator.replaceItemToReveal(animationSlot, updatedItemStack)) {
                            this.view.updateItem(button.isPlayerInventory(), slot, updatedItemStack, true);
                        }
                    }
                });
            });
        }

        List<Integer> idleSlots = new ArrayList<>(slots.length);

        for (int slot : slots) {
            if (slot < 0) {
                Logger.info("slot is negative ! (" + slot + ") Button: " + button.getName() + " in inventory " + this.view.inventory.getFileName(), Logger.LogType.ERROR);
                continue;
            }

            if (slot >= maxSlotSize) {
                Logger.info("slot is out of range ! (" + slot + ") Button: " + button.getName() + " in inventory " + this.view.inventory.getFileName(), Logger.LogType.ERROR);
                continue;
            }

            SlotRef slotRef = SlotRef.of(button.isPlayerInventory(), slot);
            int animationSlot = this.view.toAnimationSlot(button.isPlayerInventory(), slot);
            Button previous = this.view.slotStates.get(animationSlot).button();
            if (previous != null && previous != button) this.view.cancel(slotRef);

            this.view.perfDebug.start("addItem." + button.getName() + "[" + slot + "]");
            PlacedItem itemButton = this.view.addItem(button.isPlayerInventory(), slot, button.isDraggable() ? this.view.markItem(itemStack.clone()) : itemStack);
            this.view.perfDebug.end();
            if (itemButton == null) continue;

            this.view.slotStates.get(animationSlot).button(button);

            if (button.isClickable()) {
                itemButton.setClick(event -> {
                    event.setCancelled(true);
                    if (this.view.setting(ZMenuSettings.DISABLE_DOUBLE_CLICK) && event.getClick() == ClickType.DOUBLE_CLICK) return;
                    if (!this.isClickTypeAllowed(button, event.getClick())) return;

                    button.onClick(this.view.player, event, this.view, slot, placeholders.child());

                    Button refreshed = null;
                    if (button.isRefreshOnClick()) {
                        refreshed = button.getMasterParentButton();
                        this.view.cancel(slotRef);
                        this.buildButton(refreshed, placeholders);
                    }

                    for (Button updatedButton : this.view.updatedButtons) {
                        if (updatedButton != refreshed) this.buildButton(updatedButton, placeholders);
                    }
                });
                itemButton.setLeftClick(event -> button.onLeftClick(this.view.player, event, this.view, slot));
                itemButton.setRightClick(event -> button.onRightClick(this.view.player, event, this.view, slot));
                itemButton.setMiddleClick(event -> button.onMiddleClick(this.view.player, event, this.view, slot));
            }

            if (button.isDraggable()) {
                this.view.setDisablePlayerInventoryClick(false);
            }

            idleSlots.add(animationSlot);

            if (button.hasRefreshRequirement() || button.isUpdated()) {
                RefreshRequirement refreshRequirement = button.hasRefreshRequirement() ? button.getRefreshRequirement() : null;
                this.view.perfDebug.start("refreshCheck." + button.getName() + "[" + slot + "]");
                boolean needRefresh = refreshRequirement != null && refreshRequirement.needRefresh(MenuContext.of(this.view, this.view.player, button, new Placeholders(), MenuTrigger.RENDER));
                this.view.perfDebug.end();

                if (needRefresh || button.isUpdated()) {
                    long interval = refreshRequirement != null ? refreshRequirement.getUpdateInterval() : this.view.inventory.getUpdateInterval();
                    ItemStack slotItem = itemStack.clone();
                    MenuTask timerTask = this.view.plugin.getScheduler().runAtEntityTimer(this.view.player, () -> {
                        if (this.view.isClosed()) {
                            this.view.slotStates.cancelTimers();
                            return;
                        }

                        if (this.view.slotAnimator.slotsOwnedByAnimation.contains(animationSlot)) {
                            return;
                        }

                        if (refreshRequirement != null && refreshRequirement.canRefresh(MenuContext.of(this.view, this.view.player, button, new Placeholders(), MenuTrigger.RENDER))) {
                            this.view.cancel(slotRef);
                            this.updateItemMeta(slotItem, button, refreshRequirement, slotRef, placeholders);
                        } else if (button.isUpdated()) {
                            this.handleUpdatedButton(button, slotItem, slotRef, placeholders);
                        }
                    }, interval, interval, TimeUnit.MILLISECONDS);

                    this.view.slotStates.get(animationSlot).replaceTimer(timerTask);
                }
            }
        }

        ButtonIdleAnimation idleAnimation = button.getIdleAnimation();
        if (idleAnimation != null && !idleSlots.isEmpty()) {
            this.view.idleAnimator.start(idleAnimation, idleSlots, itemStack, button.isUseCache());
        }
    }

    /**
     * Refreshes the text of a slot's item, a copy owned by the slot, and places it through {@link #updateItem} so the
     * player inventory, anti-dupe and the listeners are handled like when it was placed.
     */
    private void updateItemMeta(ItemStack itemStack, Button button, RefreshRequirement refreshRequirement, SlotRef slot, @NotNull Placeholders placeholders) {
        boolean updated = this.applyMetaUpdates(button, itemStack, refreshRequirement.isRefreshLore(), refreshRequirement.isRefreshName(), slot, placeholders);
        if (!updated) {
            return;
        }

        this.view.updateItem(slot.playerInventory(), slot.index(), itemStack, true);

        if (refreshRequirement.isRefreshButton()) {
            this.buildButton(button.getMasterParentButton(), placeholders);
        }
    }

    private void handleUpdatedButton(Button button, ItemStack itemStack, SlotRef slot, @NotNull Placeholders placeholders) {
        Button masterButton = button.getMasterParentButton();

        if (button.isUpdatedMasterButton()) {
            this.view.cancel(slot);
            this.buildButton(masterButton, placeholders);
            return;
        }

        if (!this.applyMetaUpdates(button, itemStack, true, true, slot, placeholders)) {
            return;
        }

        this.view.updateItem(slot.playerInventory(), slot.index(), itemStack, true);
    }

    private boolean applyMetaUpdates(Button button, ItemStack itemStack, boolean refreshLore, boolean refreshName, SlotRef slot, @NotNull Placeholders placeholders) {
        final Player targetPlayer = this.view.getTargetPlayer();
        if (targetPlayer == null) {
            return false;
        }

        if (targetPlayer == this.view.player && button.getItemStack() instanceof MenuItem menuItemStack && BUILDS_CONFIGURED_TEXT.get(button.getClass())) {
            return this.renderMetaUpdates(menuItemStack, this.view.plugin.getMetaUpdater(), itemStack, refreshLore, refreshName, this.view.toAnimationSlot(slot.playerInventory(), slot.index()),
                    placeholders);
        }

        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta == null) {
            return false;
        }

        if (refreshLore) {
            List<String> lore = button.buildLore(targetPlayer);
            if (!lore.isEmpty()) {
                MetaUpdater metaUpdater = this.view.plugin.getMetaUpdater();
                metaUpdater.updateLoreComponents(itemMeta, LoreWrapping.wrap(metaUpdater.formatLore(this.papi(lore, targetPlayer, false)), button.getItemStack().getLoreWrap()),
                        button.getItemStack().getLoreType());
            }
        }

        if (refreshName) {
            String displayName = button.buildDisplayName(targetPlayer);
            if (displayName != null) {
                this.view.plugin.getMetaUpdater().updateDisplayName(itemMeta, this.papi(displayName, targetPlayer, false), targetPlayer);
            }
        }

        if (button.getItemStack() instanceof MenuItem menuItem) {
            TooltipCentering.apply(itemMeta, menuItem.isCenterName(), menuItem.isCenterLore());
        }
        itemStack.setItemMeta(itemMeta);
        return true;
    }

    /**
     * Refreshes an item's name and lore from its compiled templates. The values remember their renders, so a render
     * with the same values gives the same components: when both are the slot's last ones, nothing is sent, and the
     * item's meta, a copy, is only read when they changed.
     *
     * @return whether the item changed and must be set again
     */
    private boolean renderMetaUpdates(MenuItem menuItemStack, MetaUpdater metaUpdater, ItemStack itemStack,
                                      boolean refreshLore, boolean refreshName, int slot, Placeholders placeholders) {
        Values values = placeholders.values();
        if (!values.remembersRenders()) {
            values.rememberRenders(true);
        }

        String locale = this.findPlayerLocale(this.view.player);
        Template nameTemplate = refreshName ? menuItemStack.getDisplayNameTemplate(locale) : null;
        TemplateList loreTemplate = refreshLore ? menuItemStack.getLoreTemplate(locale) : TemplateList.of(List.of());
        Component name = nameTemplate != null ? nameTemplate.render(values, this.view.player) : null;
        List<Component> lore = !loreTemplate.isEmpty() ? loreTemplate.render(values, this.view.player) : null;

        SlotState state = this.view.slotStates.get(slot);
        RenderedMeta last = state.renderedMeta();
        if (last != null && last.same(name, lore)) {
            return false;
        }
        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta == null) {
            return false;
        }
        state.renderedMeta(new RenderedMeta(name, lore));

        if (name != null) {
            metaUpdater.updateDisplayName(itemMeta, name);
        }
        if (lore != null) {
            metaUpdater.updateLoreComponents(itemMeta, LoreWrapping.wrap(lore, menuItemStack.getLoreWrap()), menuItemStack.getLoreType());
        }
        TooltipCentering.apply(itemMeta, menuItemStack.isCenterName(), menuItemStack.isCenterLore());
        itemStack.setItemMeta(itemMeta);
        return true;
    }

    /**
     * Whether a button class keeps {@link Button#buildLore} and {@link Button#buildDisplayName}: its item's own text is
     * then what a refresh shows, and its compiled templates can render it.
     */
    private static boolean buildsConfiguredText(Class<?> type) {
        try {
            return type.getMethod("buildLore", Player.class).getDeclaringClass() == Button.class
                    && type.getMethod("buildDisplayName", Player.class).getDeclaringClass() == Button.class;
        } catch (NoSuchMethodException exception) {
            return false;
        }
    }

    private boolean isClickTypeAllowed(Button button, ClickType clickType) {
        if (!this.view.setting(ZMenuSettings.ENFORCE_CLICK_TYPES)) return true;

        if (this.view.setting(ZMenuSettings.ALL_CLICKS_TYPE).contains(clickType)) return true;

        List<Requirement> requirements = button.getClickRequirements();
        if (requirements != null) {
            for (Requirement requirement : requirements) {
                if (requirement.getClickTypes().contains(clickType)) return true;
            }
        }

        return false;
    }
}
