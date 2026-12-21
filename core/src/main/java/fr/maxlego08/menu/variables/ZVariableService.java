package fr.maxlego08.menu.variables;

import fr.maxlego08.menu.common.utils.MessageUtils;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.storage.spi.MessageBroker;
import fr.maxlego08.menu.api.storage.spi.SessionStore;
import fr.maxlego08.menu.api.storage.spi.StorageEvent;
import fr.maxlego08.menu.api.storage.spi.UnappliedMutationsException;
import fr.maxlego08.menu.api.storage.spi.VariableMutation;
import fr.maxlego08.menu.api.storage.spi.VariableStore;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.api.variable.Variable;
import fr.maxlego08.menu.api.variable.VariableRef;
import fr.maxlego08.menu.api.variable.VariableScope;
import fr.maxlego08.menu.api.variable.VariableService;
import fr.maxlego08.menu.zcore.logger.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

/**
 * The variables of every scope, kept in memory per owner and written through the storage
 * provider.
 *
 * <p>Server and global variables are read when zMenu starts and written at once. A player's
 * variables are read just before they join, kept while they are online and for
 * {@link #OFFLINE_TTL_MILLIS} after an offline lookup, and written in batches: changes waiting for
 * the next batch are merged, so ten clicks adding 1 become one addition of 10.</p>
 *
 * <p>Additions reach the database as additions, never as the value this server computed, so two
 * servers adding to the same value at the same time both count.</p>
 */
public class ZVariableService implements VariableService, Listener {

    private static final long OFFLINE_TTL_MILLIS = TimeUnit.MINUTES.toMillis(5);
    private static final long PRE_LOGIN_TIMEOUT_SECONDS = 10;
    private static final long PURGE_INTERVAL_MINUTES = 10;
    private static final long HEARTBEAT_SECONDS = 10;
    private static final long STALE_MILLIS = TimeUnit.SECONDS.toMillis(30);
    private static final long HANDOFF_POLL_MILLIS = 250;
    private static final long JOIN_TIMEOUT_SECONDS = 60;
    private static final long LOCAL_WRITES_TTL_MILLIS = TimeUnit.MINUTES.toMillis(1);
    private static final int MAX_WRITE_ATTEMPTS = 30;
    private static final int RELEASE_ATTEMPTS = 3;
    private static final long RELEASE_RETRY_MILLIS = 500;
    private static final long MIN_HANDOFF_MODE_MILLIS = TimeUnit.SECONDS.toMillis(10);
    private static final Duration MAX_TTL = Duration.ofDays(365L * 100);
    private static final long CLEAR_MEMORY_MILLIS = TimeUnit.MINUTES.toMillis(10);

    private final MenuPlugin plugin;
    private final VariableStore store;
    private final String serverId;
    private final String instanceId = UUID.randomUUID().toString();
    private final @Nullable MessageBroker broker;
    private final @Nullable SessionStore sessions;
    private final long handoffTimeoutMillis;
    private long handoffModeMillis;
    private final Map<UUID, CompletableFuture<Void>> releases = new ConcurrentHashMap<>();

    /**
     * The flush this server asked for, per player it is letting in while another server holds them.
     */
    private final Map<UUID, FlushRequest> flushRequests = new ConcurrentHashMap<>();

    /**
     * The players handed to another server, by owner, until when their changes are written and
     * announced at once instead of waiting for the next batch.
     */
    private final Map<String, Long> handingOff = new ConcurrentHashMap<>();
    private final Map<OwnerKey, OwnerCache> owners = new ConcurrentHashMap<>();
    private final Map<OwnerKey, CompletableFuture<Collection<Variable>>> loading = new ConcurrentHashMap<>();
    private final Map<VariableScope, Set<String>> names = new EnumMap<>(VariableScope.class);

    /**
     * Player changes waiting for the next batch.
     */
    private final Map<VariableRef, VariableMutation> pending = new ConcurrentHashMap<>();

    /**
     * Held while handing changes to the store, so a delete queued by one thread can never be
     * overtaken by changes another thread took out of {@link #pending} just before it.
     */
    private final Object writeLock = new Object();

    /**
     * The writes of this server handed to the store, per variable, guarded by {@link #writeLock}.
     * A value read for another server's change is only kept if none of them ran meanwhile.
     */
    private final Map<VariableRef, LocalWrites> localWrites = new ConcurrentHashMap<>();

    /**
     * How many writes in a row failed, per variable whose change waits to be tried again.
     */
    private final Map<VariableRef, Integer> failedWrites = new ConcurrentHashMap<>();

    /**
     * How many deletes ran, and the recent ones, guarded by {@link #writeLock}: a write that
     * started before a delete and fails is not tried again over it.
     */
    private long clearCount;
    private long writeSequence;
    private final Deque<Clear> clears = new ArrayDeque<>();

    /**
     * @param broker               carries changes between servers, or null on a single server
     * @param sessions             tracks which server each player is on, or null on a single server
     * @param handoffTimeoutMillis how long a joining player waits for the server they left
     */
    public ZVariableService(@NotNull MenuPlugin plugin, @NotNull VariableStore store, @NotNull String serverId,
                            @Nullable MessageBroker broker, @Nullable SessionStore sessions, long handoffTimeoutMillis) {
        this.plugin = plugin;
        this.store = store;
        this.serverId = serverId;
        this.broker = broker;
        this.sessions = sessions;
        this.handoffTimeoutMillis = handoffTimeoutMillis;
        this.handoffModeMillis = Math.max(MIN_HANDOFF_MODE_MILLIS, 3 * handoffTimeoutMillis);
        for (VariableScope scope : VariableScope.values()) {
            this.names.put(scope, ConcurrentHashMap.newKeySet());
        }
        if (broker != null) broker.subscribe(this::onEvent);
    }

