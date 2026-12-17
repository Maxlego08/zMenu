package fr.maxlego08.menu.api.dialog.canvas;

import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;

/**
 * An overlay of the generated pack: files that only clients of some resource pack formats load, over the
 * base files. A plugin building its own resource pack copies {@link #folder()} to {@link #directory()} at the
 * root of its pack and adds the entry to the {@code overlays} of its {@code pack.mcmeta}, as
 * {@link GeneratedPack#mcmeta()} shows it.
 *
 * @param directory The folder name at the root of the pack: lowercase letters, digits, {@code _ - .}.
 * @param minMajor  The major number of the oldest format that loads it.
 * @param minMinor  The minor number of the oldest format that loads it.
 * @param maxMajor  The major number of the newest format that loads it.
 * @param maxMinor  The minor number of the newest format that loads it.
 * @param folder    The folder holding the files of the overlay ({@code assets/...}).
 */
public record PackOverlay(@NotNull String directory, int minMajor, int minMinor, int maxMajor, int maxMinor, @NotNull Path folder) {
}
