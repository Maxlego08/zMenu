package fr.maxlego08.menu.api.item;

/**
 * How an item in the player's inventory is compared with a configured item (item requirements, take-item actions).
 */
public enum ItemVerification {

    /**
     * Same material and same custom model data.
     */
    MODELID,
    /**
     * Same item, as {@code ItemStack#isSimilar} (everything but the amount).
     */
    SIMILAR,
    /**
     * Same material only.
     */
    MATERIAL

}
