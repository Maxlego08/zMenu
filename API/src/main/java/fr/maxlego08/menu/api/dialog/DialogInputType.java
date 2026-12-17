package fr.maxlego08.menu.api.dialog;

/**
 * The kind of an input of a dialog.
 */
public enum DialogInputType {
    /**
     * A checkbox.
     */
    BOOLEAN,
    /**
     * A button cycling through a list of options.
     */
    SINGLE_OPTION,
    /**
     * A text field, on one or several lines.
     */
    TEXT,
    /**
     * A slider between two numbers.
     */
    NUMBER_RANGE,
}
