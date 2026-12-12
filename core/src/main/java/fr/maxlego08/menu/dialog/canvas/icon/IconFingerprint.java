package fr.maxlego08.menu.dialog.canvas.icon;

import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * A digest of everything an icon is drawn from: the resolved models of its layers (geometry, display, light,
 * transforms, tints) and the bytes of every texture they use. Two equal fingerprints draw the same icon, so a
 * baked icon is kept while its fingerprint does not change.
 */
public final class IconFingerprint {

    private IconFingerprint() {
    }

    /**
     * @param layers The layers of a resolved item.
     * @param assets Where the textures are read from.
     * @return The fingerprint, as hexadecimal text.
     */
    public static @NotNull String of(@NotNull List<ItemModelResolver.Layer> layers, @NotNull IconAssets assets) {
        MessageDigest digest = sha1();
        Map<String, Boolean> textures = new TreeMap<>();
        StringBuilder text = new StringBuilder();
        for (ItemModelResolver.Layer layer : layers) {
            BlockModel model = layer.model();
            text.append("layer ").append(layer.view()).append(layer.tints())
                    .append(model.guiLight()).append(new TreeMap<>(model.textures())).append('\n');
            for (BlockModel.Element element : model.elements()) {
                text.append("element ").append(Arrays.toString(element.from())).append(Arrays.toString(element.to())).append(element.shade());
                BlockModel.ElementRotation rotation = element.rotation();
                if (rotation != null) {
                    text.append(Arrays.toString(rotation.origin())).append(rotation.axis()).append(rotation.angle()).append(rotation.rescale());
                }
                for (Map.Entry<BlockModel.Direction, BlockModel.Face> entry : new TreeMap<>(element.faces()).entrySet()) {
                    BlockModel.Face face = entry.getValue();
                    text.append(' ').append(entry.getKey()).append(Arrays.toString(face.uv())).append(face.texture())
                            .append(face.rotation()).append(face.tintIndex());
                    texture(model, face.texture(), textures);
                }
                text.append('\n');
            }
            for (BlockModel.Quad quad : model.quads()) {
                text.append("quad ").append(Arrays.deepToString(quad.points())).append(Arrays.deepToString(quad.uvs()))
                        .append(quad.direction()).append(quad.texture()).append(quad.tintIndex()).append(quad.overlay()).append('\n');
                texture(model, quad.texture(), textures);
            }
        }
        digest.update(text.toString().getBytes(StandardCharsets.UTF_8));
        for (String reference : textures.keySet()) {
            Key key = ModelLoader.key(reference);
            Optional<byte[]> bytes = assets.textureBytes(Key.key(key.namespace(), key.value() + ".png"));
            digest.update(("texture " + reference + " " + bytes.map(value -> value.length).orElse(-1) + "\n").getBytes(StandardCharsets.UTF_8));
            bytes.ifPresent(digest::update);
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private static void texture(@NotNull BlockModel model, @NotNull String variable, @NotNull Map<String, Boolean> textures) {
        String reference = model.texture(variable);
        if (reference != null) textures.put(reference, true);
    }

    private static @NotNull MessageDigest sha1() {
        try {
            return MessageDigest.getInstance("SHA-1");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
