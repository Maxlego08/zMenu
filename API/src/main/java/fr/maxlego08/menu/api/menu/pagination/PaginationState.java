package fr.maxlego08.menu.api.menu.pagination;

/**
 * The page of one pagination of a player, and its last page. Pages are 0-based.
 */
public class PaginationState {
    private int currentPage;
    private int maxPage = 0;

    /**
     * Creates a state on the first page.
     */
    public PaginationState() {
        this(0);
    }

    /**
     * Creates a state on a page.
     *
     * @param page the page (0-based index); a negative page becomes 0
     */
    public PaginationState(int page) {
        this.currentPage = Math.max(0, page);
    }

    /**
     * Returns the current page.
     *
     * @return the current page (0-based index)
     */
    public int getCurrentPage() {
        return this.currentPage;
    }

    /**
     * Returns the current page, counted from 1.
     *
     * @return the current page (1-based index for UI purposes)
     */
    public int getCurrentPageOneIndexed() {
        return this.currentPage + 1;
    }

    /**
     * Sets the current page.
     *
     * @param page the page (0-based index); a negative page becomes 0
     */
    public void setCurrentPage(int page) {
        this.currentPage = Math.max(0, page);
    }

    /**
     * Goes to the next page. The maximum page is not checked.
     */
    public void nextPage() {
        this.currentPage++;
    }

    /**
     * Goes to the previous page, unless on the first one.
     */
    public void previousPage() {
        if (this.currentPage > 0) {
            this.currentPage--;
        }
    }

    /**
     * Gets the maximum page number (0-based index).
     *
     * @return the maximum page
     */
    public int getMaxPage() {
        return this.maxPage;
    }

    /**
     * Sets the maximum page number (0-based index).
     *
     * @param maxPage the maximum page to set
     */
    public void setMaxPage(int maxPage) {
        this.maxPage = Math.max(0, maxPage);
    }

    /**
     * Gets the maximum page number (1-based index for UI purposes).
     *
     * @return the maximum page (1-based)
     */
    public int getMaxPageOneIndexed() {
        return this.maxPage + 1;
    }

    @Override
    public String toString() {
        return String.format("PaginationState{currentPage=%d, maxPage=%d}", this.currentPage, this.maxPage);
    }
}