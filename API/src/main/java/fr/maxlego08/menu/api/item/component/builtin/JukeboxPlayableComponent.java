package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableNamespacedKey;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.JukeboxPlayable;
import org.bukkit.JukeboxSong;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code jukebox_playable} data component: the song played when the item is put in a jukebox.
 */
@SuppressWarnings("unused")
public class JukeboxPlayableComponent extends ItemComponent {
    private final @NotNull ResolvableNamespacedKey songKey;

    /**
     * Creates the component.
     *
     * @param songKey the key of the jukebox song
     */
    public JukeboxPlayableComponent(@NotNull ResolvableNamespacedKey songKey) {
        this.songKey = songKey;
    }

    /**
     * Returns the key of the jukebox song.
     *
     * @return the song key
     */
    public @NotNull ResolvableNamespacedKey getSongKey() {
        return this.songKey;
    }

    @Override
    public @Nullable Object serialize() {
        return this.songKey.serialize();
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        NamespacedKey key = this.songKey.resolve(context);
        if (key == null) return;

        try {
            JukeboxSong song = Registry.JUKEBOX_SONG.getOrThrow(key);
            itemStack.setData(DataComponentTypes.JUKEBOX_PLAYABLE, JukeboxPlayable.jukeboxPlayable(song).build());
        } catch (IllegalArgumentException ignored) {
        }
    }
}
