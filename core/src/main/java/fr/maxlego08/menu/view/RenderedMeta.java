package fr.maxlego08.menu.view;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The name and lore last sent for a slot. The text engine gives the same component instances for the same values, so
 * comparing references is enough to know nothing changed.
 *
 * @param name the name, null when the item has none
 * @param lore the lore, null when the item has none
 */
record RenderedMeta(@Nullable Component name, @Nullable List<Component> lore) {

    boolean same(@Nullable Component name, @Nullable List<Component> lore) {
        return this.name == name && sameElements(this.lore, lore);
    }

    private static boolean sameElements(@Nullable List<Component> first, @Nullable List<Component> second) {
        if (first == second) {
            return true;
        }
        if (first == null || second == null || first.size() != second.size()) {
            return false;
        }
        for (int index = 0; index < first.size(); index++) {
            if (first.get(index) != second.get(index)) {
                return false;
            }
        }
        return true;
    }
}