    /**
     * Reads the server and global variables, the variables of the players already online and the
     * names used in each scope, then starts the eviction and purge tasks.
     */
    public void enable() {
        for (VariableScope scope : List.of(VariableScope.SERVER, VariableScope.GLOBAL)) {
            try {
                this.load(scope, this.ownerOf(scope, null)).join();
            } catch (Exception exception) {
                Logger.error("Unable to load the " + scope.id() + " variables", exception);
            }
        }

        for (VariableScope scope : VariableScope.values()) {
            this.store.names(scope).whenComplete((found, throwable) -> {
                if (throwable != null) Logger.error("Unable to load the " + scope.id() + " variable names", throwable);
                else this.names.get(scope).addAll(found);
            });
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            this.load(VariableScope.PLAYER, player.getUniqueId().toString()).thenRun(() -> this.cache(VariableScope.PLAYER, player.getUniqueId().toString()).setOnline(true));
        }

        this.plugin.getScheduler().runTimerAsync(this::evictOfflinePlayers, 1, 1, TimeUnit.MINUTES);
        this.plugin.getScheduler().runTimerAsync(this::purgeExpired, 1, PURGE_INTERVAL_MINUTES, TimeUnit.MINUTES);

        if (this.sessions != null) {
            this.checkDuplicateServerId();
            this.heartbeat();
            this.plugin.getScheduler().runTimerAsync(this::heartbeat, HEARTBEAT_SECONDS, HEARTBEAT_SECONDS, TimeUnit.SECONDS);
        }
    }

    /**
     * Marks this server as stopped, so its players can join another server at once and the next
     * start is not taken for a second server with the same id.
     */
    public void disable() {
        if (this.sessions == null) return;
        this.logFailure(this.sessions.heartbeat(this.serverId, this.instanceId, 0), "mark this server as stopped");
    }

    /**
     * Reports another running server with the same {@code server-id}: their server variables, saved
     * inventories and player sessions would mix.
     */
    void checkDuplicateServerId() {
        if (this.sessions == null) return;
        try {
            this.sessions.loadServer(this.serverId).join().ifPresent(instance -> {
                if (!instance.instanceId().equals(this.instanceId) && System.currentTimeMillis() - instance.heartbeat() < STALE_MILLIS) {
                    Logger.error("Another server is running with the server-id " + this.serverId + ". Every server sharing the database needs its own server-id in config.yml.", null);
                }
            });
        } catch (Exception exception) {
            Logger.error("Unable to check the server-id " + this.serverId, exception);
        }
    }

    private void heartbeat() {
        if (this.sessions == null) return;
        this.logFailure(this.sessions.heartbeat(this.serverId, this.instanceId, System.currentTimeMillis()), "send the server heartbeat");
    }

    private void publishCleared(VariableScope scope, StorageEvent event) {
        if (scope != VariableScope.SERVER) this.publish(List.of(event));
    }

    private void publish(List<StorageEvent> events) {
        if (this.broker == null || events.isEmpty()) return;
        this.logFailure(this.broker.publish(events), "send the storage events");
    }

    /**
     * Server variables belong to one server, so only player and global changes are sent.
     */
    private void publishChanged(Collection<VariableRef> refs) {
        List<StorageEvent> events = new ArrayList<>();
        for (VariableRef ref : refs) {
            if (ref.scope() != VariableScope.SERVER) events.add(new StorageEvent.VariableChanged(this.serverId, ref));
        }
        this.publish(events);
    }

    /**
     * Applies a change made by another server. The value is read again from the store, and a
     * change of this server still waiting to be written is laid over it: an addition is added to
     * the new value, a replacement or a removal wins.
     */
    void onEvent(@NotNull StorageEvent event) {
        if (event.origin().equals(this.serverId)) return;
        switch (event) {
            case StorageEvent.VariableChanged changed -> this.refresh(changed.ref());
            case StorageEvent.NameCleared cleared -> this.owners.forEach((key, cache) -> {
                if (key.scope() == cleared.scope()) this.removeUnlessPending(cache, new VariableRef(key.scope(), key.owner(), cleared.name()));
            });
            case StorageEvent.OwnerCleared cleared -> {
                OwnerCache cache = this.owners.get(new OwnerKey(cleared.scope(), cleared.owner()));
                if (cache != null) this.clearUnlessPending(cache, cleared.scope(), cleared.owner());
            }
            case StorageEvent.ScopeCleared cleared -> this.owners.forEach((key, cache) -> {
                if (key.scope() == cleared.scope()) this.clearUnlessPending(cache, key.scope(), key.owner());
            });
            case StorageEvent.SessionReleased released -> {
                CompletableFuture<Void> waiting = this.releases.get(released.playerId());
                if (waiting != null) waiting.complete(null);
            }
            case StorageEvent.SessionFlushRequested requested -> this.onFlushRequested(requested);
            case StorageEvent.SessionFlushed flushed -> {
                FlushRequest request = this.flushRequests.get(flushed.playerId());
                if (request != null && request.requestId().equals(flushed.requestId())) request.answered().complete(null);
            }
        }
    }

    /**
     * Answers a server letting in a player who is online here, as a proxy does on a server switch
     * before it disconnects them from this one: their changes are stored, the other server is told,
     * and from now on, until {@link #handoffModeMillis} has passed, their changes are written and
     * announced at once, even after they leave. Nothing is answered when the changes cannot be
     * stored, so the other server waits as long as it would without an answer.
     */
    private void onFlushRequested(StorageEvent.SessionFlushRequested request) {
        UUID playerId = request.playerId();
        if (!this.isOnlineHere(playerId)) return;
        String owner = playerId.toString();
        this.handingOff.put(owner, System.currentTimeMillis() + this.handoffModeMillis);
        this.storeLeaving(owner, RELEASE_ATTEMPTS).whenComplete((ignored, throwable) -> {
            if (throwable != null) {
                Logger.warning("Unable to store the variables of " + playerId + " for the server " + request.origin() + ", it reads them once its handoff timeout ends.");
                return;
            }
            this.publish(List.of(new StorageEvent.SessionFlushed(this.serverId, playerId, request.requestId())));
        });
    }

    /**
     * @return whether the changes of a player owner are written at once, because the player was
     * handed to another server a moment ago
     */
    boolean isHandingOff(@NotNull String owner) {
        Long until = this.handingOff.get(owner);
        if (until == null) return false;
        if (until > System.currentTimeMillis()) return true;
        this.handingOff.remove(owner, until);
        return false;
    }

    /**
     * Sets how long a player handed to another server has their changes written at once.
     */
    void setHandoffModeMillis(long handoffModeMillis) {
        this.handoffModeMillis = handoffModeMillis;
    }

