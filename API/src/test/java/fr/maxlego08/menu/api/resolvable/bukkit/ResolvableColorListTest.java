package fr.maxlego08.menu.api.resolvable.bukkit;

import org.bukkit.Color;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ResolvableColorListTest {

    @Test
    void listAbove255ScaleIsReadAsBytes() {
        assertEquals(Color.fromRGB(255, 128, 0), ResolvableColor.parseColor(List.of(255, 128, 0)));
        assertEquals(Color.fromARGB(10, 255, 128, 0), ResolvableColor.parseColor(List.of(255, 128, 0, 10)));
    }

    @Test
    void listBetweenZeroAndOneIsReadAsFractions() {
        assertEquals(Color.fromRGB(255, 0, 0), ResolvableColor.parseColor(List.of(1, 0, 0)));
        assertEquals(Color.fromRGB(128, 0, 255), ResolvableColor.parseColor(List.of(0.5, 0, 1.0)));
    }
}
