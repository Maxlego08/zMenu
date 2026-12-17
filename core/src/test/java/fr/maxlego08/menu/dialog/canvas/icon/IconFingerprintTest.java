package fr.maxlego08.menu.dialog.canvas.icon;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class IconFingerprintTest {

    private static final class Assets implements IconAssets {

        private final Map<String, String> files = new HashMap<>();
        private final Map<Key, byte[]> bytes = new HashMap<>();

        Assets() {
            this.files.put("assets/minecraft/models/block/block.json", """
                    {"gui_light":"side","display":{"gui":{"rotation":[30,225,0],"scale":[0.625,0.625,0.625]}}}""");
            this.files.put("assets/minecraft/models/block/thing.json", """
                    {"parent":"block/block","textures":{"all":"block/thing"},"elements":[{"from":[0,0,0],"to":[16,16,16],
                    "faces":{"up":{"texture":"#all"},"north":{"texture":"#all"}}}]}""");
            this.files.put("assets/minecraft/items/thing.json", """
                    {"model":{"type":"model","model":"block/thing"}}""");
            this.bytes.put(Key.key("block/thing.png"), "first".getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public @NotNull Optional<JsonObject> json(@NotNull String path) {
            return Optional.ofNullable(this.files.get(path)).map(text -> JsonParser.parseString(text).getAsJsonObject());
        }

        @Override
        public @NotNull Optional<BufferedImage> texture(@NotNull Key texture) {
            return Optional.empty();
        }

        @Override
        public @NotNull Optional<byte[]> textureBytes(@NotNull Key texture) {
            return Optional.ofNullable(this.bytes.get(texture));
        }
    }

    private static String fingerprint(Assets assets) {
        List<ItemModelResolver.Layer> layers = new ItemModelResolver(assets, new ModelLoader(assets)).resolve(Key.key("thing")).orElseThrow().layers();
        return IconFingerprint.of(layers, assets);
    }

    @Test
    void theSameFilesGiveTheSameFingerprint() {
        assertEquals(fingerprint(new Assets()), fingerprint(new Assets()));
    }

    @Test
    void aChangedTextureChangesTheFingerprint() {
        Assets changed = new Assets();
        changed.bytes.put(Key.key("block/thing.png"), "second".getBytes(StandardCharsets.UTF_8));
        assertNotEquals(fingerprint(new Assets()), fingerprint(changed));
    }

    @Test
    void aChangedModelChangesTheFingerprint() {
        Assets changed = new Assets();
        changed.files.put("assets/minecraft/models/block/thing.json", """
                {"parent":"block/block","textures":{"all":"block/thing"},"elements":[{"from":[0,0,0],"to":[16,8,16],
                "faces":{"up":{"texture":"#all"},"north":{"texture":"#all"}}}]}""");
        assertNotEquals(fingerprint(new Assets()), fingerprint(changed));
    }

    @Test
    void aChangedDisplayChangesTheFingerprint() {
        Assets changed = new Assets();
        changed.files.put("assets/minecraft/models/block/block.json", """
                {"gui_light":"side","display":{"gui":{"rotation":[30,45,0],"scale":[0.625,0.625,0.625]}}}""");
        assertNotEquals(fingerprint(new Assets()), fingerprint(changed));
    }
}