    private void forgetHandoffs() {
        long now = System.currentTimeMillis();
        this.handingOff.values().removeIf(until -> until <= now);
    }

    /**
     * Writes the changes of a player handed to another server at once, so that server sees them.
     */
    private void writeIfHandingOff(VariableRef ref) {
        if (ref.scope() != VariableScope.PLAYER || !this.isHandingOff(ref.owner()) || !this.isLoaded(ref.scope(), ref.owner())) return;
        this.flushOwner(VariableScope.PLAYER, ref.owner());
    }

    /**
     * Reads a variable again after another server changed it.
     *
     * <p>While a write of this server to the same variable is not stored yet, the read waits for
     * it: a value read before that write is stored would lack it, and this server is not told
     * about its own changes. A read during which such a write ran is made again.</p>
     *
     * <p>A change announced while the owner is being read is read again once that read ends, as the
     * read may have run before the change was stored.</p>
     */
    void refresh(@NotNull VariableRef ref) {
        if (!this.isLoaded(ref.scope(), ref.owner())) {
            CompletableFuture<Collection<Variable>> reading = this.loading.get(new OwnerKey(ref.scope(), ref.owner()));
            if (reading != null) reading.whenComplete((loaded, throwable) -> {
                if (throwable == null) this.refresh(ref);
            });
            return;
        }
        long changes;
        synchronized (this.writeLock) {
            LocalWrites writes = this.localWrites.get(ref);
            if (writes != null && writes.running > 0) {
                writes.stale = true;
                return;
            }
            changes = writes == null ? 0 : writes.changes;
        }
        this.store.load(ref).whenComplete((loaded, throwable) -> {
            if (throwable != null) {
                Logger.error("Unable to read the variable " + ref.name() + " changed by another server", throwable);
                return;
            }
            if (!this.applyRemote(ref, loaded.orElse(null), changes)) this.refresh(ref);
        });
    }

    /**
     * @param changes how many local writes of the variable had started or ended when the value
     *                was read
     * @return false when a local write ran since, so the value must be read again
     */
    private boolean applyRemote(VariableRef ref, @Nullable Variable loaded, long changes) {
        synchronized (this.writeLock) {
            LocalWrites writes = this.localWrites.get(ref);
            if (writes != null && writes.running > 0) {
                writes.stale = true;
                return true;
            }
            if ((writes == null ? 0 : writes.changes) != changes) return false;

            OwnerCache cache = this.owners.get(new OwnerKey(ref.scope(), ref.owner()));
            if (cache == null) return true;
            synchronized (cache) {
                VariableMutation waiting = this.pending.get(ref);
                if (waiting instanceof VariableMutation.Increment increment) {
                    cache.values.put(ref.name(), withIncrement(ref, loaded, increment));
                } else if (waiting == null) {
                    if (loaded == null) cache.values.remove(ref.name());
                    else {
                        cache.values.put(ref.name(), loaded);
                        this.names.get(ref.scope()).add(ref.name());
                    }
                }
            }
            return true;
        }
    }

    /**
     * @return a stored value with an addition not stored yet laid over it; an expired value counts
     * as missing, as it does for the store
     */
    private static Variable withIncrement(VariableRef ref, @Nullable Variable stored, VariableMutation.Increment increment) {
        Variable current = stored == null || stored.isExpired() ? null : stored;
        long expiresAt = current == null ? increment.expiresAtIfCreated() : current.expiresAt();
        return Variable.ofNumber(ref, base(current).add(increment.delta()), expiresAt);
    }

    /**
     * Records writes handed to the store. Called with {@link #writeLock} held.
     */
    private long beginWrites(Collection<VariableRef> refs) {
        long now = System.currentTimeMillis();
        long sequence = ++this.writeSequence;
        for (VariableRef ref : refs) {
            LocalWrites writes = this.localWrites.computeIfAbsent(ref, key -> new LocalWrites());
            writes.running++;
            writes.changes++;
            writes.touchedAt = now;
            writes.lastBegun = sequence;
        }
        return sequence;
    }

    /**
     * Records writes the store finished, stored or not, and reads again the variables another
     * server changed meanwhile.
     */
    private void endWrites(Collection<VariableRef> refs) {
        List<VariableRef> stale = new ArrayList<>();
        synchronized (this.writeLock) {
            long now = System.currentTimeMillis();
            for (VariableRef ref : refs) {
                LocalWrites writes = this.localWrites.get(ref);
                if (writes == null) continue;
                writes.running--;
                writes.changes++;
                writes.touchedAt = now;
                if (writes.running == 0 && writes.stale) {
                    writes.stale = false;
                    stale.add(ref);
                }
            }
        }
        stale.forEach(this::refresh);
    }

    /**
     * Forgets the variables without a local write for {@link #LOCAL_WRITES_TTL_MILLIS}, far longer
     * than a read takes.
     */
    private void forgetLocalWrites() {
        long limit = System.currentTimeMillis() - LOCAL_WRITES_TTL_MILLIS;
        synchronized (this.writeLock) {
            this.localWrites.values().removeIf(writes -> writes.running == 0 && writes.touchedAt < limit);
        }
    }

    private void removeUnlessPending(OwnerCache cache, VariableRef ref) {
        if (!this.pending.containsKey(ref)) cache.values.remove(ref.name());
    }

    private void clearUnlessPending(OwnerCache cache, VariableScope scope, String owner) {
        cache.values.keySet().removeIf(name -> !this.pending.containsKey(new VariableRef(scope, owner, name)));
    }

