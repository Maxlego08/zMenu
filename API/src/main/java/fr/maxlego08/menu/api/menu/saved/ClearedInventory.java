package fr.maxlego08.menu.api.menu.saved;

import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.Set;

/**
 * The inventory of a player emptied by a {@code clear-inventory} menu, as kept in the player's own data until it is
 * given back. Read-only: only {@link ClearedInventoryService} changes it.
 *
 * @param mode    the {@link fr.maxlego08.menu.api.menu.option.ClearInventoryMode} that emptied it
 * @param stored  true when the items were taken out of the inventory, false when they were only hidden
 * @param slots   the slots whose items were taken out
 * @param stashed how many items were set aside since, to be given back with the others
 * @param server  the server it was emptied on
 * @param time    when it was emptied
 * @since 1.2.0.0
 */
public record ClearedInventory(@NotNull Key mode, boolean stored, @NotNull Set<Integer> slots, int stashed,
                               @NotNull String server, @NotNull Instant time) {
}
