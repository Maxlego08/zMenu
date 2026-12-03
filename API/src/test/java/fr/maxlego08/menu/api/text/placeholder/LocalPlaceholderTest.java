package fr.maxlego08.menu.api.text.placeholder;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Unit tests for the prefix matching of {@link LocalPlaceholder#onRequest}.
 */
class LocalPlaceholderTest {

    @Test
    void theLongestPrefixWinsWhateverTheRegistrationOrder() {
        LocalPlaceholder placeholders = LocalPlaceholder.getInstance();
        placeholders.register("lp_test_page_", (player, argument) -> "short:" + argument);
        placeholders.register("lp_test_page_one_indexed_", (player, argument) -> "long:" + argument);

        assertEquals("long:shop", placeholders.onRequest(null, "lp_test_page_one_indexed_shop"));
        assertEquals("short:shop", placeholders.onRequest(null, "lp_test_page_shop"));
    }

    @Test
    void onlyTheLeadingPrefixIsRemovedFromTheArgument() {
        LocalPlaceholder placeholders = LocalPlaceholder.getInstance();
        placeholders.register("lp_test_value_", (player, argument) -> argument);

        assertEquals("a_lp_test_value_b", placeholders.onRequest(null, "lp_test_value_a_lp_test_value_b"));
    }

    @Test
    void anUnknownPlaceholderGivesNull() {
        assertNull(LocalPlaceholder.getInstance().onRequest(null, "lp_test_unknown"));
    }
}