    /**
     * Waits for the server a player comes from to store their data, then records that they are on
     * this server.
     *
     * <p>A proxy lets the player in here before it disconnects them from the other server, so that
     * server is asked to store their changes at once ({@link StorageEvent.SessionFlushRequested});
     * its answer, its release of the player, or the player found no longer held there ends the
     * wait, and {@code session-handoff-timeout} bounds it.</p>
     *
     * <p>When the player was last on another server, the variables this server kept from an
     * earlier visit are forgotten, so they are read again.</p>
     */
    void prepareLogin(@NotNull UUID playerId) {
        if (this.sessions == null) return;

        Optional<SessionStore.PlayerSession> session = this.sessions.load(playerId).join();
        if (session.isPresent() && !session.get().serverId().equals(this.serverId)) {
            if (this.handoffTimeoutMillis > 0 && this.isHeldElsewhere(session.get()) && !this.waitForHandoff(playerId)) {
                Logger.warning("The server " + session.get().serverId() + " did not hand over " + playerId + " within " + this.handoffTimeoutMillis
                        + " ms, their variables are read anyway. Check that it runs the same zMenu version and that messaging-type is not NONE.");
            }
            String owner = playerId.toString();
            synchronized (this.writeLock) {
                if (!this.hasPending(VariableScope.PLAYER, owner)) this.owners.remove(new OwnerKey(VariableScope.PLAYER, owner));
            }
        }

        this.sessions.claim(playerId, this.serverId, System.currentTimeMillis()).join();
    }

    private boolean isHeldElsewhere(SessionStore.PlayerSession session) {
        return session.online() && !session.serverId().equals(this.serverId) && System.currentTimeMillis() - session.heartbeat() < STALE_MILLIS;
    }

    /**
     * @return whether the player was handed over or released before the timeout
     */
    private boolean waitForHandoff(UUID playerId) {
        CompletableFuture<Void> released = this.releases.computeIfAbsent(playerId, id -> new CompletableFuture<>());
        FlushRequest request = new FlushRequest(UUID.randomUUID(), new CompletableFuture<>());
        if (this.broker != null) {
            this.flushRequests.put(playerId, request);
            this.publish(List.of(new StorageEvent.SessionFlushRequested(this.serverId, playerId, request.requestId())));
            this.broker.pollSoon(this.handoffTimeoutMillis);
        }
        CompletableFuture<Object> done = CompletableFuture.anyOf(released, request.answered());
        long deadline = System.currentTimeMillis() + this.handoffTimeoutMillis;
        try {
            while (System.currentTimeMillis() < deadline) {
                try {
                    done.get(Math.min(HANDOFF_POLL_MILLIS, Math.max(1, deadline - System.currentTimeMillis())), TimeUnit.MILLISECONDS);
                    return true;
                } catch (java.util.concurrent.TimeoutException ignored) {
                }
                Optional<SessionStore.PlayerSession> session = this.sessions.load(playerId).join();
                if (session.isEmpty() || !this.isHeldElsewhere(session.get())) return true;
            }
            return false;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception exception) {
            Logger.error("Unable to wait for the release of " + playerId, exception);
            return false;
        } finally {
            this.releases.remove(playerId, released);
            this.flushRequests.remove(playerId, request);
        }
    }

    /**
     * Stores what a leaving player changed, then releases them, so the server they join next reads
     * up-to-date values. A failed write is tried again {@link #RELEASE_ATTEMPTS} times before the
     * player is released anyway, so the next server never waits for a database that stays down.
     * A player who joined this server again while their changes were being written keeps their
     * session: it is claimed again after the release, which could otherwise land after the new claim.
     */
    @NotNull
    CompletableFuture<Void> releasePlayer(@NotNull UUID playerId) {
        CompletableFuture<Void> stored = this.storeLeaving(playerId.toString(), RELEASE_ATTEMPTS);
        if (this.sessions == null) return stored;
        return stored.handle((ignored, throwable) -> null).thenCompose(ignored -> this.releaseSession(playerId));
    }

    private CompletableFuture<Void> releaseSession(UUID playerId) {
        if (this.isOnlineHere(playerId)) return CompletableFuture.completedFuture(null);
        return this.sessions.release(playerId, this.serverId).thenCompose(ignored -> {
            if (this.isOnlineHere(playerId)) return this.sessions.claim(playerId, this.serverId, System.currentTimeMillis());
            this.publish(List.of(new StorageEvent.SessionReleased(this.serverId, playerId)));
            return CompletableFuture.completedFuture(null);
        });
    }

    private boolean isOnlineHere(UUID playerId) {
        OwnerCache cache = this.owners.get(new OwnerKey(VariableScope.PLAYER, playerId.toString()));
        return cache != null && cache.online;
    }

    private CompletableFuture<Void> storeLeaving(String owner, int attempts) {
        CompletableFuture<Void> stored = this.flushOwner(VariableScope.PLAYER, owner);
        if (attempts <= 1) return stored;
        return stored.exceptionallyCompose(throwable -> CompletableFuture.runAsync(() -> {
        }, CompletableFuture.delayedExecutor(RELEASE_RETRY_MILLIS, TimeUnit.MILLISECONDS)).thenCompose(ignored -> this.storeLeaving(owner, attempts - 1)));
    }

    private CompletableFuture<Void> flushOwner(VariableScope scope, String owner) {
        synchronized (this.writeLock) {
            List<VariableMutation> mutations = this.drain(ref -> ref.scope() == scope && ref.owner().equals(owner));
            return this.applyAndPublish(mutations);
        }
    }

    private CompletableFuture<Void> applyAndPublish(List<VariableMutation> mutations) {
        return this.applyAndPublish(mutations, true);
    }

    /**
     * Writes changes and tells the other servers. When a batch of several changes fails as a whole, each change is
     * written again on its own, so a change the database refuses (a name too long, a number out of range) holds back
     * and drops only itself.
     *
     * @param isolate whether a failed batch is split into single writes; a single write that fails is put back
     * @return completes once the changes are stored, or fails once every write of a failed batch has ended
     */
    private CompletableFuture<Void> applyAndPublish(List<VariableMutation> mutations, boolean isolate) {
        if (mutations.isEmpty()) return CompletableFuture.completedFuture(null);
        List<VariableRef> refs = new ArrayList<>(mutations.size());
        mutations.forEach(mutation -> refs.add(mutation.ref()));
        long clearsBefore;
        long sequence;
        synchronized (this.writeLock) {
            clearsBefore = this.clearCount;
            sequence = this.beginWrites(refs);
        }
        CompletableFuture<Void> applied = this.store.apply(mutations);
        return (isolate ? this.logFailure(applied, "write the variables") : applied)
                .handle((ignored, throwable) -> throwable)
                .thenCompose(throwable -> {
                    if (throwable == null) {
                        refs.forEach(this.failedWrites::remove);
                        this.endWrites(refs);
                        this.publishChanged(refs);
                        return CompletableFuture.<Void>completedFuture(null);
                    }
                    if (isolate && mutations.size() > 1 && !(unwrap(throwable) instanceof UnappliedMutationsException)) {
                        List<CompletableFuture<Void>> singles = new ArrayList<>(mutations.size());
                        synchronized (this.writeLock) {
                            for (VariableMutation mutation : mutations) {
                                if (!this.clearedSince(clearsBefore, mutation.ref())) singles.add(this.applyAndPublish(List.of(mutation), false));
                            }
                        }
                        this.endWrites(refs);
                        return CompletableFuture.allOf(singles.toArray(new CompletableFuture[0])).<Void>handle((done, failure) -> {
                            throw failure(throwable);
                        });
                    }
                    this.requeue(mutations, throwable, clearsBefore, sequence);
                    this.endWrites(refs);
                    return CompletableFuture.<Void>failedFuture(unwrap(throwable));
                });
    }

