package fr.maxlego08.menu.api.storage.spi;

import fr.maxlego08.menu.api.variable.Variable;
import fr.maxlego08.menu.api.variable.VariableRef;
import fr.maxlego08.menu.api.variable.VariableScope;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * The variables of every scope: player data, per-server values and values shared by every server.
 */
@ApiStatus.Experimental
public interface VariableStore {

    /**
     * Reads every variable of an owner.
     *
     * @param scope the scope
     * @param owner the owner, such as a player's UUID
     * @return every variable of an owner, expired ones included
     */
    @NotNull
    CompletableFuture<List<Variable>> loadOwner(@NotNull VariableScope scope, @NotNull String owner);

    /**
     * Reads one variable.
     *
     * @param ref the variable
     * @return one variable, expired or not, or empty when it does not exist
     */
    @NotNull
    CompletableFuture<Optional<Variable>> load(@NotNull VariableRef ref);

    /**
     * Applies changes in the order given.
     *
     * <p>When it fails, the changes are written again later. A store that writes them in one
     * transaction just fails; one that writes them one by one fails with an
     * {@link UnappliedMutationsException} listing those it did not write, so an addition is never
     * counted twice.</p>
     *
     * @param mutations the changes, in order
     * @return a future completed once every change is written
     */
    @NotNull
    CompletableFuture<Void> apply(@NotNull List<VariableMutation> mutations);

    /**
     * Adds to a value in the database and reads it back, in one transaction. An expired value
     * counts as missing: it is replaced by the amount, with {@code expiresAtIfCreated}.
     *
     * @param ref                the variable
     * @param delta              the amount, negative to subtract
     * @param expiresAtIfCreated the expiry time of a value this creates, in milliseconds since the epoch, 0 for never
     * @return the value after the addition
     */
    @NotNull
    CompletableFuture<BigDecimal> incrementAndGet(@NotNull VariableRef ref, @NotNull BigDecimal delta, long expiresAtIfCreated);

    /**
     * Deletes a name for every owner of a scope.
     *
     * @param scope the scope
     * @param name  the name to delete
     * @return a future completed once deleted
     */
    @NotNull
    CompletableFuture<Void> deleteName(@NotNull VariableScope scope, @NotNull String name);

    /**
     * Deletes every variable of an owner in a scope.
     *
     * @param scope the scope
     * @param owner the owner
     * @return a future completed once deleted
     */
    @NotNull
    CompletableFuture<Void> deleteOwner(@NotNull VariableScope scope, @NotNull String owner);

    /**
     * Deletes every variable of a scope.
     *
     * @param scope the scope
     * @return a future completed once deleted
     */
    @NotNull
    CompletableFuture<Void> deleteScope(@NotNull VariableScope scope);

    /**
     * Lists the owners of a scope; fails with {@link UnsupportedOperationException} by default.
     *
     * @param scope the scope
     * @return every owner having at least one variable in a scope, for {@link StorageCapability#EXPORT}
     */
    @NotNull
    default CompletableFuture<Set<String>> owners(@NotNull VariableScope scope) {
        return CompletableFuture.failedFuture(new UnsupportedOperationException("This store cannot list its owners"));
    }

    /**
     * Lists the names used in a scope.
     *
     * @param scope the scope
     * @return every name used in a scope
     */
    @NotNull
    CompletableFuture<Set<String>> names(@NotNull VariableScope scope);

    /**
     * Deletes the values that expired before a time.
     *
     * @param now the time, in milliseconds since the epoch
     * @return a future completed once deleted
     */
    @NotNull
    CompletableFuture<Void> deleteExpired(long now);
}
