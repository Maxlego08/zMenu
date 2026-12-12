package fr.maxlego08.menu.hooks.craftengine.canvas;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.annotation.AutoCanvasPackTarget;
import fr.maxlego08.menu.api.annotation.RequiresPlugin;
import fr.maxlego08.menu.api.dialog.canvas.CanvasManager;
import fr.maxlego08.menu.api.dialog.canvas.CanvasPackTarget;
import fr.maxlego08.menu.api.dialog.canvas.GeneratedPack;
import fr.maxlego08.menu.common.canvas.BuiltPackState;
import net.kyori.adventure.key.Key;
import net.momirealms.craftengine.bukkit.api.event.AsyncResourcePackCacheEvent;
import net.momirealms.craftengine.bukkit.api.event.AsyncResourcePackGenerateEvent;
import net.momirealms.craftengine.bukkit.api.event.CraftEngineReloadEvent;
import com.google.gson.JsonObject;
import net.momirealms.craftengine.core.pack.Pack;
import net.momirealms.craftengine.core.pack.model.definition.ModernItemModel;
import net.momirealms.craftengine.core.pack.model.generation.ModelGeneration;
import net.momirealms.craftengine.core.pack.model.generation.ModelGenerator;
import net.momirealms.craftengine.core.plugin.config.Config;
import net.momirealms.craftengine.core.plugin.CraftEngine;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.jetbrains.annotations.NotNull;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Adds zMenu's canvas files to the resource pack CraftEngine builds and hosts.
 * <p>
 * CraftEngine asks for external files at the start of every build, from another thread: zMenu generates
 * its files then, so they use the images CraftEngine just loaded, and registers its output folder. CraftEngine
 * only rereads a file whose size or date changed, and zMenu only rewrites the files whose content changed.
 */
@AutoCanvasPackTarget
@RequiresPlugin("CraftEngine")
public final class CraftEnginePackTarget implements CanvasPackTarget, Listener {

    private final MenuPlugin plugin;
    private BuiltPackState state;
    private volatile Path zipPath;
    private Map<String, byte[]> generated = Map.of();
    private Path generatedPath;
    private long generatedModified;

    public CraftEnginePackTarget(MenuPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull Key key() {
        return ZMenuKeys.key("craftengine");
    }

    @Override
    public boolean isAvailable() {
        return Bukkit.getPluginManager().isPluginEnabled("CraftEngine");
    }

    private synchronized @NotNull BuiltPackState state(@NotNull CanvasManager canvasManager) {
        if (this.state == null) this.state = new BuiltPackState(canvasManager.getResourcePackFolder(), "craftengine");
        return this.state;
    }

    @Override
    public boolean install(@NotNull GeneratedPack pack) {
        CanvasManager canvasManager = this.plugin.getCanvasManager();
        return canvasManager != null && this.state(canvasManager).isOutdated(pack);
    }

    @EventHandler
    public void onPackCache(AsyncResourcePackCacheEvent event) {
        CanvasManager canvasManager = this.plugin.getCanvasManager();
        if (canvasManager == null || !canvasManager.getActiveTarget().map(target -> target.key().equals(this.key())).orElse(false)) return;

        canvasManager.generateForPackBuild("CraftEngine is building its resource pack").ifPresent(pack -> {
            if (!pack.isEmpty()) event.registerExternalResourcePack(pack.packFolder());
            this.state(canvasManager).built(pack);
        });
    }

    @EventHandler
    public void onReload(CraftEngineReloadEvent event) {
        this.plugin.getScheduler().runNextTick(task -> {
            CanvasManager canvasManager = this.plugin.getCanvasManager();
            if (canvasManager != null) canvasManager.regenerate("CraftEngine loaded its images");
        });
    }

    /**
     * CraftEngine copies the whole folder, overlay folders included. Their {@code pack.mcmeta} entries are
     * only merged with a {@code merge_pack_mcmeta} conflict resolution in CraftEngine's {@code config.yml};
     * without it, CraftEngine keeps its own {@code pack.mcmeta} and clients ignore the overlays.
     */
    @Override
    public boolean supportsOverlays() {
        return true;
    }

    @Override
    public void requestRebuild() {
        this.plugin.getScheduler().runNextTick(task -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "ce reload pack"));
    }

    @Override
    public @NotNull String rebuildHint() {
        return "run /ce reload pack";
    }