    /**
     * Remembers a delete, so a write that started before it and fails is not tried again over it.
     * Called with {@link #writeLock} held.
     */
    private void recordClear(Predicate<VariableRef> cleared) {
        long now = System.currentTimeMillis();
        this.clearCount++;
        this.clears.addLast(new Clear(this.clearCount, cleared, now));
        while (!this.clears.isEmpty() && this.clears.peekFirst().at() < now - CLEAR_MEMORY_MILLIS) this.clears.removeFirst();
    }

    /**
     * @return whether a delete covering the variable ran after the given {@link #clearCount}.
     * Called with {@link #writeLock} held.
     */
    private boolean clearedSince(long clearsBefore, VariableRef ref) {
        if (this.clearCount == clearsBefore) return false;
        for (Clear clear : this.clears) {
            if (clear.number() > clearsBefore && clear.cleared().test(ref)) return true;
        }
        return false;
    }

    /**
     * @return whether a write of the variable was handed to the store after the given one.
     * Called with {@link #writeLock} held.
     */
    private boolean startedSince(long sequence, VariableRef ref) {
        LocalWrites writes = this.localWrites.get(ref);
        return writes != null && writes.lastBegun > sequence;
    }

    /**
     * @return the change writing the value a player or server variable has in memory, or null for
     * a global variable or an owner not read
     */
    private @Nullable VariableMutation inMemory(VariableRef ref) {
        if (ref.scope() == VariableScope.GLOBAL) return null;
        OwnerCache cache = this.owners.get(new OwnerKey(ref.scope(), ref.owner()));
        if (cache == null || !cache.loaded) return null;
        Variable variable = cache.values.get(ref.name());
        return variable == null ? new VariableMutation.Delete(ref) : new VariableMutation.Set(variable);
    }

    private static CompletionException failure(Throwable throwable) {
        return throwable instanceof CompletionException completion ? completion : new CompletionException(throwable);
    }

    private static Throwable unwrap(Throwable throwable) {
        return throwable instanceof CompletionException && throwable.getCause() != null ? throwable.getCause() : throwable;
    }

    /**
     * Puts the changes a failed write did not store back in front of the ones made since, so the
     * next batch writes them. A change failing {@link #MAX_WRITE_ATTEMPTS} times is dropped, so one
     * the database always refuses cannot hold back every other one. A change to a variable deleted
     * since the write started is dropped, so the delete is not undone. A player forgotten meanwhile
     * is read again, since a batch only takes the changes of players whose variables are read.
     *
     * <p>When a later write of the same variable was already handed to the store, the failed change
     * can no longer be written before it: a player or server variable, which only this server
     * writes, is written again with the value it has in memory, which holds every change made
     * here.</p>
     *
     * @param clearsBefore {@link #clearCount} when the write started
     * @param sequence     the number {@link #beginWrites} gave the failed write
     */
    private void requeue(List<VariableMutation> mutations, Throwable throwable, long clearsBefore, long sequence) {
        Throwable cause = throwable instanceof CompletionException && throwable.getCause() != null ? throwable.getCause() : throwable;
        List<VariableMutation> unapplied = cause instanceof UnappliedMutationsException partial ? partial.getUnapplied() : mutations;
        Set<String> unloaded = new HashSet<>();
        synchronized (this.writeLock) {
            for (VariableMutation failed : unapplied) {
                VariableRef ref = failed.ref();
                if (this.clearedSince(clearsBefore, ref)) {
                    this.failedWrites.remove(ref);
                    continue;
                }
                int attempts = this.failedWrites.merge(ref, 1, Integer::sum);
                if (attempts >= MAX_WRITE_ATTEMPTS) {
                    this.failedWrites.remove(ref);
                    Logger.error("The variable " + ref.name() + " of " + ref.owner() + " could not be written after " + attempts + " attempts, its change is dropped.", null);
                    continue;
                }
                VariableMutation current = this.startedSince(sequence, ref) ? this.inMemory(ref) : null;
                if (current != null) this.pending.put(ref, current);
                else this.pending.compute(ref, (key, newer) -> newer == null ? failed : merge(failed, newer));
                if (ref.scope() == VariableScope.PLAYER && !this.isLoaded(ref.scope(), ref.owner())) unloaded.add(ref.owner());
            }
        }
        unloaded.forEach(owner -> this.loadInBackground(VariableScope.PLAYER, owner));
    }

    /**
     * @return the owner of a scope: the given player for {@link VariableScope#PLAYER}, this server
     * for {@link VariableScope#SERVER}, everyone for {@link VariableScope#GLOBAL}
     */
    @Override
    public @NotNull String ownerOf(@NotNull VariableScope scope, @Nullable UUID playerId) {
        return switch (scope) {
            case PLAYER -> {
                if (playerId == null) throw new IllegalArgumentException("A player variable needs a player");
                yield playerId.toString();
            }
            case SERVER -> this.serverId;
            case GLOBAL -> VariableRef.GLOBAL_OWNER;
        };
    }

    @Override
    public @NotNull VariableRef ref(@NotNull VariableScope scope, @Nullable UUID playerId, @NotNull String name) {
        return new VariableRef(scope, this.ownerOf(scope, playerId), name);
    }

    @Override
    public @NotNull String serverId() {
        return this.serverId;
    }

