package fr.maxlego08.menu.api.config.load;

import fr.maxlego08.menu.api.button.DefaultButtonValue;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.List;
import java.util.Map;

/**
 * The values a button takes when its section does not set them: the menu's size and matrix, then the defaults a
 * pattern or a parent button gives. Immutable successor of {@link DefaultButtonValue}.
 *
 * @param inventorySize      the size of the menu
 * @param matrix             the menu's matrix, by character
 * @param file               the file being read
 * @param slot               the slot
 * @param page               the page
 * @param slots              the slots
 * @param permanent          whether the button shows on every page
 * @param updateOnClick      whether a click updates the menu
 * @param closeInventory     whether a click closes the menu
 * @param update             whether the button is updated
 * @param updateMasterButton whether the master button is updated
 * @param refreshOnClick     whether a click refreshes the button
 * @param refreshOnDrag      whether a drag refreshes the button
 * @param useCache           whether the built item is cached
 * @param playerHead         the player head, or {@code null}
 */
public record ButtonDefaults(int inventorySize, @NotNull Map<Character, List<Integer>> matrix, @NotNull File file, int slot, int page,
                             @NotNull List<Integer> slots, boolean permanent, boolean updateOnClick, boolean closeInventory, boolean update,
                             boolean updateMasterButton, boolean refreshOnClick, boolean refreshOnDrag, boolean useCache,
                             @Nullable String playerHead) {

    /**
     * Copies the matrix and the slots, so the record stays immutable.
     */
    public ButtonDefaults {
        matrix = Map.copyOf(matrix);
        slots = List.copyOf(slots);
    }

    /**
     * The defaults of a menu, before a pattern or a parent button changes them.
     *
     * @param inventorySize the size of the menu
     * @param matrix        the menu's matrix, by character
     * @param file          the file being read
     * @return the defaults, every other value at the default of {@link DefaultButtonValue}
     */
    @NotNull
    public static ButtonDefaults of(int inventorySize, @NotNull Map<Character, List<Integer>> matrix, @NotNull File file) {
        return from(new DefaultButtonValue(inventorySize, matrix, file));
    }

    /**
     * Copies mutable defaults.
     *
     * @param value the mutable defaults
     * @return the same defaults, immutable
     */
    @NotNull
    public static ButtonDefaults from(@NotNull DefaultButtonValue value) {
        return new ButtonDefaults(value.getInventorySize(), value.getMatrix(), value.getFile(), value.getSlot(), value.getPage(),
                value.getSlots(), value.isPermanent(), value.isUpdateOnClick(), value.isCloseInventory(), value.isUpdate(),
                value.isUpdateMasterButton(), value.isRefreshOnClick(), value.isRefreshOnDrag(), value.isUseCache(), value.getPlayerHead());
    }

    /**
     * Converts these defaults back to the mutable form.
     *
     * @return a mutable copy, for a loader still written for {@link DefaultButtonValue}
     */
    @NotNull
    public DefaultButtonValue toValue() {
        DefaultButtonValue value = new DefaultButtonValue(this.inventorySize, this.matrix, this.file);
        value.setSlot(this.slot);
        value.setPage(this.page);
        value.setSlots(this.slots);
        value.setPermanent(this.permanent);
        value.setUpdateOnClick(this.updateOnClick);
        value.setCloseInventory(this.closeInventory);
        value.setUpdate(this.update);
        value.setUpdateMasterButton(this.updateMasterButton);
        value.setRefreshOnClick(this.refreshOnClick);
        value.setRefreshOnDrag(this.refreshOnDrag);
        value.setUseCache(this.useCache);
        value.setPlayerHead(this.playerHead);
        return value;
    }
}
