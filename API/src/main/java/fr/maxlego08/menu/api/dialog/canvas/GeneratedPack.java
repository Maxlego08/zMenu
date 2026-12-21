package fr.maxlego08.menu.api.dialog.canvas;

import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.List;

/**
 * The files the canvas manager generated for the canvases of the loaded dialogs.
 */
public interface GeneratedPack {

    /**
     * Returns the folder of the generated assets.
     *
     * @return The folder holding {@code assets/zmenu/...}, without {@code pack.mcmeta}, which is what a
     * plugin building its own resource pack imports.
     */
    @NotNull
    Path assets();

    /**
     * Returns the zip of the resource pack.
     *
     * @return A complete resource pack with {@code pack.mcmeta}, for servers that send it themselves.
     */
    @NotNull
    Path zip();

    /**
     * Returns the SHA-1 of the zip.
     *
     * @return The SHA-1 of {@link #zip()}, in lowercase hexadecimal.
     */
    @NotNull
    String sha1();

    /**
     * Returns a hash of the content.
     *
     * @return A hash of the generated files, equal between two generations that wrote the same files.
     */
    @NotNull
    String contentHash();

    /**
     * Returns whether the files changed.
     *
     * @return True if the files differ from the previous generation.
     */
    boolean changed();

    /**
     * Returns whether the pack is empty.
     *
     * @return True if the canvases of the loaded dialogs need no file at all.
     */
    boolean isEmpty();

    /**
     * Returns the overlays of the pack, files only some client versions load.
     *
     * @return The overlays, in the order the client applies them; empty when every client version loads
     * the same files.
     */
    default @NotNull List<PackOverlay> overlays() {
        return List.of();
    }

    /**
     * Returns the folder of the complete pack.
     *
     * @return The folder holding the files of {@link #zip()}: {@code pack.mcmeta}, {@code assets/...} and the
     * folders of the {@link #overlays()}, for a plugin that imports a whole pack and merges its overlays.
     */
    default @NotNull Path packFolder() {
        return this.assets();
    }

    /**
     * Returns the {@code pack.mcmeta} of {@link #zip()}.
     *
     * @return Its JSON, with the formats the pack supports and the entries of {@link #overlays()}.
     */
    default @NotNull String mcmeta() {
        return "{}";
    }
}