    private OwnerCache cache(VariableScope scope, String owner) {
        return this.owners.computeIfAbsent(new OwnerKey(scope, owner), key -> new OwnerCache());
    }

    private @Nullable OwnerCache existing(VariableRef ref) {
        OwnerCache cache = this.owners.get(new OwnerKey(ref.scope(), ref.owner()));
        if (cache != null) cache.touch();
        return cache;
    }

    /**
     * @return whether the variables of an owner are in memory
     */
    public boolean isLoaded(@NotNull VariableScope scope, @NotNull String owner) {
        OwnerCache cache = this.owners.get(new OwnerKey(scope, owner));
        return cache != null && cache.loaded;
    }

    @Override
    public @NotNull Optional<Variable> getCached(@NotNull VariableRef ref) {
        OwnerCache cache = this.existing(ref);
        if (cache == null) return Optional.empty();
        Variable variable = cache.values.get(ref.name());
        if (variable == null) return Optional.empty();
        if (variable.isExpired()) {
            cache.values.remove(ref.name(), variable);
            return Optional.empty();
        }
        return Optional.of(variable);
    }

    @Override
    public @NotNull CompletableFuture<Optional<Variable>> get(@NotNull VariableRef ref) {
        return this.load(ref.scope(), ref.owner()).thenApply(loaded -> this.getCached(ref));
    }

    @Override
    public @NotNull Collection<Variable> getCachedAll(@NotNull VariableScope scope, @NotNull String owner) {
        OwnerCache cache = this.owners.get(new OwnerKey(scope, owner));
        if (cache == null) return List.of();
        cache.touch();
        List<Variable> variables = new ArrayList<>();
        cache.values.values().forEach(variable -> {
            if (!variable.isExpired()) variables.add(variable);
        });
        return variables;
    }

    /**
     * @return every variable of a scope in memory, for every owner
     */
    public @NotNull List<Variable> getCachedScope(@NotNull VariableScope scope) {
        List<Variable> variables = new ArrayList<>();
        this.owners.forEach((key, cache) -> {
            if (key.scope() == scope) cache.values.values().forEach(variable -> {
                if (!variable.isExpired()) variables.add(variable);
            });
        });
        return variables;
    }

    /**
     * Reads an owner unless it is in memory. Two calls for the same owner share one read. Values
     * changed in memory before the read completes are kept, and additions still waiting to be
     * written are added to what was read.
     */
    @Override
    public @NotNull CompletableFuture<Collection<Variable>> load(@NotNull VariableScope scope, @NotNull String owner) {
        OwnerKey key = new OwnerKey(scope, owner);
        OwnerCache existing = this.owners.get(key);
        if (existing != null && existing.loaded) {
            existing.touch();
            return CompletableFuture.completedFuture(this.getCachedAll(scope, owner));
        }

        CompletableFuture<Collection<Variable>> created = new CompletableFuture<>();
        CompletableFuture<Collection<Variable>> running = this.loading.putIfAbsent(key, created);
        if (running != null) return running;

        this.store.loadOwner(scope, owner).whenComplete((variables, throwable) -> {
            this.loading.remove(key, created);
            if (throwable != null) {
                created.completeExceptionally(throwable);
                return;
            }
            OwnerCache cache = this.cache(scope, owner);
            synchronized (cache) {
                Map<String, Variable> stored = new HashMap<>();
                for (Variable variable : variables) {
                    this.names.get(scope).add(variable.ref().name());
                    stored.put(variable.ref().name(), variable);
                    if (!this.pending.containsKey(variable.ref())) cache.values.putIfAbsent(variable.ref().name(), variable);
                }
                this.pending.forEach((ref, waiting) -> {
                    if (ref.scope() != scope || !ref.owner().equals(owner)) return;
                    switch (waiting) {
                        case VariableMutation.Set set -> cache.values.put(ref.name(), set.variable());
                        case VariableMutation.Delete ignored -> cache.values.remove(ref.name());
                        case VariableMutation.Increment increment -> cache.values.put(ref.name(), withIncrement(ref, stored.get(ref.name()), increment));
                    }
                });
                cache.loaded = true;
            }
            cache.touch();
            created.complete(this.getCachedAll(scope, owner));
        });
        return created;
    }

    private static BigDecimal base(@Nullable Variable variable) {
        return variable == null || variable.number() == null ? BigDecimal.ZERO : variable.number();
    }

    /**
     * @param ttl how long a value lasts; null, zero or negative for ever, and at most
     *            {@link #MAX_TTL}, so a huge number of seconds never overflows
     * @return when it expires, in milliseconds since the epoch, or 0 for never
     */
    public static long expiresAt(@Nullable Duration ttl) {
        if (ttl == null || ttl.isZero() || ttl.isNegative()) return 0;
        return System.currentTimeMillis() + (ttl.compareTo(MAX_TTL) > 0 ? MAX_TTL : ttl).toMillis();
    }

    /**
     * @param seconds how many seconds a value lasts; 0 or less for ever
     * @return when it expires, as {@link #expiresAt(Duration)}
     */
    public static long expiresAfterSeconds(long seconds) {
        return expiresAt(seconds <= 0 ? null : Duration.ofSeconds(seconds));
    }

    @Override
    public void set(@NotNull VariableRef ref, @NotNull String value, @Nullable Duration ttl) {
        this.set(ref, value, expiresAt(ttl));
    }

    @Override
    public void set(@NotNull VariableRef ref, @NotNull String value, long expiresAt) {
        Variable variable = Variable.of(ref, value, expiresAt);
        this.cache(ref.scope(), ref.owner()).values.put(ref.name(), variable);
        this.names.get(ref.scope()).add(ref.name());
        this.write(new VariableMutation.Set(variable));
    }

