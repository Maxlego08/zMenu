package fr.maxlego08.menu.api.variable;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Reads and writes variables of every scope: player data, per-server values and values shared by
 * every server.
 *
 * <p>Server and global variables are always in memory. A player's variables are in memory while
 * they are online and for a few minutes after an offline lookup; use {@link #load(VariableScope, String)}
 * before reading an offline player.</p>
 *
 * <p>Changes are visible at once on this server. Player variables are written to the database in
 * batches, server and global variables at once.</p>
 */
@ApiStatus.Experimental
public interface VariableService {

    /**
     * Returns the id of this server.
     *
     * @return the id of this server, the owner of its {@link VariableScope#SERVER} variables
     */
    @NotNull
    String serverId();

    /**
     * Returns who owns the variables of a scope.
     *
     * @param scope    the scope
     * @param playerId the player, needed for {@link VariableScope#PLAYER} only
     * @return the owner of a scope: the given player, this server, or everyone
     * @throws IllegalArgumentException when a player variable is asked for without a player
     */
    @NotNull
    String ownerOf(@NotNull VariableScope scope, @Nullable UUID playerId);

    /**
     * Names a variable.
     *
     * @param scope    the scope
     * @param playerId the player, needed for {@link VariableScope#PLAYER} only
     * @param name     the variable name
     * @return the variable of a name in a scope, owned as {@link #ownerOf(VariableScope, UUID)} says
     */
    @NotNull
    VariableRef ref(@NotNull VariableScope scope, @Nullable UUID playerId, @NotNull String name);

    /**
     * Reads a variable from memory only.
     *
     * @param ref the variable
     * @return the variable, if its owner is in memory and it has not expired
     */
    @NotNull
    Optional<Variable> getCached(@NotNull VariableRef ref);

    /**
     * Reads a variable. Reads the owner of the variable first when it is not in memory.
     *
     * @param ref the variable
     * @return completes with the variable, or empty when it is missing or expired
     */
    @NotNull
    CompletableFuture<Optional<Variable>> get(@NotNull VariableRef ref);

    /**
     * Reads every variable of an owner, unless they are already in memory, and keeps them.
     *
     * @param scope the scope
     * @param owner the owner, as {@link #ownerOf(VariableScope, UUID)} gives it
     * @return the variables of the owner
     */
    @NotNull
    CompletableFuture<Collection<Variable>> load(@NotNull VariableScope scope, @NotNull String owner);

    /**
     * Reads the variables of an owner from memory only.
     *
     * @param scope the scope
     * @param owner the owner, as {@link #ownerOf(VariableScope, UUID)} gives it
     * @return the variables of an owner in memory, without reading the database
     */
    @NotNull
    Collection<Variable> getCachedAll(@NotNull VariableScope scope, @NotNull String owner);

    /**
     * Replaces a value. A text that reads as a number is kept as a number.
     *
     * @param ref   the variable
     * @param value the new value
     * @param ttl   how long the value lasts, or null for ever
     */
    void set(@NotNull VariableRef ref, @NotNull String value, @Nullable Duration ttl);

    /**
     * Replaces a value, keeping its expiry time as given.
     *
     * @param ref       the variable
     * @param value     the new value
     * @param expiresAt when it expires, in milliseconds since the epoch, or 0 for never
     */
    void set(@NotNull VariableRef ref, @NotNull String value, long expiresAt);

    /**
     * Adds to a numeric value. The database adds the amount itself, so two servers adding at the
     * same time never lose each other's change. A missing value counts as 0; a text that is not a
     * number is replaced by the amount.
     *
     * @param ref   the variable
     * @param delta the amount, negative to subtract
     * @param ttl   how long a value created by this call lasts, or null for ever
     * @return completes with the new value as this server sees it
     */
    @NotNull
    CompletableFuture<BigDecimal> increment(@NotNull VariableRef ref, @NotNull BigDecimal delta, @Nullable Duration ttl);

    /**
     * Deletes a variable.
     *
     * @param ref the variable
     */
    void delete(@NotNull VariableRef ref);

    /**
     * Deletes a name for every owner of a scope.
     *
     * @param scope the scope
     * @param name  the variable name
     * @return completes once deleted
     */
    @NotNull
    CompletableFuture<Void> deleteName(@NotNull VariableScope scope, @NotNull String name);

    /**
     * Deletes every variable of an owner.
     *
     * @param scope the scope
     * @param owner the owner, as {@link #ownerOf(VariableScope, UUID)} gives it
     * @return completes once deleted
     */
    @NotNull
    CompletableFuture<Void> deleteOwner(@NotNull VariableScope scope, @NotNull String owner);

    /**
     * Deletes every variable of a scope.
     *
     * @param scope the scope
     * @return completes once deleted
     */
    @NotNull
    CompletableFuture<Void> deleteScope(@NotNull VariableScope scope);

    /**
     * Lists the names used in a scope.
     *
     * @param scope the scope
     * @return every name used in a scope, by any owner
     */
    @NotNull
    Set<String> names(@NotNull VariableScope scope);
}
