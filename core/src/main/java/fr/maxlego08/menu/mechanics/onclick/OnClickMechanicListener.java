package fr.maxlego08.menu.mechanics.onclick;

import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.item.custom.CustomItemService;
import fr.maxlego08.menu.api.item.custom.mechanic.MechanicListener;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.mechanics.onclick.OnClickMechanic.ClickTarget;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class OnClickMechanicListener extends MechanicListener {

    private final OnClickMechanicFactory factory;
    private final CustomItemService itemManager;
    private final MenuPlugin plugin;
    private final Map<String, Map<UUID, Long>> cooldowns = new ConcurrentHashMap<>();

    public OnClickMechanicListener(OnClickMechanicFactory factory, MenuPlugin plugin) {
        this.factory = factory;
        this.itemManager = plugin.getItemManager();
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() == org.bukkit.event.block.Action.PHYSICAL) return;
        if (event.getHand() != EquipmentSlot.HAND) return;

        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null) return;

        Optional<String> optItemId = this.itemManager.getItemId(item);
        if (optItemId.isEmpty()) return;

        String itemId = optItemId.get();
        OnClickMechanic mechanic = this.factory.getMechanic(itemId);
        if (mechanic == null) return;

        ClickType clickType = mapActionToClickType(event.getAction(), player.isSneaking());
        if (!mechanic.getClickTypes().contains(clickType)) return;

        if (!isValidTarget(event.getAction(), mechanic.getClickTarget())) return;

        if (isOnCooldown(itemId, player.getUniqueId(), mechanic.getCooldown())) return;

        MenuContext context = this.plugin.getInventoryManager().context(player, null, new Placeholders(), MenuTrigger.ITEM);

        boolean success = true;
        for (Requirement requirement : mechanic.getClickRequirements()) {
            if (requirement.getClickTypes().contains(clickType)) {
                success &= requirement.execute(context);
            }
        }

        if (success) Action.runAll(mechanic.getActions(), context);

        if (mechanic.shouldCancelEvent()) {
            event.setCancelled(true);
        }

        setCooldown(itemId, player.getUniqueId(), mechanic.getCooldown());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID playerUuid = event.getPlayer().getUniqueId();
        this.cooldowns.values().removeIf(playerCooldowns -> playerCooldowns.remove(playerUuid) != null && playerCooldowns.isEmpty());
    }

    private boolean isValidTarget(org.bukkit.event.block.Action action, ClickTarget target) {
        if (target == ClickTarget.BOTH) return true;
        boolean isAir = action == org.bukkit.event.block.Action.LEFT_CLICK_AIR
                || action == org.bukkit.event.block.Action.RIGHT_CLICK_AIR;
        return (target == ClickTarget.AIR && isAir) || (target == ClickTarget.BLOCK && !isAir);
    }

    private ClickType mapActionToClickType(org.bukkit.event.block.Action action, boolean sneaking) {
        boolean isRight = action == org.bukkit.event.block.Action.RIGHT_CLICK_AIR
                || action == org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK;
        if (sneaking) {
            return isRight ? ClickType.SHIFT_RIGHT : ClickType.SHIFT_LEFT;
        }
        return isRight ? ClickType.RIGHT : ClickType.LEFT;
    }

    private boolean isOnCooldown(String itemId, UUID playerUuid, int cooldownSeconds) {
        if (cooldownSeconds <= 0) return false;
        Map<UUID, Long> playerCooldowns = this.cooldowns.get(itemId);
        if (playerCooldowns == null) return false;
        long now = System.currentTimeMillis();
        playerCooldowns.entrySet().removeIf(entry -> entry.getValue() <= now);
        if (playerCooldowns.isEmpty()) {
            this.cooldowns.remove(itemId);
            return false;
        }
        Long expiry = playerCooldowns.get(playerUuid);
        return expiry != null && now < expiry;
    }

    private void setCooldown(String itemId, UUID playerUuid, int cooldownSeconds) {
        if (cooldownSeconds <= 0) return;
        long expiry = System.currentTimeMillis() + (cooldownSeconds * 1000L);
        this.cooldowns.computeIfAbsent(itemId, k -> new ConcurrentHashMap<>()).put(playerUuid, expiry);
    }
}
