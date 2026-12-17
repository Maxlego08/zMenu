package fr.maxlego08.menu.api.item;

/**
 * How the configured amount of a menu item is applied to the amount of the base item.
 */
public enum AmountType {

    /**
     * The amount replaces the base amount.
     */
    SET,
    /**
     * The amount is added to the base amount.
     */
    ADD,
    /**
     * The amount is subtracted from the base amount.
     */
    REMOVE,

}
