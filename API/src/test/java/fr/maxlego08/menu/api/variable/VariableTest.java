package fr.maxlego08.menu.api.variable;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class VariableTest {

    @Test
    public void decimalsAreNumbers() {
        assertEquals(new BigDecimal("10"), Variable.parseNumber("10"));
        assertEquals(new BigDecimal("-2.5"), Variable.parseNumber(" -2.5 "));
        assertEquals(new BigDecimal("1.5"), Variable.parseNumber("1,5"));
        assertEquals(new BigDecimal("1E+2"), Variable.parseNumber("1E+2"));
    }

    @Test
    public void numbersWithTooManyDigitsAreText() {
        assertNull(Variable.parseNumber("1e999999999"));
        assertNull(Variable.parseNumber("1E-999999999"));
        assertNull(Variable.parseNumber("1e2147483647"));
        assertNull(Variable.parseNumber("1".repeat(Variable.MAX_NUMBER_DIGITS + 1)));
        assertEquals(new BigDecimal("1".repeat(Variable.MAX_NUMBER_DIGITS)), Variable.parseNumber("1".repeat(Variable.MAX_NUMBER_DIGITS)));
        assertNull(Variable.parseNumber("abc"));
        assertNull(Variable.parseNumber(""));
    }
}
