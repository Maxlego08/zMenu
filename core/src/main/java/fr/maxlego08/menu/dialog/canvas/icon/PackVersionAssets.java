package fr.maxlego08.menu.dialog.canvas.icon;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;

import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.function.Function;

/**
 * The files a client of one version reads: those the server's pack gives that version first, then the client's own.
 *
 * @param client The files of that client.
 * @param pack   Reads a file of the server's pack as that version gets it, by its path.
 */
public record PackVersionAssets(@NotNull IconAssets client, @NotNull Function<String, Optional<byte[]>> pack) implements IconAssets {

    @Override
    public @NotNull Optional<JsonObject> json(@NotNull String path) {
        Optional<byte[]> override;
        try {
            override = this.pack.apply(path);
        } catch (RuntimeException | LinkageError exception) {
            override = Optional.empty();
        }
        if (override.isEmpty()) return this.client.json(path);
        try {
            JsonElement parsed = JsonParser.parseString(new String(override.get(), StandardCharsets.UTF_8));
            return parsed.isJsonObject() ? Optional.of(parsed.getAsJsonObject()) : Optional.empty();
        } catch (RuntimeException exception) {
            return Optional.empty();
        }
    }

    @Override
    public @NotNull Optional<BufferedImage> texture(@NotNull Key texture) {
        return this.client.texture(texture);
    }
}
