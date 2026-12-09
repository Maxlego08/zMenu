package fr.maxlego08.menu.api.text.placeholder;

import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * What a {@link ZMenuPlaceholder} is resolved for.
 *
 * @param player   the player the text is for; null when there is none (a console message, a scoreboard without player)
 * @param argument what follows the name of a {@link ZMenuPlaceholder.Match#PREFIX} placeholder in the key
 *                 ({@code shop} in {@code pagination_page_shop}); empty for an exact one
 */
public record PlaceholderContext(@Nullable OfflinePlayer player, @NotNull String argument) {

    /**
     * Creates a context.
     *
     * @param player   the player the text is for, or null
     * @param argument what follows the name of a prefix placeholder, empty for an exact one
     */
    public PlaceholderContext {
        Objects.requireNonNull(argument, "argument");
    }

    /**
     * Returns the online player.
     *
     * @return the player when they are online, else null
     */
    public @Nullable Player onlinePlayer() {
        return this.player == null ? null : this.player.getPlayer();
    }
}
