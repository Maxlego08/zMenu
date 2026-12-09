package fr.maxlego08.menu.api.storage.spi;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Fails {@link VariableStore#apply(List)} when the store stopped part way through a batch it does
 * not write in one transaction. The changes listed were not written and are tried again later; the
 * ones before them were, so they are not written a second time.
 */
@ApiStatus.Experimental
public final class UnappliedMutationsException extends RuntimeException {

    private final transient List<VariableMutation> unapplied;

    /**
     * Creates the exception.
     *
     * @param unapplied the changes not written, in their order, the failed one first
     * @param cause     why the store stopped
     */
    public UnappliedMutationsException(@NotNull List<VariableMutation> unapplied, @NotNull Throwable cause) {
        super(unapplied.size() + " variable changes were not written", cause);
        this.unapplied = List.copyOf(unapplied);
    }

    /**
     * Returns the changes that were not written.
     *
     * @return the changes not written, in their order, the failed one first
     */
    @NotNull
    public List<VariableMutation> getUnapplied() {
        return this.unapplied;
    }
}
