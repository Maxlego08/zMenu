package fr.maxlego08.menu.api.action.data;

/**
 * What a data action does to its variable.
 */
public enum ActionPlayerDataType {

    /**
     * Sets the variable to the value.
     */
    SET,

    /**
     * Removes the variable.
     */
    REMOVE,

    /**
     * Adds the value to the number stored in the variable.
     */
    ADD,

    /**
     * Subtracts the value from the number stored in the variable.
     */
    SUBTRACT,

    /**
     * Sets the variable to {@code false} when it is {@code true}, and to {@code true} when it is {@code false} or
     * missing. Any other value is left as it is.
     *
     * @since 1.2.0.0
     */
    TOGGLE,

}
