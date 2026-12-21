package fr.maxlego08.menu.hooks.itemsadder.canvas;

import dev.lone.itemsadder.api.Events.ItemsAdderPackCompressedEvent;
import fr.maxlego08.menu.api.dialog.canvas.GeneratedPack;
import fr.maxlego08.menu.api.dialog.canvas.PackOverlay;
import fr.maxlego08.menu.dialog.canvas.pack.PackMcmetaMerge;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Adds the overlays of zMenu's pack to the zip ItemsAdder writes, through the entries of
 * {@link ItemsAdderPackCompressedEvent}. ItemsAdder only gives these entries from 4.0.18, which zMenu does not
 * compile against, so they are reached by reflection.
 */
final class ItemsAdderZipEntries {

    private static final String MCMETA = "pack.mcmeta";

    private ItemsAdderZipEntries() {
    }

    /**
     * @return True if the installed ItemsAdder lets a plugin change the entries of its zip.
     */
    static boolean supported() {
        try {
            ItemsAdderPackCompressedEvent.class.getMethod("setEntry", String.class, byte[].class);
            ItemsAdderPackCompressedEvent.class.getMethod("getEntry", String.class);
            return true;
        } catch (NoSuchMethodException | LinkageError exception) {
            return false;
        }
    }

    /**
     * Writes the files of every overlay into the zip and adds their entries to its {@code pack.mcmeta}.
     *
     * @param event The event.
     * @param pack  zMenu's last generated pack.
     * @return True if the overlays were added, or there were none.
     */
    static boolean addOverlays(@NotNull ItemsAdderPackCompressedEvent event, @NotNull GeneratedPack pack) {
        List<PackOverlay> overlays = pack.overlays();
        if (overlays.isEmpty()) return true;
        try {
            Method getEntry = event.getClass().getMethod("getEntry", String.class);
            Method setEntry = event.getClass().getMethod("setEntry", String.class, byte[].class);

            Object entry = getEntry.invoke(event, MCMETA);
            String host = entry == null ? null : text(entry);
            if (host == null) {
                Logger.info("The ItemsAdder pack has no pack.mcmeta, the dialog canvas overlays were not added", Logger.LogType.WARNING);
                return false;
            }
            Optional<String> merged = PackMcmetaMerge.addOverlays(host, pack.mcmeta());
            if (merged.isEmpty()) {
                Logger.info("The pack.mcmeta of ItemsAdder cannot be read, the dialog canvas overlays were not added", Logger.LogType.WARNING);
                return false;
            }

            for (PackOverlay overlay : overlays) {
                Path folder = overlay.folder();
                if (!Files.isDirectory(folder)) continue;
                List<Path> files;
                try (Stream<Path> stream = Files.walk(folder)) {
                    files = stream.filter(Files::isRegularFile).toList();
                }
                for (Path file : files) {
                    String relative = folder.relativize(file).toString().replace('\\', '/');
                    setEntry.invoke(event, overlay.directory() + "/" + relative, Files.readAllBytes(file));
                }
            }
            setEntry.invoke(event, MCMETA, merged.get().getBytes(StandardCharsets.UTF_8));
            return true;
        } catch (ReflectiveOperationException | IOException | RuntimeException exception) {
            Logger.info("Could not add the dialog canvas overlays to the ItemsAdder pack: " + exception, Logger.LogType.WARNING);
            return false;
        }
    }

    private static @Nullable String text(@NotNull Object entry) throws ReflectiveOperationException {
        Object text = entry.getClass().getMethod("getText").invoke(entry);
        return text instanceof String value ? value : null;
    }
}