    @Override
    public @NotNull CompletableFuture<BigDecimal> increment(@NotNull VariableRef ref, @NotNull BigDecimal delta, @Nullable Duration ttl) {
        long expiresAtIfCreated = expiresAt(ttl);
        OwnerCache cache = this.cache(ref.scope(), ref.owner());
        Variable updated;
        synchronized (cache) {
            Variable current = cache.values.get(ref.name());
            if (current != null && current.isExpired()) current = null;
            updated = Variable.ofNumber(ref, base(current).add(delta), current == null ? expiresAtIfCreated : current.expiresAt());
            cache.values.put(ref.name(), updated);
        }
        this.names.get(ref.scope()).add(ref.name());

        VariableMutation.Increment increment = new VariableMutation.Increment(ref, delta, expiresAtIfCreated);
        if (ref.scope() == VariableScope.PLAYER) {
            synchronized (this.writeLock) {
                this.pending.merge(ref, increment, ZVariableService::merge);
            }
            if (this.isLoaded(ref.scope(), ref.owner())) {
                this.writeIfHandingOff(ref);
                return CompletableFuture.completedFuture(updated.number());
            }
            return this.loadInBackground(ref.scope(), ref.owner())
                    .thenApply(loaded -> this.getCached(ref).map(Variable::number).orElse(updated.number()));
        }

        CompletableFuture<BigDecimal> result;
        List<VariableRef> refs = List.of(ref);
        long clearsBefore;
        long sequence;
        synchronized (this.writeLock) {
            clearsBefore = this.clearCount;
            sequence = this.beginWrites(refs);
            result = this.store.incrementAndGet(ref, delta, expiresAtIfCreated);
        }
        return result.whenComplete((value, throwable) -> {
            if (throwable != null) {
                Logger.error("Unable to add to the variable " + ref.name() + ", it will be written with the next batch", throwable);
                this.requeue(List.of(increment), throwable, clearsBefore, sequence);
                this.endWrites(refs);
                return;
            }
            synchronized (cache) {
                cache.values.replace(ref.name(), updated, Variable.ofNumber(ref, value, updated.expiresAt()));
            }
            this.endWrites(refs);
            this.publishChanged(refs);
        });
    }

    @Override
    public void delete(@NotNull VariableRef ref) {
        OwnerCache cache = this.owners.get(new OwnerKey(ref.scope(), ref.owner()));
        if (cache != null) cache.values.remove(ref.name());
        this.write(new VariableMutation.Delete(ref));
    }

    /**
     * Reads an owner unless it is in memory, logging a failure. Player changes of an owner not
     * read yet stay buffered until the read completes.
     */
    private CompletableFuture<Collection<Variable>> loadInBackground(VariableScope scope, String owner) {
        return this.logFailure(this.load(scope, owner), "load the " + scope.id() + " variables of " + owner);
    }

    /**
     * Combines a change with the one already waiting for the same variable.
     */
    static VariableMutation merge(VariableMutation waiting, VariableMutation next) {
        if (!(next instanceof VariableMutation.Increment increment)) return next;
        return switch (waiting) {
            case VariableMutation.Increment previous -> new VariableMutation.Increment(previous.ref(), previous.delta().add(increment.delta()), previous.expiresAtIfCreated());
            case VariableMutation.Set set -> new VariableMutation.Set(Variable.ofNumber(set.ref(), base(set.variable()).add(increment.delta()), set.variable().expiresAt()));
            case VariableMutation.Delete delete -> new VariableMutation.Set(Variable.ofNumber(delete.ref(), increment.delta(), increment.expiresAtIfCreated()));
        };
    }

    /**
     * Player changes wait for the next batch; server and global changes are written at once.
     *
     * <p>A batch only takes the changes of players whose variables are read, so the variables of
     * an offline player are read here, otherwise their change would wait until zMenu stops.</p>
     */
    private void write(VariableMutation mutation) {
        VariableRef ref = mutation.ref();
        synchronized (this.writeLock) {
            if (ref.scope() != VariableScope.PLAYER) {
                this.applyAndPublish(List.of(mutation));
                return;
            }
            this.pending.merge(ref, mutation, ZVariableService::merge);
        }
        if (!this.isLoaded(ref.scope(), ref.owner())) this.loadInBackground(ref.scope(), ref.owner());
        else this.writeIfHandingOff(ref);
    }

    /**
     * Hands the waiting player changes to the store.
     *
     * <p>Changes of a player whose variables are still being read are kept for a later batch: the
     * read adds them to the values it finds, which is only right if the database does not have them
     * yet. When zMenu stops, everything is written.</p>
     *
     * @param all whether to also write the changes of players not read yet, when zMenu stops
     * @return completes once they are stored
     */
    public @NotNull CompletableFuture<Void> flush(boolean all) {
        synchronized (this.writeLock) {
            List<VariableMutation> mutations = this.drain(ref -> all || this.isLoaded(ref.scope(), ref.owner()));
            return this.applyAndPublish(mutations);
        }
    }

    private List<VariableMutation> drain(Predicate<VariableRef> filter) {
        List<VariableMutation> drained = new ArrayList<>();
        for (Map.Entry<VariableRef, VariableMutation> entry : this.pending.entrySet()) {
            if (filter.test(entry.getKey()) && this.pending.remove(entry.getKey(), entry.getValue())) {
                drained.add(entry.getValue());
            }
        }
        return drained;
    }

    /**
     * @return whether a change of this owner waits for the next batch
     */
    public boolean hasPending(@NotNull VariableScope scope, @NotNull String owner) {
        for (VariableRef ref : this.pending.keySet()) {
            if (ref.scope() == scope && ref.owner().equals(owner)) return true;
        }
        return false;
    }

    @Override
    public @NotNull CompletableFuture<Void> deleteName(@NotNull VariableScope scope, @NotNull String name) {
        this.owners.forEach((key, cache) -> {
            if (key.scope() == scope) cache.values.remove(name);
        });
        this.names.get(scope).remove(name);
        synchronized (this.writeLock) {
            this.drain(ref -> ref.scope() == scope && ref.name().equals(name));
            this.recordClear(ref -> ref.scope() == scope && ref.name().equals(name));
            return this.logFailure(this.store.deleteName(scope, name), "delete the variable " + name)
                    .thenRun(() -> this.publishCleared(scope, new StorageEvent.NameCleared(this.serverId, scope, name)));
        }
    }

