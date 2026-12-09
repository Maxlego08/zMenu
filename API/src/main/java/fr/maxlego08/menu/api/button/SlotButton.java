package fr.maxlego08.menu.api.button;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

/**
 * Root of the button hierarchy: the slots a button occupies and the page it is shown on.
 */
public abstract class SlotButton {

    /**
     * The slots of this button; for a non-permanent button they count across pages.
     */
    protected List<Integer> slots;
    /**
     * The page this button is shown on, starting at 1.
     */
    protected int page;

    /**
     * Returns the list of slots used by this button.
     *
     * @return The list of slots used by this button.
     */
    @Contract(pure = true)
    @NotNull
    public Collection<Integer> getSlots() {
        return this.slots;
    }

    /**
     * Sets the list of slots used by this button.
     *
     * @param slots The list of slots to set.
     */
    public void setSlots(@NotNull List<Integer> slots) {
        this.slots = slots;
    }

    /**
     * Returns the page this button is shown on.
     *
     * @return the page, starting at 1
     */
    @Contract(pure = true)
    public int getPage() {
        return this.page;
    }

    /**
     * Sets the page number for this button.
     * This page number is used to determine which page of an inventory this button should be displayed on.
     *
     * @param page The page number to set.
     */
    public void setPage(int page) {
        this.page = page;
    }
}
