package fr.maxlego08.menu.dialog.canvas.vanilla;

import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The vanilla client files of every Minecraft version the canvas pack supports, one {@link VanillaAssets}
 * per version, each in {@code cache/vanilla/<version>}.
 * <p>
 * The server's version is the one canvases are measured with; the others are only read for the files
 * that differ between versions, and are downloaded only when such a file is needed.
 */
public final class VanillaAssetsSet {

    private final Path cacheFolder;
    private final VanillaAssets server;
    private final Map<String, VanillaAssets> versions = new ConcurrentHashMap<>();

    public VanillaAssetsSet(@NotNull Path cacheFolder, @NotNull String serverVersion) {
        this.cacheFolder = cacheFolder;
        this.server = new VanillaAssets(cacheFolder, serverVersion);
        this.versions.put(serverVersion, this.server);
    }

    /**
     * @return The files of the server's version.
     */
    public @NotNull VanillaAssets server() {
        return this.server;
    }

    /**
     * @param version A Minecraft version.
     * @return Its files, which may not be downloaded yet.
     */
    public @NotNull VanillaAssets get(@NotNull String version) {
        return this.versions.computeIfAbsent(version, key -> new VanillaAssets(this.cacheFolder, key));
    }

    /**
     * @param versions Minecraft versions.
     * @return Their files, in the same order.
     */
    public @NotNull Map<String, VanillaAssets> get(@NotNull Collection<String> versions) {
        Map<String, VanillaAssets> result = new LinkedHashMap<>();
        for (String version : versions) result.put(version, this.get(version));
        return result;
    }

    /**
     * @param versions Minecraft versions.
     * @return The versions whose files are not downloaded yet.
     */
    public @NotNull List<String> missing(@NotNull Collection<String> versions) {
        return versions.stream().filter(version -> !this.get(version).isReady()).toList();
    }

    /**
     * Downloads the files of the versions that are missing. Blocks, so it must run off the main thread.
     *
     * @param versions Minecraft versions.
     * @return True if at least one version became ready.
     */
    public boolean download(@NotNull Collection<String> versions) {
        boolean any = false;
        for (String version : this.missing(versions)) {
            if (this.get(version).download()) any = true;
        }
        return any;
    }
}