    @Override
    public @NotNull CompletableFuture<Void> deleteOwner(@NotNull VariableScope scope, @NotNull String owner) {
        OwnerCache cache = this.owners.get(new OwnerKey(scope, owner));
        if (cache != null) cache.values.clear();
        synchronized (this.writeLock) {
            this.drain(ref -> ref.scope() == scope && ref.owner().equals(owner));
            this.recordClear(ref -> ref.scope() == scope && ref.owner().equals(owner));
            return this.logFailure(this.store.deleteOwner(scope, owner), "delete the variables of " + owner)
                    .thenRun(() -> this.publishCleared(scope, new StorageEvent.OwnerCleared(this.serverId, scope, owner)));
        }
    }

    @Override
    public @NotNull CompletableFuture<Void> deleteScope(@NotNull VariableScope scope) {
        this.owners.forEach((key, cache) -> {
            if (key.scope() == scope) cache.values.clear();
        });
        this.names.get(scope).clear();
        synchronized (this.writeLock) {
            this.drain(ref -> ref.scope() == scope);
            this.recordClear(ref -> ref.scope() == scope);
            return this.logFailure(this.store.deleteScope(scope), "delete the " + scope.id() + " variables")
                    .thenRun(() -> this.publishCleared(scope, new StorageEvent.ScopeCleared(this.serverId, scope)));
        }
    }

    @Override
    public @NotNull Set<String> names(@NotNull VariableScope scope) {
        Set<String> found = new HashSet<>(this.names.get(scope));
        this.owners.forEach((key, cache) -> {
            if (key.scope() == scope) found.addAll(cache.values.keySet());
        });
        return found;
    }

    /**
     * Reads a player's variables before they join, so a menu never sees a player whose values are
     * missing. If they cannot be read the player is turned away, since adding to a value that was
     * not read would replace it.
     */
    @EventHandler(priority = EventPriority.LOW)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) return;

        try {
            this.prepareLogin(event.getUniqueId());
            this.load(VariableScope.PLAYER, event.getUniqueId().toString()).get(PRE_LOGIN_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (Exception exception) {
            if (exception instanceof InterruptedException) Thread.currentThread().interrupt();
            Logger.error("Unable to load the player data of " + event.getName() + " (" + event.getUniqueId() + ")", exception);
            Component reason = MessageUtils.component(Message.PLAYERS_DATA_LOAD_ERROR, new Placeholders(), null);
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, reason);
            return;
        }

        if (this.sessions != null) {
            UUID playerId = event.getUniqueId();
            this.plugin.getScheduler().runLaterAsync(() -> this.releaseIfAbsent(playerId), JOIN_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        }
    }

    /**
     * Releases the session claimed for a login another listener refused, so the next server the
     * player joins does not wait for this one.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLoginResult(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) this.releaseIfAbsent(event.getUniqueId());
    }

    /**
     * Releases a session claimed for a login that never ended in a join, such as a player turned
     * away by a ban or the whitelist after the pre-login. A player who joins later claims it again.
     */
    void releaseIfAbsent(@NotNull UUID playerId) {
        if (this.sessions == null || Bukkit.getPlayer(playerId) != null) return;
        OwnerCache cache = this.owners.get(new OwnerKey(VariableScope.PLAYER, playerId.toString()));
        if (cache != null && cache.online) return;
        this.releasePlayer(playerId);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        this.joined(event.getPlayer().getUniqueId());
    }

    void joined(@NotNull UUID playerId) {
        String owner = playerId.toString();
        this.cache(VariableScope.PLAYER, owner).setOnline(true);
        this.load(VariableScope.PLAYER, owner);
        if (this.sessions != null) this.logFailure(this.sessions.claim(playerId, this.serverId, System.currentTimeMillis()), "claim the session of " + playerId);
    }

    /**
     * Keeps the variables of a player who leaves for {@link #OFFLINE_TTL_MILLIS}, so a player who
     * reconnects at once never reads values older than the ones still waiting to be written.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        this.left(event.getPlayer().getUniqueId());
    }

    @NotNull
    CompletableFuture<Void> left(@NotNull UUID playerId) {
        OwnerCache cache = this.owners.get(new OwnerKey(VariableScope.PLAYER, playerId.toString()));
        if (cache != null) cache.setOnline(false);
        return this.releasePlayer(playerId);
    }

    /**
     * Forgets offline players nobody looked up recently, once nothing of theirs waits to be
     * written. It holds {@link #writeLock}, which every change takes to wait for the next batch,
     * so a change is either seen here or made after the player is forgotten, and then reads them
     * again.
     */
    void evictOfflinePlayers() {
        long limit = System.currentTimeMillis() - OFFLINE_TTL_MILLIS;
        synchronized (this.writeLock) {
            this.owners.entrySet().removeIf(entry -> {
                OwnerKey key = entry.getKey();
                OwnerCache cache = entry.getValue();
                return key.scope() == VariableScope.PLAYER && !cache.online && cache.lastAccess < limit && !this.hasPending(key.scope(), key.owner());
            });
        }
        this.forgetLocalWrites();
        this.forgetHandoffs();
    }

    private void purgeExpired() {
        this.logFailure(this.store.deleteExpired(System.currentTimeMillis()), "delete the expired variables");
    }

    /**
     * @return how many player changes wait for the next batch
     */
    public int getPendingCount() {
        return this.pending.size();
    }

    /**
     * @return how many owners have their variables in memory
     */
    public int getCachedOwners() {
        return this.owners.size();
    }

    private <T> CompletableFuture<T> logFailure(CompletableFuture<T> future, String action) {
        return future.whenComplete((result, throwable) -> {
            if (throwable != null) Logger.error("Unable to " + action, throwable);
        });
    }

    private record OwnerKey(VariableScope scope, String owner) {
    }

    private record FlushRequest(UUID requestId, CompletableFuture<Void> answered) {
    }

    private record Clear(long number, Predicate<VariableRef> cleared, long at) {
    }

    private static final class LocalWrites {

        private int running;
        private long changes;
        private long lastBegun;
        private long touchedAt;
        private boolean stale;
    }

    private static final class OwnerCache {

        private final Map<String, Variable> values = new ConcurrentHashMap<>();
        private volatile boolean loaded;
        private volatile boolean online;
        private volatile long lastAccess = System.currentTimeMillis();

        private void touch() {
            this.lastAccess = System.currentTimeMillis();
        }

        private void setOnline(boolean online) {
            this.online = online;
            this.touch();
        }
    }
}
