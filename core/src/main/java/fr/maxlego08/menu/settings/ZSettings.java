package fr.maxlego08.menu.settings;

import fr.maxlego08.menu.api.event.SettingsChangeEvent;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingChange;
import fr.maxlego08.menu.api.settings.SettingListener;
import fr.maxlego08.menu.api.settings.SettingMessage;
import fr.maxlego08.menu.api.settings.SettingMessages;
import fr.maxlego08.menu.api.settings.SettingProblem;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.settings.SettingsChangeCause;
import fr.maxlego08.menu.api.settings.SettingsCommitResult;
import fr.maxlego08.menu.api.settings.SettingsCommitStatus;
import fr.maxlego08.menu.api.settings.SettingsListener;
import fr.maxlego08.menu.api.settings.SettingsLoad;
import fr.maxlego08.menu.api.settings.SettingsSchema;
import fr.maxlego08.menu.api.settings.SettingsSnapshot;
import fr.maxlego08.menu.api.settings.SettingsTransaction;
import fr.maxlego08.menu.api.settings.SettingsUpdate;
import net.kyori.adventure.key.Key;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;

/**
 * The live {@link Settings} of a schema, backed by a {@link SettingsFileStore}.
 * <p>
 * A commit checks the values and the actor on the caller's thread, fires {@link SettingsChangeEvent} on the global
 * region thread, writes the file off the server threads, then swaps the snapshot and tells the listeners on the global
 * region thread. Commits are serialized; one based on values that changed since ends in a conflict.
 */
public final class ZSettings implements Settings {

    private final Key key;
    private final Plugin plugin;
    private final SettingsSchema schema;
    private final SettingsFileStore store;
    private final SettingsRuntime runtime;
    private final AtomicReference<SettingsSnapshot> snapshot;
    private final List<SettingsListener> listeners = new CopyOnWriteArrayList<>();
    private final Object commitLock = new Object();
    private volatile List<SettingProblem> problems = List.of();

    public ZSettings(@NotNull Key key, @NotNull Plugin plugin, @NotNull SettingsSchema schema, @NotNull SettingsFileStore store, @NotNull SettingsRuntime runtime) {
        this.key = key;
        this.plugin = plugin;
        this.schema = schema;
        this.store = store;
        this.runtime = runtime;
        this.snapshot = new AtomicReference<>(schema.defaults());
    }

    @Override
    public @NotNull Key key() {
        return this.key;
    }

    @Override
    public @NotNull Plugin plugin() {
        return this.plugin;
    }

    @Override
    public @NotNull SettingsSchema schema() {
        return this.schema;
    }

    @Override
    public @NotNull SettingsSnapshot snapshot() {
        return this.snapshot.get();
    }

    @Override
    public @NotNull List<SettingProblem> problems() {
        return this.problems;
    }

    @Override
    public @NotNull SettingsTransaction edit() {
        return new ZSettingsTransaction(this, this.snapshot.get());
    }

    @Override
    public @NotNull SettingsLoad reload() {
        SettingsLoad load;
        SettingsSnapshot before;
        synchronized (this.commitLock) {
            load = this.read();
            before = this.snapshot.getAndSet(load.snapshot());
            this.problems = load.problems();
        }
        for (SettingProblem problem : load.problems()) {
            this.runtime.logger().warning("[" + this.key.asString() + "] " + this.store.file().getName() + ", " + problem);
        }
        List<SettingChange<?>> changes = load.snapshot().changesSince(before);
        if (!changes.isEmpty()) {
            SettingsUpdate update = new SettingsUpdate(this, SettingsChangeCause.RELOAD, null, before, load.snapshot(), changes);
            this.runtime.sync(() -> this.notify(update));
        }
        return load;
    }

    private SettingsLoad read() {
        try {
            return this.schema.read(this.store.load());
        } catch (IOException | InvalidConfigurationException exception) {
            this.runtime.logger().log(Level.SEVERE, "[" + this.key.asString() + "] Cannot read " + this.store.file().getName()
                    + ", the default values are used and changes are refused until it is fixed: " + exception.getMessage());
            return new SettingsLoad(this.schema.defaults(), List.of(new SettingProblem(null, SettingMessages.message(SettingMessages.UNREADABLE_FILE, "reason", String.valueOf(exception.getMessage())))));
        }
    }

    @Override
    public @NotNull <T> Runnable listen(@NotNull Setting<T> setting, @NotNull SettingListener<? super T> listener) {
        if (!this.schema.contains(setting)) {
            throw new IllegalArgumentException(setting + " is not in the schema " + this.schema.id());
        }
        return this.listen(update -> {
            if (update.changed(setting)) {
                listener.onChange(update.before().get(setting), update.after().get(setting));
            }
        });
    }

    @Override
    public @NotNull Runnable listen(@NotNull SettingsListener listener) {
        Objects.requireNonNull(listener, "listener");
        this.listeners.add(listener);
        return () -> this.listeners.remove(listener);
    }

