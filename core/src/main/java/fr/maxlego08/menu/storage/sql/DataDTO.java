package fr.maxlego08.menu.storage.sql;

import java.util.Date;
import java.util.UUID;

/**
 * A row of the old {@code player_datas} table, read once to copy it into the variables.
 */
public record DataDTO(UUID player_id, String key, String data, Date expired_at) {
}
