package fr.maxlego08.menu.placeholder;

import fr.maxlego08.menu.api.text.placeholder.AutoPlaceholder;
import fr.maxlego08.menu.api.text.placeholder.PlaceholderValue;
import fr.maxlego08.menu.api.text.placeholder.ZMenuPlaceholder;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Unit tests for the index and the text scanner of {@link ZPlaceholderService}.
 */
class ZPlaceholderServiceTest {

    private final List<ZMenuPlaceholder> registered = new ArrayList<>();
    private final List<LogRecord> logged = new ArrayList<>();
    private final ZPlaceholderService service = new ZPlaceholderService(() -> this.registered, this.logger());

    private Logger logger() {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                ZPlaceholderServiceTest.this.logged.add(record);
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });
        return logger;
    }

    private void register(ZMenuPlaceholder placeholder) {
        this.registered.add(placeholder);
        this.service.rebuild();
    }

    private static ZMenuPlaceholder echo(String name) {
        return ZMenuPlaceholder.prefix(name).text(context -> name + "[" + context.argument() + "]");
    }

    private String text(String key) {
        return this.service.resolve(key, null).asText();
    }

    @Test
    void anExactPlaceholderAnswersItsNameOnly() {
        this.register(ZMenuPlaceholder.exact("online").text(context -> "12"));

        assertEquals("12", this.text("online"));
        assertNull(this.text("online_now"));
        assertNull(this.text("onlin"));
    }

    @Test
    void aPrefixGetsTheRestOfTheKeyAndAnswersItsOwnName() {
        this.register(echo("page_"));

        assertEquals("page_[shop]", this.text("page_shop"));
        assertEquals("page_[]", this.text("page_"));
        assertNull(this.text("page"));
    }

    @Test
    void theLongestPrefixWinsWhateverTheOrder() {
        this.register(echo("pagination_page_"));
        this.register(echo("pagination_page_one_indexed_"));
        this.register(echo("pagination_"));

        assertEquals("pagination_page_one_indexed_[shop]", this.text("pagination_page_one_indexed_shop"));
        assertEquals("pagination_page_[shop]", this.text("pagination_page_shop"));
        assertEquals("pagination_[max_shop]", this.text("pagination_max_shop"));
    }

    @Test
    void anExactNameWinsOverAPrefix() {
        this.register(echo("player_"));
        this.register(ZMenuPlaceholder.exact("player_page").text(context -> "exact"));

        assertEquals("exact", this.text("player_page"));
        assertEquals("player_[pages]", this.text("player_pages"));
    }

    @Test
    void aPlaceholderNeedingAPlayerGivesItsValueWithoutOne() {
        AtomicInteger calls = new AtomicInteger();
        this.register(ZMenuPlaceholder.exact("player_page").withoutPlayer("0").text(context -> {
            calls.incrementAndGet();
            return "never";
        }));

        assertEquals("0", this.text("player_page"));
        assertEquals(0, calls.get());
    }

    @Test
    void aPlaceholderOfTheFirstShapeIsAPrefixAskedWithANullPlayer() {
        this.register(new AutoPlaceholder("input", (player, argument) -> player == null ? "nobody" + argument : "someone"));

        assertEquals("nobody", this.text("input"));
        assertEquals("nobody_x", this.text("input_x"));
    }

    @Test
    void aFailingPlaceholderHasNoValueAndIsLoggedOnce() {
        this.register(new AutoPlaceholder("broken_", (player, argument) -> player.getName()));
        this.register(ZMenuPlaceholder.exact("b").text(context -> "B"));

        assertSame(PlaceholderValue.none(), this.service.resolve("broken_a", null));
        assertSame(PlaceholderValue.none(), this.service.resolve("broken_b", null));
        assertEquals("%zmenu_broken_a% B", this.service.parse("%zmenu_broken_a% %zmenu_b%", null));
        assertEquals(1, this.logged.size());
        assertInstanceOf(NullPointerException.class, this.logged.getFirst().getThrown());
    }

    @Test
    void valuesKeepTheirKind() {
        this.register(ZMenuPlaceholder.exact("typed").plain(context -> "<red>raw"));
        this.register(ZMenuPlaceholder.exact("styled").component(context -> Component.text("hi", NamedTextColor.RED)));
        this.register(ZMenuPlaceholder.exact("missing").text(context -> null));

        assertInstanceOf(PlaceholderValue.Plain.class, this.service.resolve("typed", null));
        assertEquals("<red>raw", this.text("typed"));
        assertEquals("§chi", this.text("styled"));
        assertSame(PlaceholderValue.none(), this.service.resolve("missing", null));
        assertSame(PlaceholderValue.none(), this.service.resolve("unknown", null));
    }

    @Test
    void theIndexFollowsTheRegistry() {
        ZMenuPlaceholder placeholder = echo("temp_");
        this.register(placeholder);
        assertSame(placeholder, this.service.find("temp_a"));

        this.registered.remove(placeholder);
        this.service.rebuild();
        assertNull(this.service.find("temp_a"));
    }

    @Test
    void parseReplacesEveryPlaceholderWithAValue() {
        this.register(echo("a_"));
        this.register(ZMenuPlaceholder.exact("b").text(context -> "B"));

        assertEquals("x a_[1] y B z a_[2]", this.service.parse("x %zmenu_a_1% y %zmenu_b% z %zmenu_a_2%", null));
        assertEquals("BB", this.service.parse("%zmenu_b%%zmenu_b%", null));
    }

    @Test
    void parseLeavesWhatHasNoValueAsWritten() {
        this.register(ZMenuPlaceholder.exact("b").text(context -> "B"));

        assertEquals("no placeholder", this.service.parse("no placeholder", null));
        assertEquals("%zmenu_unknown% B", this.service.parse("%zmenu_unknown% %zmenu_b%", null));
        assertEquals("%other_b% B", this.service.parse("%other_b% %zmenu_b%", null));
        assertEquals("100% B", this.service.parse("100% %zmenu_b%", null));
        assertEquals("open %zmenu_b", this.service.parse("open %zmenu_b", null));
        assertNull(this.service.parse(null, null));
    }

    @Test
    void parseSkipsAnEmptyKeyAndReadsWhatFollows() {
        this.register(ZMenuPlaceholder.exact("b").text(context -> "B"));

        assertEquals("%zmenu_B", this.service.parse("%zmenu_%zmenu_b%", null));
    }

    @Test
    void parseDoesNotReadAValueAgain() {
        this.register(ZMenuPlaceholder.exact("loop").text(context -> "%zmenu_loop%"));

        assertEquals("%zmenu_loop% and %zmenu_loop%", this.service.parse("%zmenu_loop% and %zmenu_loop%", null));
    }

    @Test
    void anUnknownKeyAfterAnotherDoesNotUseItsClosingPercent() {
        this.register(ZMenuPlaceholder.exact("b").text(context -> "B"));

        assertEquals("%zmenu_unknown%zmenu_b%", this.service.parse("%zmenu_unknown%zmenu_b%", null));
    }
}
