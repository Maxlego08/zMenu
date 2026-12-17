package fr.maxlego08.menu.api.resolvable;

import fr.maxlego08.menu.api.bedrock.BedrockImageType;
import fr.maxlego08.menu.api.bedrock.BedrockRenderContext;
import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableBoolean;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableFloat;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import fr.maxlego08.menu.api.text.Placeholders;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RenderContextResolvableTest {

    private static BedrockRenderContext<Object> context(String key, String value) {
        Placeholders placeholders = new Placeholders();
        placeholders.register(key, value);
        return new BedrockRenderContext<>(List.of(), null, null, null, placeholders, null);
    }

    @Test
    @DisplayName("A Bedrock render context is a build context, without item or cache")
    void isBuildContext() {
        BuildContext context = context("a", "b");
        assertNull(context.getItemStack());
        assertFalse(context.isUseCache());
        assertEquals("b", context.getPlaceholders().get("a"));
    }

    @Test
    @DisplayName("An enum expression resolves from the form's placeholders, in any case")
    void enumExpression() {
        ResolvableEnum<BedrockImageType> type = ResolvableEnum.auto(BedrockImageType.class, "%image%");
        assertEquals(BedrockImageType.URL, Resolvable.resolve(context("image", "url"), type));
        assertEquals(BedrockImageType.PATH, Resolvable.resolve(context("image", "PATH"), type));
    }

    @Test
    @DisplayName("An invalid or empty value falls back to the default")
    void fallback() {
        ResolvableEnum<BedrockImageType> type = ResolvableEnum.auto(BedrockImageType.class, "%image%");
        assertNull(Resolvable.resolve(context("image", "nope"), type));
        assertEquals(BedrockImageType.NONE, Resolvable.resolveOrDefault(context("image", "nope"), type, BedrockImageType.NONE));
        assertEquals(7, Resolvable.resolveOrDefault(context("n", "abc"), ResolvableInt.auto("%n%"), 7));
    }

    @Test
    @DisplayName("Numbers and booleans resolve from placeholders; fixed values need none")
    void numbers() {
        assertEquals(42, Resolvable.resolveOrDefault(context("n", "42"), ResolvableInt.auto("%n%"), 0));
        assertEquals(2.5f, Resolvable.resolveOrDefault(context("f", "2.5"), ResolvableFloat.auto("%f%"), 0f));
        assertTrue(Resolvable.resolveOrDefault(context("b", "true"), ResolvableBoolean.auto("%b%"), false));
        assertEquals(200, Resolvable.resolveOrDefault(context("x", "y"), ResolvableInt.auto("200"), 0));
        assertEquals(BedrockImageType.URL, Resolvable.resolve(context("x", "y"), ResolvableEnum.auto(BedrockImageType.class, "url")));
    }

    @Test
    @DisplayName("An expression is dynamic, a literal is not")
    void dynamic() {
        assertTrue(ResolvableEnum.auto(BedrockImageType.class, "%image%").isDynamic());
        assertFalse(ResolvableEnum.auto(BedrockImageType.class, "url").isDynamic());
        assertTrue(ResolvableEnum.auto(BedrockImageType.class, "garbage").isDynamic());
    }
}
