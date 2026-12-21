package fr.maxlego08.menu.api.enums;

/**
 * How the name patterns of the performance debug filter the measured operations.
 */
public enum PerformanceFilterMode {

    /**
     * No filter: every operation is logged.
     */
    DISABLED,
    /**
     * Only the operations matching a pattern are logged.
     */
    WHITELIST,
    /**
     * The operations matching a pattern are not logged.
     */
    BLACKLIST
}
