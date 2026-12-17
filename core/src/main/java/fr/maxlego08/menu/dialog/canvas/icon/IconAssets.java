package fr.maxlego08.menu.dialog.canvas.icon;

import com.google.gson.JsonObject;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;

import java.awt.image.BufferedImage;
import java.util.Optional;

/**
 * The files an item icon is baked from: item definitions, models and textures, from the client jar or a pack.
 */
public interface IconAssets {

    /**
     * @param path The path inside the pack, such as {@code assets/minecraft/items/stone.json}.
     * @return The JSON file, or an empty result if it is not there.
     */
    @NotNull Optional<JsonObject> json(@NotNull String path);

    /**
     * @param texture The texture with its extension, such as {@code minecraft:block/stone.png}.
     * @return The image, or an empty result if it is not there.
     */
    @NotNull Optional<BufferedImage> texture(@NotNull Key texture);

    /**
     * @param texture The texture with its extension, such as {@code minecraft:block/stone.png}.
     * @return The bytes of its file, without decoding it, or an empty result if it is not there or they cannot
     * be read: a baked icon is then reused while its models do not change.
     */
    default @NotNull Optional<byte[]> textureBytes(@NotNull Key texture) {
        return Optional.empty();
    }
}