    @Override
    public @NotNull Optional<byte[]> readPackFile(@NotNull String path) {
        if (path.contains("..")) return Optional.empty();
        for (Pack pack : CraftEngine.instance().packManager().loadedPacks()) {
            if (!pack.enabled()) continue;
            for (Path folder : pack.resourcePackFolders()) {
                Path file = folder.resolve(path);
                if (!Files.isRegularFile(file)) continue;
                try {
                    return Optional.of(Files.readAllBytes(file));
                } catch (IOException ignored) {
                }
            }
        }
        Optional<byte[]> loaded = this.readLoaded(path);
        return loaded.isPresent() ? loaded : this.readGenerated(path);
    }

    /**
     * The item definitions and models CraftEngine builds from its configuration, read from memory: they are
     * loaded when it asks for zMenu's files, before it writes them into its pack, so a new item gets its icon
     * in the same build.
     */
    private @NotNull Optional<byte[]> readLoaded(@NotNull String path) {
        if (!path.startsWith("assets/")) return Optional.empty();
        String[] parts = path.split("/", 4);
        if (parts.length < 4) return Optional.empty();
        String namespace = parts[1];
        String folder = parts[2];
        String file = parts[3];
        try {
            CraftEngine engine = CraftEngine.instance();
            if (folder.equals("items") && file.endsWith(".json")) {
                ModernItemModel model = engine.itemManager().modernItemModels1_21_4().get(net.momirealms.craftengine.core.util.Key.of(namespace, strip(file)));
                return model == null ? Optional.empty() : Optional.of(json(model.toJson(Config.packMinVersion())));
            }
            if (folder.equals("models") && file.endsWith(".json")) {
                net.momirealms.craftengine.core.util.Key key = net.momirealms.craftengine.core.util.Key.of(namespace, strip(file));
                for (ModelGenerator generator : new ModelGenerator[]{engine.itemManager(), engine.blockManager()}) {
                    ModelGeneration model = generator.modelsToGenerate().get(key);
                    if (model != null) return Optional.of(json(model.get()));
                }
            }
        } catch (RuntimeException | LinkageError exception) {
            return Optional.empty();
        }
        return Optional.empty();
    }

    private static @NotNull String strip(@NotNull String file) {
        return file.substring(0, file.length() - ".json".length());
    }

    private static byte @NotNull [] json(@NotNull JsonObject json) {
        return json.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * CraftEngine asks for zMenu's files before it writes the models of its items, so the icons of new items
     * are baked from its previous zip. Once the new zip is written, zMenu bakes again: if its files changed,
     * the usual rebuild (or its hint) follows, and that next build changes nothing more.
     */
    @EventHandler
    public void onPackGenerate(AsyncResourcePackGenerateEvent event) {
        this.zipPath = event.zipFilePath();
        this.plugin.getScheduler().runNextTick(task -> {
            CanvasManager canvasManager = this.plugin.getCanvasManager();
            if (canvasManager != null && canvasManager.getActiveTarget().map(target -> target.key().equals(this.key())).orElse(false)) {
                canvasManager.regenerate("CraftEngine wrote its resource pack");
            }
        });
    }

    /**
     * CraftEngine writes the item definitions and models of its items only into the pack it builds: the files
     * not found in its source folders are read there. The zip is the one of its last build
     * ({@code generated/resource_pack.zip} until then), read into memory and closed at once, so CraftEngine can
     * replace it.
     */
    private synchronized @NotNull Optional<byte[]> readGenerated(@NotNull String path) {
        Path zip = this.zipPath;
        if (zip == null) {
            org.bukkit.plugin.Plugin craftEngine = Bukkit.getPluginManager().getPlugin("CraftEngine");
            if (craftEngine == null) return Optional.empty();
            zip = craftEngine.getDataFolder().toPath().resolve("generated").resolve("resource_pack.zip");
        }
        try {
            if (!Files.isRegularFile(zip)) return Optional.empty();
            long modified = Files.getLastModifiedTime(zip).toMillis();
            if (!zip.equals(this.generatedPath) || modified != this.generatedModified) {
                this.generated = readAssets(zip);
                this.generatedPath = zip;
                this.generatedModified = modified;
            }
        } catch (IOException exception) {
            return Optional.empty();
        }
        return Optional.ofNullable(this.generated.get(path));
    }

    private static @NotNull Map<String, byte[]> readAssets(@NotNull Path zip) throws IOException {
        Map<String, byte[]> files = new HashMap<>();
        try (ZipInputStream input = new ZipInputStream(new BufferedInputStream(Files.newInputStream(zip)))) {
            ZipEntry entry;
            while ((entry = input.getNextEntry()) != null) {
                String name = entry.getName();
                if (entry.isDirectory() || !name.startsWith("assets/") || name.startsWith("assets/zmenu/")) continue;
                if (!name.contains("/items/") && !name.contains("/models/") && !name.contains("/textures/")) continue;
                files.put(name, input.readAllBytes());
            }
        }
        return files;
    }
}
