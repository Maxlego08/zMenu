package fr.maxlego08.menu.variables;

import fr.maxlego08.menu.api.storage.spi.UnappliedMutationsException;
import fr.maxlego08.menu.api.storage.spi.VariableMutation;
import fr.maxlego08.menu.api.storage.spi.VariableStore;
import fr.maxlego08.menu.api.variable.Variable;
import fr.maxlego08.menu.api.variable.VariableRef;
import fr.maxlego08.menu.api.variable.VariableScope;
import fr.maxlego08.menu.storage.memory.MemoryStorageProvider;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Player changes a failed write did not store are written by a later batch, once each.
 */
class FailedWritesTest {

    private final UUID player = UUID.randomUUID();
    private final VariableRef coins = VariableRef.player(this.player, "coins");
    private final VariableRef rank = VariableRef.player(this.player, "rank");

    private VariableStore memory;
    private FailingStore store;
    private ZVariableService service;

    @BeforeEach
    void start() {
        this.memory = new MemoryStorageProvider().variables();
        this.store = new FailingStore(this.memory);
        this.service = new ZVariableService(null, this.store, "a", null, null, 0);
        this.service.load(VariableScope.PLAYER, this.player.toString()).join();
    }

    private String stored(VariableRef ref) {
        return this.memory.load(ref).join().map(Variable::text).orElse(null);
    }

    @Test
    void aBatchThatFailedIsWrittenByTheNextOne() {
        this.service.set(this.rank, "gold", null);
        this.service.increment(this.coins, BigDecimal.TEN, null).join();

        this.store.failures = 3;
        assertThrows(Exception.class, () -> this.service.flush(false).join());
        assertTrue(this.service.hasPending(VariableScope.PLAYER, this.player.toString()));

        this.service.flush(false).join();
        assertEquals("gold", this.stored(this.rank));
        assertEquals("10", this.stored(this.coins));
        assertFalse(this.service.hasPending(VariableScope.PLAYER, this.player.toString()));
    }

    @Test
    void aFailedBatchIsWrittenAgainChangeByChange() {
        this.service.set(this.rank, "gold", null);
        this.service.increment(this.coins, BigDecimal.TEN, null).join();

        this.store.failures = 1;
        assertThrows(Exception.class, () -> this.service.flush(false).join());
        assertEquals("gold", this.stored(this.rank));
        assertEquals("10", this.stored(this.coins));
        assertFalse(this.service.hasPending(VariableScope.PLAYER, this.player.toString()));
    }

    @Test
    void aChangeTheDatabaseRefusesHoldsBackOnlyItself() {
        this.service.set(this.rank, "gold", null);
        this.service.increment(this.coins, BigDecimal.TEN, null).join();
        this.store.refused = this.rank;

        assertThrows(Exception.class, () -> this.service.flush(false).join());
        assertEquals("10", this.stored(this.coins));
        assertEquals(null, this.stored(this.rank));

        this.service.increment(this.coins, BigDecimal.ONE, null).join();
        for (int attempt = 0; attempt < 30; attempt++) {
            try {
                this.service.flush(false).join();
            } catch (Exception ignored) {
            }
        }
        assertEquals("11", this.stored(this.coins));
        assertFalse(this.service.hasPending(VariableScope.PLAYER, this.player.toString()));
    }

    @Test
    void aChangeMadeAfterTheFailureIsAddedToTheOneRequeued() {
        this.service.increment(this.coins, BigDecimal.TEN, null).join();
        this.store.failures = 1;
        assertThrows(Exception.class, () -> this.service.flush(false).join());

        this.service.increment(this.coins, BigDecimal.ONE, null).join();
        this.service.flush(false).join();
        assertEquals("11", this.stored(this.coins));
    }

    @Test
    void aBatchStoppedPartWayIsNotWrittenTwice() {
        this.service.increment(this.coins, BigDecimal.TEN, null).join();
        this.service.set(this.rank, "gold", null);

        this.store.partial = true;
        assertThrows(Exception.class, () -> this.service.flush(false).join());
        assertTrue(this.stored(this.coins) == null ^ this.stored(this.rank) == null);

        this.service.flush(false).join();
        assertEquals("10", this.stored(this.coins));
        assertEquals("gold", this.stored(this.rank));
    }

    @Test
    void aLeavingPlayerIsWrittenAgainBeforeBeingReleased() {
        this.service.increment(this.coins, BigDecimal.TEN, null).join();
        this.store.failures = 2;

        this.service.releasePlayer(this.player).join();
        assertEquals("10", this.stored(this.coins));
        assertFalse(this.service.hasPending(VariableScope.PLAYER, this.player.toString()));
    }

    @Test
    void aWriteThatFailsAfterADeleteIsNotTriedAgain() {
        this.service.increment(this.coins, BigDecimal.TEN, null).join();
        CompletableFuture<Void> held = new CompletableFuture<>();
        this.store.held = held;
        this.store.failures = 1;
        CompletableFuture<Void> flushing = this.service.flush(false);

        this.service.deleteOwner(VariableScope.PLAYER, this.player.toString()).join();
        held.complete(null);
        assertThrows(Exception.class, flushing::join);

        this.service.flush(false).join();
        assertEquals(null, this.stored(this.coins));
        assertFalse(this.service.hasPending(VariableScope.PLAYER, this.player.toString()));
    }

