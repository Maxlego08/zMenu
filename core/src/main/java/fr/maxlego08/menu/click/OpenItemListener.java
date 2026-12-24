package fr.maxlego08.menu.click;

import io.papermc.paper.event.player.PlayerItemFrameChangeEvent;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Allay;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareInventoryResultEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.Set;

/**
 * Keeps the items zMenu gave to open a menu for that use: they are not placed, eaten, thrown, given to a block or a mob, or
 * used in a craft. A chest or a villager clicked with one still opens. An old item gets its tag here when its first click
 * opens nothing. Also gives the items their current look on join.
 *
 * <p>Registered after {@link ItemClickListener}, which must see the click before its item is refused here.</p>
 */
public final class OpenItemListener implements Listener {

    private static final Set<Material> BLOCKS_TAKING_ITEMS = EnumSet.of(Material.COMPOSTER, Material.DECORATED_POT, Material.CHISELED_BOOKSHELF,
            Material.JUKEBOX, Material.RESPAWN_ANCHOR, Material.VAULT, Material.TNT, Material.BEEHIVE, Material.BEE_NEST);
    private static final Set<Material> ITEMS_FOR_MOBS = EnumSet.of(Material.NAME_TAG, Material.LEAD, Material.SADDLE, Material.SHEARS, Material.BUCKET,
            Material.WATER_BUCKET, Material.BOWL, Material.BONE, Material.IRON_INGOT, Material.GOLD_INGOT, Material.FLINT_AND_STEEL, Material.FIRE_CHARGE,
            Material.HONEYCOMB, Material.BRUSH, Material.CHEST);

    private final OpenItemIndex openItems;

    public OpenItemListener(@NotNull OpenItemIndex openItems) {
        this.openItems = openItems;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        ItemClick click = ItemClick.of(event);
        if (click == null) return;
        OpenItem owner = event.useItemInHand() == Event.Result.DENY ? this.openItems.owner(click.item()) : this.openItems.claim(click);
        if (owner == null || owner.clickItem().usable() || click.type().isLeftClick()) return;
        event.setUseItemInHand(Event.Result.DENY);
        if (event.getClickedBlock() != null && takes(event.getClickedBlock(), click.item())) event.setUseInteractedBlock(Event.Result.DENY);
    }

    /**
     * The server gives the item to these blocks as part of the use of the block, not of the item.
     */
    private static boolean takes(Block block, ItemStack item) {
        Material type = block.getType();
        if (type == Material.LECTERN) return item.getType() == Material.WRITABLE_BOOK || item.getType() == Material.WRITTEN_BOOK;
        return BLOCKS_TAKING_ITEMS.contains(type) || type.name().endsWith("_SHELF") || Tag.CAMPFIRES.isTagged(type) || Tag.CAULDRONS.isTagged(type)
                || Tag.FLOWER_POTS.isTagged(type) || Tag.ALL_SIGNS.isTagged(type);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof Mob)) return;
        ItemStack item = event.getPlayer().getInventory().getItem(event.getHand());
        if (this.isKept(item) && takes(event.getRightClicked(), item)) event.setCancelled(true);
    }

    private static boolean takes(Entity entity, ItemStack item) {
        Material type = item.getType();
        return entity instanceof Allay || type.isEdible() || type.name().endsWith("_DYE") || ITEMS_FOR_MOBS.contains(type)
                || entity instanceof Animals animals && animals.isBreedItem(item);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onArmorStand(PlayerArmorStandManipulateEvent event) {
        if (this.isKept(event.getPlayerItem())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onItemFrame(PlayerItemFrameChangeEvent event) {
        if (event.getAction() == PlayerItemFrameChangeEvent.ItemFrameChangeAction.PLACE && this.isKept(event.getItemStack())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCraft(PrepareItemCraftEvent event) {
        if (this.hasKeptItem(event.getInventory().getMatrix())) event.getInventory().setResult(null);
    }

    /**
     * Anvil, smithing table, grindstone, loom, stonecutter and cartography table.
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareResult(PrepareInventoryResultEvent event) {
        if (event.getResult() != null && this.hasKeptItem(event.getInventory().getContents())) event.setResult(null);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onJoin(PlayerJoinEvent event) {
        this.openItems.update(event.getPlayer());
    }

    private boolean hasKeptItem(@Nullable ItemStack[] items) {
        for (ItemStack item : items) {
            if (this.isKept(item)) return true;
        }
        return false;
    }

    /**
     * @return whether the item only opens its menu: tagged or the custom item of one, for a loaded menu whose item is not {@code usable}
     */
    private boolean isKept(@Nullable ItemStack item) {
        if (item == null || item.isEmpty()) return false;
        OpenItem owner = this.openItems.owner(item);
        return owner != null && !owner.clickItem().usable();
    }
}
