package fr.maxlego08.menu.players;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A player variable as the {@code /zm players} commands show it: a key, a value and when it expires.
 */
public interface Data {

    @NotNull
    String getKey();

    @Nullable
    Object getValue();

    /**
     * @return when the value expires, in milliseconds since the epoch, or 0 when it never expires
     */
    long getExpiredAt();

    boolean isExpired();

    void add(int amount);

    void remove(int amount);

    void negate();

}
