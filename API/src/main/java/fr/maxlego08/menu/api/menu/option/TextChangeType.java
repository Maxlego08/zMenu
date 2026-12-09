package fr.maxlego08.menu.api.menu.option;

/**
 * The kind of a {@link TextChange}.
 */
public enum TextChangeType {
    /**
     * One char added
     */
    ADDED,
    /**
     * One char deleted
     */
    REMOVED,
    /**
     * Empty field
     */
    CLEARED,
    /**
     * Multiple chars changed at once
     */
    REPLACED,
    /**
     * No change
     */
    EQUAL
}