    @NotNull
    CompletableFuture<SettingsCommitResult> commit(@NotNull ZSettingsTransaction transaction, @Nullable CommandSender actor) {
        SettingsSnapshot base = transaction.base();
        SettingsSnapshot pending = transaction.pending();
        List<SettingChange<?>> changes = transaction.changes();
        if (changes.isEmpty()) {
            return CompletableFuture.completedFuture(result(SettingsCommitStatus.NO_CHANGES, changes, Map.of(), null));
        }
        Map<Setting<?>, List<SettingMessage>> invalid = transaction.validate();
        if (!invalid.isEmpty()) {
            return CompletableFuture.completedFuture(result(SettingsCommitStatus.INVALID, changes, invalid, SettingMessages.message(SettingMessages.COMMIT_INVALID)));
        }
        Map<Setting<?>, List<SettingMessage>> denied = new LinkedHashMap<>();
        for (SettingChange<?> change : changes) {
            if (!this.runtime.canEdit(actor, this, change.setting())) {
                denied.put(change.setting(), List.of(SettingMessages.message(SettingMessages.NOT_ALLOWED)));
            }
        }
        if (!denied.isEmpty()) {
            return CompletableFuture.completedFuture(result(SettingsCommitStatus.DENIED, changes, denied, SettingMessages.message(SettingMessages.COMMIT_DENIED)));
        }
        if (this.snapshot.get() != base) {
            return CompletableFuture.completedFuture(conflict(changes, SettingMessages.message(SettingMessages.COMMIT_CHANGED)));
        }

        CompletableFuture<SettingsCommitResult> future = new CompletableFuture<>();
        this.runtime.sync(() -> {
            try {
                SettingsChangeEvent event = new SettingsChangeEvent(this, actor, base, pending, changes);
                if (!this.runtime.fire(event)) {
                    SettingMessage message = event.getCancelMessage() == null ? SettingMessages.message(SettingMessages.COMMIT_CANCELLED) : SettingMessage.of(event.getCancelMessage());
                    future.complete(result(SettingsCommitStatus.CANCELLED, changes, Map.of(), message));
                    return;
                }
                this.runtime.async(() -> this.write(base, pending, changes, actor, future));
            } catch (RuntimeException exception) {
                this.runtime.logger().log(Level.SEVERE, "[" + this.key.asString() + "] Settings change failed", exception);
                future.complete(result(SettingsCommitStatus.FAILED, changes, Map.of(), SettingMessages.message(SettingMessages.COMMIT_FAILED, "reason", String.valueOf(exception.getMessage()))));
            }
        });
        return future;
    }

    private void write(SettingsSnapshot base, SettingsSnapshot pending, List<SettingChange<?>> changes, CommandSender actor,
                       CompletableFuture<SettingsCommitResult> future) {
        List<Setting<?>> changed = changes.stream().<Setting<?>>map(SettingChange::setting).toList();
        try {
            synchronized (this.commitLock) {
                if (this.snapshot.get() != base) {
                    future.complete(conflict(changes, SettingMessages.message(SettingMessages.COMMIT_CHANGED)));
                    return;
                }
                this.store.save(this.schema, pending, changed);
                this.snapshot.set(pending);
                List<SettingProblem> remaining = new ArrayList<>(this.problems);
                remaining.removeIf(problem -> changed.contains(problem.setting()));
                this.problems = List.copyOf(remaining);
            }
        } catch (SettingsConflictException exception) {
            future.complete(conflict(changes, exception.message()));
            return;
        } catch (IOException | RuntimeException exception) {
            this.runtime.logger().log(Level.SEVERE, "[" + this.key.asString() + "] Cannot write " + this.store.file().getName(), exception);
            future.complete(result(SettingsCommitStatus.FAILED, changes, Map.of(), SettingMessages.message(SettingMessages.COMMIT_WRITE_FAILED, "reason", String.valueOf(exception.getMessage()))));
            return;
        }
        this.audit(actor, changes);
        this.runtime.sync(() -> {
            this.notify(new SettingsUpdate(this, SettingsChangeCause.EDIT, actor, base, pending, changes));
            future.complete(result(SettingsCommitStatus.APPLIED, changes, Map.of(), null));
        });
    }

    private void audit(CommandSender actor, List<SettingChange<?>> changes) {
        String who = actor == null ? this.plugin.getName() : actor.getName();
        for (SettingChange<?> change : changes) {
            this.runtime.logger().info("[" + this.key.asString() + "] " + who + " changed " + change.setting().path() + ": "
                    + formatted(change.setting(), change.oldValue()) + " -> " + formatted(change.setting(), change.newValue()));
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> String formatted(Setting<T> setting, Object value) {
        return setting.format((T) value).replace("\n", ", ");
    }

    private void notify(SettingsUpdate update) {
        for (SettingsListener listener : this.listeners) {
            try {
                listener.onUpdate(update);
            } catch (RuntimeException exception) {
                this.runtime.logger().log(Level.SEVERE, "[" + this.key.asString() + "] A settings listener failed", exception);
            }
        }
    }

    private static SettingsCommitResult conflict(List<SettingChange<?>> changes, SettingMessage message) {
        return result(SettingsCommitStatus.CONFLICT, changes, Map.of(), message);
    }

    private static SettingsCommitResult result(SettingsCommitStatus status, List<SettingChange<?>> changes, Map<Setting<?>, List<SettingMessage>> problems, SettingMessage message) {
        return new SettingsCommitResult(status, changes, problems, message);
    }

    @Override
    public String toString() {
        return "ZSettings{" + this.key.asString() + "}";
    }
}