    @Test
    void aBatchSplitAfterADeleteSkipsTheDeletedChanges() {
        VariableRef other = VariableRef.player(UUID.randomUUID(), "coins");
        this.service.load(VariableScope.PLAYER, other.owner()).join();
        this.service.increment(this.coins, BigDecimal.TEN, null).join();
        this.service.increment(other, BigDecimal.ONE, null).join();
        CompletableFuture<Void> held = new CompletableFuture<>();
        this.store.held = held;
        this.store.failures = 1;
        CompletableFuture<Void> flushing = this.service.flush(false);

        this.service.deleteOwner(VariableScope.PLAYER, this.player.toString()).join();
        held.complete(null);
        assertThrows(Exception.class, flushing::join);

        assertEquals(null, this.stored(this.coins));
        assertEquals("1", this.stored(other));
    }

    @Test
    void anExpiryNeverOverflowsAndANegativeOneNeverExpires() {
        assertEquals(0, ZVariableService.expiresAfterSeconds(-5));
        assertEquals(0, ZVariableService.expiresAfterSeconds(0));
        long far = ZVariableService.expiresAfterSeconds(Long.MAX_VALUE);
        assertTrue(far > System.currentTimeMillis() + Duration.ofDays(365L * 99).toMillis(), "expires at " + far);
        assertTrue(ZVariableService.expiresAt(Duration.ofSeconds(Long.MAX_VALUE)) > 0);
    }

    @Test
    void aChangeAlwaysRefusedIsDroppedInTheEnd() {
        this.service.set(this.rank, "gold", null);
        this.store.failures = Integer.MAX_VALUE;
        for (int attempt = 0; attempt < 30; attempt++) {
            assertThrows(Exception.class, () -> this.service.flush(false).join());
        }
        assertFalse(this.service.hasPending(VariableScope.PLAYER, this.player.toString()));
    }

    @Test
    void aGlobalIncrementThatFailedIsWrittenByTheNextBatch() {
        VariableRef total = VariableRef.global("total");
        this.store.incrementFailures = 1;

        assertThrows(Exception.class, () -> this.service.increment(total, BigDecimal.TEN, null).join());
        assertEquals(null, this.stored(total));

        this.service.flush(true).join();
        assertEquals("10", this.stored(total));
    }

    /**
     * Fails the next {@link #failures} batches as a whole, or writes the first change of the next
     * batch and fails on the rest when {@link #partial} is set; fails the next {@link #incrementFailures} increments;
     * fails every batch holding a change of {@link #refused}; holds the next batch until {@link #held}
     * completes.
     */
    private static final class FailingStore implements VariableStore {

        private final VariableStore delegate;
        private int failures;
        private boolean partial;
        private int incrementFailures;
        private VariableRef refused;
        private volatile CompletableFuture<Void> held;

        private FailingStore(VariableStore delegate) {
            this.delegate = delegate;
        }

        @Override
        public @NotNull CompletableFuture<Void> apply(@NotNull List<VariableMutation> mutations) {
            CompletableFuture<Void> waiting = this.held;
            if (waiting != null) {
                this.held = null;
                return waiting.thenCompose(ignored -> this.apply(mutations));
            }
            if (this.partial && mutations.size() > 1) {
                this.partial = false;
                this.delegate.apply(mutations.subList(0, 1)).join();
                return CompletableFuture.failedFuture(new UnappliedMutationsException(mutations.subList(1, mutations.size()), new IllegalStateException("lost")));
            }
            if (this.failures > 0) {
                this.failures--;
                return CompletableFuture.failedFuture(new IllegalStateException("down"));
            }
            if (this.refused != null && mutations.stream().anyMatch(mutation -> mutation.ref().equals(this.refused))) {
                return CompletableFuture.failedFuture(new IllegalStateException("refused"));
            }
            return this.delegate.apply(mutations);
        }

        @Override
        public @NotNull CompletableFuture<List<Variable>> loadOwner(@NotNull VariableScope scope, @NotNull String owner) {
            return this.delegate.loadOwner(scope, owner);
        }

        @Override
        public @NotNull CompletableFuture<Optional<Variable>> load(@NotNull VariableRef ref) {
            return this.delegate.load(ref);
        }

        @Override
        public @NotNull CompletableFuture<BigDecimal> incrementAndGet(@NotNull VariableRef ref, @NotNull BigDecimal delta, long expiresAtIfCreated) {
            if (this.incrementFailures > 0) {
                this.incrementFailures--;
                return CompletableFuture.failedFuture(new IllegalStateException("down"));
            }
            return this.delegate.incrementAndGet(ref, delta, expiresAtIfCreated);
        }

        @Override
        public @NotNull CompletableFuture<Void> deleteName(@NotNull VariableScope scope, @NotNull String name) {
            return this.delegate.deleteName(scope, name);
        }

        @Override
        public @NotNull CompletableFuture<Void> deleteOwner(@NotNull VariableScope scope, @NotNull String owner) {
            return this.delegate.deleteOwner(scope, owner);
        }

        @Override
        public @NotNull CompletableFuture<Void> deleteScope(@NotNull VariableScope scope) {
            return this.delegate.deleteScope(scope);
        }

        @Override
        public @NotNull CompletableFuture<Set<String>> names(@NotNull VariableScope scope) {
            return this.delegate.names(scope);
        }

        @Override
        public @NotNull CompletableFuture<Void> deleteExpired(long now) {
            return this.delegate.deleteExpired(now);
        }
    }
}
