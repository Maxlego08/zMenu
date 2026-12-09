package fr.maxlego08.menu.players;

import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

/**
 * The player variables of one player, as the {@code /zm players} commands read them.
 */
public interface PlayerData {

    @NotNull
    UUID getUniqueId();

    /**
     * @return the variables; changing the collection does not change them
     */
    @NotNull
    Collection<Data> getDatas();

    void addData(@NotNull Data data);

    void removeData(@NotNull Data data);

    void removeData(@NotNull String key);

    boolean containsKey(@NotNull String key);

    @NotNull
    Optional<Data> getData(@NotNull String key);

}
