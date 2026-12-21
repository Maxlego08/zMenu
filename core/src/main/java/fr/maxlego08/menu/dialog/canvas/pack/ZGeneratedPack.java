package fr.maxlego08.menu.dialog.canvas.pack;

import fr.maxlego08.menu.api.dialog.canvas.GeneratedPack;
import fr.maxlego08.menu.api.dialog.canvas.PackOverlay;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.List;

/**
 * The files of one generation.
 *
 * @param assets      The folder holding {@code assets/zmenu}.
 * @param zip         The standalone pack.
 * @param sha1        The SHA-1 of the standalone pack.
 * @param contentHash The hash of the generated files, overlays included.
 * @param changed     True if the files differ from the previous generation.
 * @param isEmpty     True if no canvas needs a file.
 * @param overlays    The overlays, each in its own folder.
 * @param mcmeta      The {@code pack.mcmeta} of the zip.
 * @param packFolder  The folder holding the files of the zip.
 */
public record ZGeneratedPack(@NotNull Path assets, @NotNull Path zip, @NotNull String sha1, @NotNull String contentHash, boolean changed,
                             boolean isEmpty, @NotNull List<PackOverlay> overlays, @NotNull String mcmeta, @NotNull Path packFolder) implements GeneratedPack {
}
