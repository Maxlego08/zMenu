package fr.maxlego08.menu.button.buttons;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.button.type.ItemDragButton;
import fr.maxlego08.menu.api.item.dupe.DupeManager;
import fr.maxlego08.menu.api.menu.view.MenuView;
import fr.maxlego08.menu.api.item.ItemStackSimilar;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.rule.Rule;
import fr.maxlego08.menu.api.scheduler.MenuScheduler;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.rules.ZRuleContext;
import fr.maxlego08.menu.view.BaseMenuView;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ZItemDragButton extends ItemDragButton {

    private final DupeManager dupeManager;
    private final MenuScheduler scheduler;
    //Check item section
    private boolean enableCheckItem = false;

    private MenuItem checkItems;
    private ItemStackSimilar itemStackSimilar;

    private Rule rule;

    //Error item section
    private boolean enableErrorItem = false;
    private MenuItem errorItems;
    private boolean useErrorItemCache = true;
    private final Map<UUID, Map<Integer, Boolean>> activeTasks = new ConcurrentHashMap<>();
    private int ticks;

    public ZItemDragButton(@NotNull MenuPlugin plugin) {
        super();
        this.dupeManager = plugin.getDupeManager();
        this.scheduler = plugin.getScheduler();
    }

    public void setCheckItem(MenuItem menuItemStack, ItemStackSimilar itemStackSimilar) {
        this.enableCheckItem = true;
        this.checkItems = menuItemStack;
        this.itemStackSimilar = itemStackSimilar;
    }

    public void setErrorItem(MenuItem menuItemStack, int ticks, boolean useCache) {
        this.enableErrorItem = true;
        this.errorItems = menuItemStack;
        this.ticks = ticks;
        this.useErrorItemCache = useCache;
    }

    public void setRule(Rule rule) {
        this.enableCheckItem = true;
        this.rule = rule;
    }

    @Override
    protected void serializeProperties(@NotNull ConfigurationSection section) {
        section.set("type", "item_drag");
        if (this.checkItems != null) {
            ConfigurationSection checkSection = section.createSection("check-item");
            this.checkItems.serialize(checkSection.createSection("item"));
            if (this.itemStackSimilar != null && !"full".equals(this.itemStackSimilar.getName())) {
                checkSection.set("type", this.itemStackSimilar.getName());
            }
        }
        if (this.enableErrorItem) {
            ConfigurationSection errorSection = section.createSection("error-item");
            this.errorItems.serialize(errorSection.createSection("item"));
            if (this.ticks != 20) errorSection.set("duration", this.ticks);
            if (!this.useErrorItemCache) errorSection.set("use-cache", false);
        }
        if (this.rule != null) section.createSection("rule", this.rule.serialize());
    }

    @Override
    public boolean isRefreshOnDrag(){
        return true;
    }

    @Override
    public boolean isDraggable() {
        return true;
    }

    @Override
    public boolean hasCustomRender() {
        return true;
    }

    private boolean isShown(@NotNull MenuView inventoryEngine) {
        return inventoryEngine.getPage() == this.getPage() || this.isPermanent();
    }

    private int inventorySlot(@NotNull MenuView inventoryEngine, int slot) {
        return this.isPermanent() ? slot : slot - ((this.getPage() - 1) * inventoryEngine.getInventory().getSize());
    }

    @Override
    public void onRender(Player player, MenuView inventoryEngine) {
        if (this.isShown(inventoryEngine)) {
            int[] slots = this.getSlots().stream()
                    .map(slot -> this.inventorySlot(inventoryEngine, slot))
                    .filter(slot -> {
                        ItemStack item = inventoryEngine.getInventory().getItem(slot);
                        return item == null || item.getType() == Material.AIR || this.dupeManager.isDupeItem(item);
                    })
                    .mapToInt(Integer::intValue)
                    .toArray();
            if (this.getItemStack() != null)
                inventoryEngine.displayFinalButton(this, new Placeholders(), slots);
        }
    }

    @Override
    public void onInventoryClose(@NonNull Player player, @NonNull MenuView inventory) {
        this.activeTasks.remove(player.getUniqueId());
        if (!this.isShown(inventory)) return;
        Inventory menuInventory = inventory.getInventory();
        if (menuInventory == null) return;
        this.slots.forEach(buttonSlot -> {
            int slot = this.inventorySlot(inventory, buttonSlot);
            if (slot < 0 || slot >= menuInventory.getSize()) return;
            ItemStack itemStack = menuInventory.getItem(slot);

            if (itemStack == null || itemStack.getType() == Material.AIR) {
                return;
            }

            if (this.dupeManager.isDupeItem(itemStack)) {
                return;
            }

            menuInventory.setItem(slot, null);
            if (player.isDead()) {
                player.getWorld().dropItemNaturally(player.getLocation(), itemStack);
                return;
            }
            Map<Integer, ItemStack> leftovers = player.getInventory().addItem(itemStack);
            if (!leftovers.isEmpty()) {
                leftovers.values().forEach(leftover -> {
                    player.getWorld().dropItemNaturally(player.getLocation(), leftover);
                });
            }
        });
    }

    @Override
    public void onClick(@NonNull Player player, @NonNull InventoryClickEvent event, @NonNull MenuView inventoryEngine, int slot, @NonNull Placeholders placeholders) {

        ItemStack clickedItem = event.getCurrentItem();
        ItemStack cursorItem = event.getCursor();

        if (clickedItem == null || clickedItem.getType() == Material.AIR || inventoryEngine.isClosed()) {
            return;
        }

        if (!this.dupeManager.isDupeItem(clickedItem)){

            if (this.isAirItem(cursorItem)) {
                if (!isTakeOut(event.getAction())) return;
                event.setCancelled(false);
                this.refreshInventory(inventoryEngine, player, placeholders);
                return;
            } else {
                if (!this.enableCheckItem) {
                    event.setCancelled(false);
                    return;
                }
                boolean isSuccess = this.isSuccess(player, cursorItem);
                if (isSuccess) {
                    event.setCancelled(false);
                }
            }
            return;
        }

        if (this.isAirItem(cursorItem)) {
            return;
        }

        if (!this.enableCheckItem){
            return;
        }

        boolean isSuccess = this.isSuccess(player, cursorItem);

        if (isSuccess){
            if (this.dupeManager.isDupeItem(clickedItem)){
                event.setCurrentItem(new ItemStack(Material.AIR));
            }
            event.setCancelled(false);
            this.refreshInventory(inventoryEngine, player, placeholders);
        }

        /*
        Credits Maxlego08
        */
        if (!isSuccess & this.enableErrorItem) {
            this.errorItems(inventoryEngine, player, slot, placeholders);
        }
    }

    /**
     * Whether a click with an empty cursor only takes the player's item out of the slot. A hotbar or offhand swap
     * would also put an item in, which must go through the check of the cursor.
     */
    private static boolean isTakeOut(@NotNull InventoryAction action) {
        return switch (action) {
            case PICKUP_ALL, PICKUP_HALF, PICKUP_ONE, PICKUP_SOME, MOVE_TO_OTHER_INVENTORY -> true;
            default -> false;
        };
    }

    private boolean isSuccess(@NotNull Player player, @NotNull ItemStack itemStack){
        return (this.rule == null || this.rule.matches(new ZRuleContext(itemStack))) && (this.itemStackSimilar == null || this.itemStackSimilar.isSimilar(itemStack, this.checkItems.build(player)));
    }

    protected void refreshInventory(@NotNull MenuView inventoryEngine,@NotNull Player player,@NotNull Placeholders placeholders){
        this.scheduler.runAtEntityLater(player, () -> {
            if (inventoryEngine.isClosed()) return;
            for (Button button : inventoryEngine.getButtons()) {
                if (button.isRefreshOnDrag())
                    inventoryEngine.buildButton(button, placeholders);
            }
        }, 2);
    }

    /***
     * Credits Maxlego08
     * */
    protected void errorItems(@NotNull MenuView inventoryEngine,@NotNull Player player, int slot, @NonNull Placeholders placeholders){
        UUID playerUUID = player.getUniqueId();
        this.activeTasks.putIfAbsent(playerUUID, new HashMap<>()); // Initialiser la map pour ce joueur
        Map<Integer, Boolean> playerTasks = this.activeTasks.get(playerUUID);

        // Vérifier si une tâche est déjà active pour ce joueur et ce slot
        if (playerTasks.getOrDefault(slot, false)) {
            return; // Une tâche est déjà en cours pour ce slot
        }

        // Marquer la tâche comme active
        playerTasks.put(slot, true);

        ItemStack errorItem = this.errorItems.build(player, this.useErrorItemCache, placeholders).clone();
        inventoryEngine.addItem(slot, inventoryEngine instanceof BaseMenuView view ? view.markItem(errorItem) : this.dupeManager.protectItem(errorItem));

        this.scheduler.runAtEntityLater(player, w -> {

            try {
                Inventory topInventory = player.getOpenInventory().getTopInventory();
                if (topInventory.getHolder() instanceof MenuView && topInventory.getHolder().equals(inventoryEngine)) {
                    inventoryEngine.displayFinalButton(this, placeholders, slot);
                }
            } finally {
                // Libérer le slot après l'exécution
                playerTasks.put(slot, false);

                // Nettoyer la map du joueur si elle est vide
                if (playerTasks.values().stream().noneMatch(Boolean::booleanValue)) {
                    this.activeTasks.remove(playerUUID);
                }
            }
        }, this.ticks);
    }

    @Contract("null -> true")
    protected boolean isAirItem(ItemStack itemStack){
        return itemStack == null || itemStack.getType() == Material.AIR;
    }
}
