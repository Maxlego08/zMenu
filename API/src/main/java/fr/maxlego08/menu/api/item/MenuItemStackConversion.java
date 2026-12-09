package fr.maxlego08.menu.api.item;

import fr.maxlego08.menu.api.item.MenuItem;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * The result of turning an item into a menu item.
 *
 * @param menuItemStack         The menu item. When some components could not be converted, it holds the whole
 *                              item as {@code base64:} so that nothing is lost.
 * @param unsupportedComponents The components that forced the {@code base64:} fallback, empty when the menu item
 *                              is readable. A removed component is written {@code !name}.
 */
public record MenuItemStackConversion(@NotNull MenuItem menuItemStack, @NotNull List<String> unsupportedComponents) {

    /**
     * Returns whether every component was converted, so the menu item is not a {@code base64:} fallback.
     *
     * @return {@code true} if no component is unsupported
     */
    public boolean isReadable() {
        return this.unsupportedComponents.isEmpty();
    }
}
