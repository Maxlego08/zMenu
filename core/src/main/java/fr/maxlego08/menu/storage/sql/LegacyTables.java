package fr.maxlego08.menu.storage.sql;

/**
 * Tables of older versions that are only read once, to copy their rows into the current tables.
 */
public final class LegacyTables {

    /**
     * The player data before the variables; copied into {@link fr.maxlego08.menu.api.storage.Tables#VARIABLES}.
     */
    public static final String PLAYER_DATAS = "%prefix%player_datas";

    /**
     * The saved inventories before they were kept per server; copied into
     * {@link fr.maxlego08.menu.api.storage.Tables#SAVED_INVENTORIES}.
     */
    public static final String PLAYER_INVENTORIES = "%prefix%player_inventories";

    private LegacyTables() {
    }
}
