package fr.maxlego08.menu.runtime;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.dialog.builder.Canvas;
import fr.maxlego08.menu.api.dialog.builder.CanvasBodyBuilder;
import fr.maxlego08.menu.api.dialog.builder.DialogBuilder;
import fr.maxlego08.menu.api.dialog.canvas.CanvasManager;
import fr.maxlego08.menu.api.dialog.canvas.GlyphCell;
import fr.maxlego08.menu.api.dialog.canvas.GlyphProvider;
import fr.maxlego08.menu.api.dialog.canvas.ResolvedGlyph;
import fr.maxlego08.menu.api.registry.Registries;
import net.kyori.adventure.key.Key;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The canvases are checked while zMenu enables, before the plugins enabled after it add their tags and glyphs: the
 * console only hears of the problems left once the server has started.
 */
public class CanvasProblemsAtStartupTest extends MenuRuntimeTestBase {

    private static void register(Plugin addon, String name, String glyph) {
        plugin.getDialogManager().register(addon, name, () -> DialogBuilder.notice(name)
                .canvas(CanvasBodyBuilder.builder(100, 40).fallback("No pack").add(Canvas.image("icon").glyph(glyph).at(0, 0)))
                .toSection());
    }

    private static List<String> warnings() {
        List<String> warnings = new ArrayList<>();
        for (String message = server.getConsoleSender().nextMessage(); message != null; message = server.getConsoleSender().nextMessage()) {
            if (message.contains("canvases of the dialog")) warnings.add(message);
        }
        return warnings;
    }

    @Test
    public void onlyTheProblemsLeftOnceTheServerStartedAreLogged() throws InterruptedException {
        CanvasManager canvases = plugin.getCanvasManager();
        Plugin addon = MockBukkit.createMockPlugin("Late");
        register(addon, "waiting", "late:icon");
        register(addon, "broken", "late:typo");

        canvases.generateForPackBuild("test");
        assertEquals(2, canvases.getProblems().size(), "known at once, for /zm dialogs canvas: " + canvases.getProblems());
        assertEquals(List.of(), warnings(), "the plugins enabled after zMenu have not added their glyphs");

        plugin.registerAddon(addon, context -> context.registry(Registries.GLYPH_PROVIDER).register(new LateGlyphs()));
        new ServerLoadEvent(ServerLoadEvent.LoadType.STARTUP).callEvent();

        List<String> warnings = new ArrayList<>();
        for (int attempt = 0; attempt < 100 && warnings.isEmpty(); attempt++) {
            this.ticks(1L);
            Thread.sleep(50L);
            warnings.addAll(warnings());
        }
        assertEquals(1, warnings.size(), warnings.toString());
        assertTrue(warnings.getFirst().contains("broken"), warnings.toString());

        canvases.generateForPackBuild("test");
        assertEquals(List.of(), warnings(), "the same problems are logged once");
    }

    private record LateGlyphs() implements GlyphProvider {

        @Override
        public @NotNull Key key() {
            return ZMenuKeys.key("late");
        }

        @Override
        public boolean isAvailable() {
            return true;
        }

        @Override
        public @NotNull Optional<ResolvedGlyph> resolve(@NotNull String id) {
            if (!id.equals("icon")) return Optional.empty();
            GlyphCell cell = new GlyphCell(Key.key("late", "icon.png"), 1, 1, 0, 0, 16, 16, 16, 16, null, null, 0);
            return Optional.of(new ResolvedGlyph("late:" + id, List.of(cell), false));
        }

        @Override
        public @NotNull Optional<BufferedImage> readTexture(@NotNull Key texture) {
            return Optional.of(new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB));
        }
    }
}
