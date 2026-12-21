package fr.maxlego08.menu.dialog.canvas.icon;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModelDataTest {

    private static final class Assets implements IconAssets {

        private final Map<String, String> files = new HashMap<>();

        Assets file(String path, String json) {
            this.files.put("assets/minecraft/" + path, json);
            return this;
        }

        @Override
        public @NotNull Optional<JsonObject> json(@NotNull String path) {
            return Optional.ofNullable(this.files.get(path)).map(text -> JsonParser.parseString(text).getAsJsonObject());
        }

        @Override
        public @NotNull Optional<BufferedImage> texture(@NotNull Key texture) {
            return Optional.empty();
        }
    }

    private static @NotNull Assets assets() {
        Assets assets = new Assets()
                .file("models/item/generated.json", "{\"parent\":\"builtin/generated\",\"gui_light\":\"front\"}");
        for (String name : List.of("stick", "chili", "nest", "red", "blue", "on", "off")) {
            assets.file("models/item/" + name + ".json", "{\"parent\":\"item/generated\",\"textures\":{\"layer0\":\"item/" + name + "\"}}");
        }
        assets.file("items/stick.json", """
                {"model":{"type":"range_dispatch","property":"custom_model_data","index":0,
                 "fallback":{"type":"model","model":"item/stick"},
                 "entries":[{"threshold":10000,"model":{"type":"model","model":"item/chili"}},
                            {"threshold":10001,"model":{"type":"model","model":"item/nest","tints":[{"type":"custom_model_data","index":1,"default":255}]}}]}}""");
        assets.file("items/scaled.json", """
                {"model":{"type":"range_dispatch","property":"minecraft:custom_model_data","scale":2,
                 "fallback":{"type":"model","model":"item/stick"},
                 "entries":[{"threshold":10,"model":{"type":"model","model":"item/chili"}}]}}""");
        assets.file("items/wool.json", """
                {"model":{"type":"select","property":"custom_model_data","index":1,
                 "cases":[{"when":"red","model":{"type":"model","model":"item/red"}},{"when":["blue","navy"],"model":{"type":"model","model":"item/blue"}}],
                 "fallback":{"type":"model","model":"item/stick"}}}""");
        assets.file("items/lamp.json", """
                {"model":{"type":"condition","property":"custom_model_data","index":0,
                 "on_true":{"type":"model","model":"item/on"},"on_false":{"type":"model","model":"item/off"}}}""");
        return assets;
    }

    private static @NotNull String drawn(@NotNull String item, @NotNull ModelData data) {
        Assets assets = assets();
        ItemModelResolver.ResolvedItem resolved = new ItemModelResolver(assets, new ModelLoader(assets)).resolve(Key.key(item), data).orElseThrow();
        return resolved.layers().getFirst().model().texture("#layer0");
    }

    @Test
    void aRangeDispatchTakesTheEntryOfTheFloat() {
        assertEquals("minecraft:item/stick", drawn("stick", ModelData.NONE));
        assertEquals("minecraft:item/stick", drawn("stick", ModelData.ofFloat(9999)));
        assertEquals("minecraft:item/chili", drawn("stick", ModelData.ofFloat(10000)));
        assertEquals("minecraft:item/nest", drawn("stick", ModelData.ofFloat(10001)));
        assertEquals("minecraft:item/nest", drawn("stick", ModelData.ofFloat(20000)));
        assertEquals("minecraft:item/chili", drawn("scaled", ModelData.ofFloat(5)));
        assertEquals("minecraft:item/stick", drawn("scaled", ModelData.ofFloat(4)));
    }

    @Test
    void aSelectTakesTheCaseOfTheStringAndAConditionItsFlag() {
        assertEquals("minecraft:item/red", drawn("wool", new ModelData(List.of(), List.of(), List.of("x", "red"), List.of())));
        assertEquals("minecraft:item/blue", drawn("wool", new ModelData(List.of(), List.of(), List.of("x", "navy"), List.of())));
        assertEquals("minecraft:item/stick", drawn("wool", new ModelData(List.of(), List.of(), List.of("red"), List.of())));
        assertEquals("minecraft:item/on", drawn("lamp", new ModelData(List.of(), List.of(true), List.of(), List.of())));
        assertEquals("minecraft:item/off", drawn("lamp", ModelData.NONE));
    }

    @Test
    void aTintOnCustomModelDataReadsItsColor() {
        Assets assets = assets();
        ItemModelResolver resolver = new ItemModelResolver(assets, new ModelLoader(assets));
        ModelData colored = new ModelData(List.of(10001f), List.of(), List.of(), List.of(0x112233, 0x445566));
        assertEquals(0x445566, resolver.resolve(Key.key("stick"), colored).orElseThrow().layers().getFirst().tint(0));
        assertEquals(255, resolver.resolve(Key.key("stick"), ModelData.ofFloat(10001)).orElseThrow().layers().getFirst().tint(0));
    }

    @Test
    void theBracketsAreWrittenAndReadBack() {
        assertEquals("[cmd=10000]", ModelData.ofFloat(10000).suffix());
        assertEquals("[cmd=1.5]", ModelData.ofFloat(1.5f).suffix());
        assertEquals("", ModelData.NONE.suffix());
        ModelData full = new ModelData(List.of(1f, 2.5f), List.of(true), List.of("red"), List.of(0xFF0000));
        assertEquals("[floats=1,2.5;flags=true;strings=red;colors=16711680]", full.suffix());
        ModelData.Parsed parsed = ModelData.parse("stick" + full.suffix()).orElseThrow();
        assertEquals("stick", parsed.item());
        assertEquals(full, parsed.data());
        assertEquals(new ModelData.Parsed("nexo:ruby", ModelData.NONE), ModelData.parse("nexo:ruby").orElseThrow());
        assertEquals(ModelData.ofFloat(10000), ModelData.parse("minecraft:stick[cmd=10000]").orElseThrow().data());
        assertTrue(ModelData.parse("stick[cmd=abc]").isEmpty());
        assertTrue(ModelData.parse("stick[cmd=1").isEmpty());
        assertTrue(ModelData.parse("stick[size=1]").isEmpty());
        assertTrue(ModelData.parse("stick[flags=yes]").isEmpty());
        assertTrue(ModelData.parse("[cmd=1]").isEmpty());
    }
}
