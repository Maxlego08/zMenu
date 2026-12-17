package fr.maxlego08.menu.api.dialog.canvas;

import net.kyori.adventure.key.Keyed;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * Delivers the generated canvas files to players, usually by adding them to the resource pack another
 * plugin builds and hosts (Nexo, ItemsAdder, CraftEngine).
 * <p>
 * The target is chosen by {@code dialog-canvas.resource-pack.target} in {@code config.yml}, by the value
 * of {@link #key()}.
 */
public interface CanvasPackTarget extends Keyed {

    /**
     * Returns whether this target can be used.
     *
     * @return True if the plugin this target writes to is installed and enabled.
     */
    boolean isAvailable();

    /**
     * Called after every generation while this target is the active one.
     *
     * @param pack The generated files.
     * @return True if the pack players download does not hold these files yet, so the plugin this target
     * writes to has to rebuild it.
     */
    boolean install(@NotNull GeneratedPack pack);

    /**
     * Asks the plugin this target writes to to rebuild its resource pack. Only called when
     * {@code dialog-canvas.resource-pack.auto-rebuild} is enabled.
     */
    void requestRebuild();

    /**
     * Returns the hint shown after a generation.
     *
     * @return What the server owner has to do for players to get the new files, such as
     * {@code run /iazip}.
     */
    @NotNull
    String rebuildHint();

    /**
     * Returns whether the pack players get holds the overlays of {@link GeneratedPack#overlays()}.
     *
     * @return True if this target adds the overlays to the pack, so each client version loads its own files.
     * When false, zMenu puts the files of the server's version in the base of the pack, and declares the
     * pack for that version only when these files only work there.
     */
    default boolean supportsOverlays() {
        return false;
    }

    /**
     * Reads a file the pack of the plugin this target writes to puts over the client's own, so canvases
     * measure the vanilla fonts and textures players actually see. zMenu's own files are never returned.
     *
     * @param path The path inside the pack, such as {@code assets/minecraft/textures/font/ascii.png}.
     * @return The bytes of the file, or an empty result if the pack does not replace it.
     */
    default @NotNull Optional<byte[]> readPackFile(@NotNull String path) {
        return Optional.empty();
    }

    /**
     * Reads a file of the pack as a client of another resource pack format gets it, when the pack holds overlays
     * for other versions. zMenu writes its real items for each version from these files.
     *
     * @param path        The path inside the pack, such as {@code assets/minecraft/items/stick.json}.
     * @param formatMajor The major resource pack format of the client.
     * @param formatMinor Its minor format, 0 before 1.21.9.
     * @return The bytes of the file, or an empty result if the pack does not replace it. By default, the file
     * {@link #readPackFile(String)} returns, the same for every version.
     */
    default @NotNull Optional<byte[]> readPackFile(@NotNull String path, int formatMajor, int formatMinor) {
        return this.readPackFile(path);
    }
}
