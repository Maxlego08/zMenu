package fr.maxlego08.menu.registry;

import fr.maxlego08.menu.api.registry.KeyedRegistry;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.registry.RegistrationException;
import fr.maxlego08.menu.api.registry.RegistryAccess;
import fr.maxlego08.menu.api.registry.RegistryListener;
import fr.maxlego08.menu.api.registry.RegistryManager;
import fr.maxlego08.menu.api.registry.RegistryType;
import fr.maxlego08.menu.api.registry.reload.ReloadReport;
import fr.maxlego08.menu.api.registry.reload.ReloadReporter;
import fr.maxlego08.menu.api.registry.reload.ReloadValidator;
import fr.maxlego08.menu.api.registry.reload.ReloadableProvider;
import fr.maxlego08.menu.api.registry.reload.ReloadableRegistry;
import fr.maxlego08.menu.api.registry.WritableRegistry;
import fr.maxlego08.menu.zcore.logger.Logger;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

public final class ZRegistryManager implements RegistryManager {

    private final Map<Key, KeyedRegistry<?>> registries = new ConcurrentHashMap<>();
    private final Map<Key, RegistryType<?>> types = new ConcurrentHashMap<>();
    private final List<RegistryType<?>> creationOrder = new CopyOnWriteArrayList<>();
    private final Map<Key, List<Provider<?>>> providers = new LinkedHashMap<>();
    private final Map<Key, List<Validator<?>>> validators = new LinkedHashMap<>();
    private final Map<Key, List<RegistryListener<?>>> reloadListeners = new ConcurrentHashMap<>();
    private final Map<Key, String> creators = new ConcurrentHashMap<>();
    private final AtomicLong otherMenusRevision = new AtomicLong();

    /**
     * To call when another plugin loads or removes a menu: they are not in the registries.
     */
    public void otherMenusChanged() {
        this.otherMenusRevision.incrementAndGet();
    }

    /**
     * @return a number that grows with every inventory, dialog or Bedrock form loaded or removed, of zMenu or of another plugin
     */
    public long menusRevision() {
        long revision = this.otherMenusRevision.get();
        for (RegistryType<?> type : List.of(Registries.INVENTORY, Registries.DIALOG, Registries.BEDROCK_INVENTORY)) {
            if (this.registries.get(type.key()) instanceof ReloadableRegistry<?> registry) revision += registry.generation();
        }
        return revision;
    }

    /**
     * Logs the issues of a reload, and its rejection.
     *
     * @param report the report
     */
    public static void logReport(@NotNull ReloadReport report) {
        for (ReloadReport.Issue issue : report.issues()) {
            String line = (issue.subject() == null ? "" : issue.subject().asString() + ": ") + issue.message();
            Logger.info(line, issue.severity() == ReloadReport.Severity.ERROR ? Logger.LogType.ERROR : Logger.LogType.WARNING);
        }
        if (!report.applied()) {
            Logger.info("The reload of " + report.type() + " was rejected, the previous version stays loaded.", Logger.LogType.ERROR);
        }
    }

    public ZRegistryManager() {
        this.create(Registries.SLOT_ANIMATION);
        this.create(Registries.TEXT_TAG);
        this.create(Registries.PLACEHOLDER);
        this.create(Registries.ACTION_PATTERN);
        this.create(Registries.PATTERN);
        this.create(Registries.INVENTORY);
        this.create(Registries.DIALOG);
        this.create(Registries.BEDROCK_INVENTORY);
        this.create(Registries.MENU_TYPE);
        this.create(Registries.CLEAR_INVENTORY_MODE);
        this.create(Registries.SETTINGS);
        this.create(CoreRegistries.VIEW_FACTORY);
        this.create(CoreRegistries.DIALOG_TYPE);
        this.create(Registries.ANIMATION);
        this.create(Registries.PERMISSIBLE);
        this.create(Registries.ACTION);
        this.create(Registries.BUTTON);
        this.create(Registries.RULE);
        this.create(Registries.ITEM_VERIFICATION);
        this.create(Registries.MATERIAL_LOADER);
        this.create(Registries.ITEM_COMPONENT);
        this.create(Registries.COMMAND_ARGUMENT_TYPE);
        this.create(Registries.MECHANIC);
        this.create(Registries.BUTTON_OPTION);
        this.create(Registries.MENU_OPTION);
        this.create(Registries.GLYPH_PROVIDER);
        this.create(Registries.CANVAS_PACK_TARGET);
        this.create(Registries.CANVAS_ELEMENT);
        this.create(Registries.CANVAS_SOURCE);
        this.create(Registries.DIALOG_ACTION);
        this.create(Registries.STORAGE_PROVIDER);
        this.create(Registries.TITLE_ANIMATION);
        this.create(Registries.MATERIAL_TAG);
    }

    @Override
    public synchronized <T extends Keyed> void create(@NotNull RegistryType<T> type) {
        if (this.types.containsKey(type.key())) {
            throw new RegistrationException("Registry " + type + " already exists");
        }
        this.registries.put(type.key(), type.isReloadable() ? new SnapshotRegistry<>(type) : new SimpleRegistry<>(type));
        this.types.put(type.key(), type);
        this.creationOrder.add(type);
    }

    /**
     * Creates a registry a plugin owns: it is removed with everything in it when that plugin disables.
     */
    public synchronized <T extends Keyed> void create(@NotNull RegistryType<T> type, @NotNull String owner) {
        this.create(type);
        this.creators.put(type.key(), owner);
    }

    /**
     * Removes everything a disabling plugin left: what it registered (see {@link #unregisterOpen}), the registries it
     * created, and the registry listeners its classes define.
     *
     * @param owner  the name the plugin registered with
     * @param loader the class loader of the plugin
     */
    public synchronized void unregisterOwner(@NotNull String owner, @NotNull ClassLoader loader) {
        this.unregisterOpen(owner);
        for (RegistryType<?> type : List.copyOf(this.creationOrder)) {
            if (!owner.equals(this.creators.get(type.key()))) continue;
            this.creators.remove(type.key());
            this.registries.remove(type.key());
            this.types.remove(type.key());
            this.creationOrder.remove(type);
            this.providers.remove(type.key());
            this.validators.remove(type.key());
            this.reloadListeners.remove(type.key());
        }
        for (KeyedRegistry<?> registry : this.registries.values()) {
            if (registry instanceof SimpleRegistry<?> simple) simple.removeListeners(loader);
        }
        for (List<RegistryListener<?>> listeners : this.reloadListeners.values()) {
            listeners.removeIf(listener -> listener.getClass().getClassLoader() == loader);
        }
    }

    /**
     * Stops every static registry from accepting entries. Done once the server has loaded.
     * Reloadable registries are not affected, they change only through {@link #reload}, and open
     * registries keep accepting entries.
     */
    public synchronized void freezeStatic() {
        for (RegistryType<?> type : this.creationOrder) {
            if (type.kind() == RegistryType.Kind.STATIC && this.registries.get(type.key()) instanceof SimpleRegistry<?> simple) {
                simple.freeze();
            }
        }
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T extends Keyed> @NotNull Runnable listen(@NotNull RegistryType<T> type, @NotNull RegistryListener<T> listener) {
        this.checkExists(type);
        if (this.registries.get(type.key()) instanceof SimpleRegistry<?> simple) {
            return ((SimpleRegistry) simple).addListener(listener);
        }
        List<RegistryListener<?>> list = this.reloadListeners.computeIfAbsent(type.key(), key -> new CopyOnWriteArrayList<>());
        list.add(listener);
        return () -> list.remove(listener);
    }

    /**
     * Removes what an owner registered, when the plugin disables: its entries in every open registry, and its providers
     * and validators of reloadable registries, whose registries are then rebuilt without them.
     *
     * @param owner the name the entries were registered with
     * @return how many entries, aliases, providers and validators were removed
     */
    public synchronized int unregisterOpen(@NotNull String owner) {
        int removed = 0;
        for (RegistryType<?> type : this.creationOrder) {
            if (type.isOpen() && this.registries.get(type.key()) instanceof SimpleRegistry<?> simple) {
                removed += simple.unregisterAll(owner);
            }
        }
        for (RegistryType<?> type : this.creationOrder) {
            if (!type.isReloadable()) continue;
            List<Provider<?>> providers = this.providers.get(type.key());
            List<Validator<?>> validators = this.validators.get(type.key());
            int before = (providers == null ? 0 : providers.size()) + (validators == null ? 0 : validators.size());
            if (providers != null) providers.removeIf(provider -> provider.owner.equals(owner));
            if (validators != null) validators.removeIf(validator -> validator.owner.equals(owner));
            int after = (providers == null ? 0 : providers.size()) + (validators == null ? 0 : validators.size());
            if (after != before) {
                removed += before - after;
                logReport(this.reloadTyped(type));
            }
        }
        return removed;
    }

    private void checkExists(RegistryType<?> type) {
        RegistryType<?> known = this.types.get(type.key());
        if (known == null) throw new IllegalArgumentException("No registry " + type);
        if (!known.equals(type)) throw new IllegalArgumentException("Registry " + type + " exists with a different definition: " + known);
    }

    @SuppressWarnings("unchecked")
    private <T extends Keyed> SimpleRegistry<T> simple(RegistryType<T> type) {
        this.checkExists(type);
        if (this.registries.get(type.key()) instanceof SimpleRegistry<?> simple) return (SimpleRegistry<T>) simple;
        throw new IllegalArgumentException(type + " is reloadable, contribute to it with provider(...)");
    }

    @SuppressWarnings("unchecked")
    private <T extends Keyed> SnapshotRegistry<T> snapshot(RegistryType<T> type) {
        this.checkExists(type);
        if (this.registries.get(type.key()) instanceof SnapshotRegistry<?> snapshot) return (SnapshotRegistry<T>) snapshot;
        throw new IllegalArgumentException(type + " is not a reloadable registry");
    }

    @Override
    public synchronized <T extends Keyed> @NotNull WritableRegistry<T> writable(@NotNull RegistryType<T> type) {
        return this.simple(type);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Keyed> @NotNull KeyedRegistry<T> registry(@NotNull RegistryType<T> type) {
        this.checkExists(type);
        return (KeyedRegistry<T>) this.registries.get(type.key());
    }

    @Override
    public @NotNull Optional<KeyedRegistry<?>> find(@NotNull Key registryKey) {
        return Optional.ofNullable(this.registries.get(registryKey));
    }

    @Override
    public @NotNull Collection<RegistryType<?>> types() {
        return List.copyOf(this.creationOrder);
    }

    @Override
    public synchronized <T extends Keyed> void provider(@NotNull RegistryType<T> type, @NotNull String owner, @NotNull ReloadableProvider<T> provider) {
        this.snapshot(type);
        this.providers.computeIfAbsent(type.key(), key -> new ArrayList<>()).add(new Provider<>(owner, provider));
    }

    @Override
    public synchronized <T extends Keyed> void validator(@NotNull RegistryType<T> type, @NotNull String owner, @NotNull ReloadValidator<T> validator) {
        this.snapshot(type);
        this.validators.computeIfAbsent(type.key(), key -> new ArrayList<>()).add(new Validator<>(owner, validator));
    }

    @Override
    public synchronized @NotNull ReloadReport reload(@NotNull RegistryType<?> type) {
        return this.reloadTyped(type);
    }

    @Override
    public synchronized @NotNull List<ReloadReport> reloadAll() {
        List<ReloadReport> reports = new ArrayList<>();
        for (RegistryType<?> type : this.creationOrder) {
            if (type.isReloadable()) reports.add(this.reloadTyped(type));
        }
        return reports;
    }

    @SuppressWarnings("unchecked")
    private <T extends Keyed> ReloadReport reloadTyped(RegistryType<T> type) {
        SnapshotRegistry<T> live = this.snapshot(type);
        Build<T> build = new Build<>(live, new SimpleRegistry<>(type));

        for (Provider<?> raw : this.providers.getOrDefault(type.key(), List.of())) {
            Provider<T> provider = (Provider<T>) raw;
            try {
                provider.provider.provide(build.context(provider.owner));
            } catch (RuntimeException exception) {
                build.issue(ReloadReport.Severity.ERROR, provider.owner, null, "provider failed: " + exception);
            }
        }
        return this.publish(type, build);
    }

    /**
     * Changes the live snapshot of a reloadable registry without running its providers: the
     * entries stay unless {@code editor} removes them. Validators still run, and an error keeps
     * the live snapshot unchanged.
     *
     * @param type   the reloadable registry
     * @param owner  the name shown in the report and given to new entries
     * @param editor what to change
     * @return what was found
     * @throws IllegalArgumentException if no such reloadable registry exists
     */
    public synchronized <T extends Keyed> @NotNull ReloadReport update(@NotNull RegistryType<T> type, @NotNull String owner, @NotNull Consumer<SnapshotEditor<T>> editor) {
        SnapshotRegistry<T> live = this.snapshot(type);
        Build<T> build = new Build<>(live, live.snapshot().copy());
        try {
            editor.accept(build.context(owner));
        } catch (RuntimeException exception) {
            build.issue(ReloadReport.Severity.ERROR, owner, null, "update failed: " + exception);
        }
        return this.publish(type, build);
    }

    @SuppressWarnings("unchecked")
    private <T extends Keyed> ReloadReport publish(RegistryType<T> type, Build<T> build) {
        for (Validator<?> raw : this.validators.getOrDefault(type.key(), List.of())) {
            Validator<T> validator = (Validator<T>) raw;
            ReloadReporter reporter = (severity, subject, message) -> build.issue(severity, validator.owner, subject, message);
            try {
                validator.validator.validate(build.next, build.view, reporter);
            } catch (RuntimeException exception) {
                build.issue(ReloadReport.Severity.ERROR, validator.owner, null, "validator failed: " + exception);
            }
        }

        boolean rejected = build.issues.stream().anyMatch(issue -> issue.severity() == ReloadReport.Severity.ERROR);
        if (!rejected) {
            build.live.swap(build.next);
            for (PublishAction action : build.onPublish) {
                try {
                    action.action.run();
                } catch (RuntimeException exception) {
                    build.issue(ReloadReport.Severity.WARNING, action.owner, null, "action after publishing failed: " + exception);
                }
            }
        }
        ReloadReport report = new ReloadReport(type, List.copyOf(build.issues), !rejected, build.live.generation());
        for (RegistryListener<?> listener : this.reloadListeners.getOrDefault(type.key(), List.of())) {
            listener.onReload(report);
        }
        return report;
    }

    /**
     * @return these registries, where {@code type} reads from {@code snapshot} instead
     */
    private <T extends Keyed> RegistryAccess viewWith(RegistryType<T> type, SimpleRegistry<T> snapshot) {
        ZRegistryManager self = this;
        return new RegistryAccess() {
            @Override
            @SuppressWarnings("unchecked")
            public <U extends Keyed> @NotNull KeyedRegistry<U> registry(@NotNull RegistryType<U> requested) {
                return requested.equals(type) ? (KeyedRegistry<U>) snapshot : self.registry(requested);
            }

            @Override
            public @NotNull Optional<KeyedRegistry<?>> find(@NotNull Key registryKey) {
                return registryKey.equals(type.key()) ? Optional.of(snapshot) : self.find(registryKey);
            }

            @Override
            public @NotNull Collection<RegistryType<?>> types() {
                return self.types();
            }
        };
    }

    private record Provider<T extends Keyed>(String owner, ReloadableProvider<T> provider) {
    }

    private record Validator<T extends Keyed>(String owner, ReloadValidator<T> validator) {
    }

    private record PublishAction(String owner, Runnable action) {
    }

    /**
     * A snapshot being built, with what was reported and what to run once it is published.
     */
    private final class Build<T extends Keyed> {

        private final SnapshotRegistry<T> live;
        private final SimpleRegistry<T> next;
        private final RegistryAccess view;
        private final List<ReloadReport.Issue> issues = new ArrayList<>();
        private final List<PublishAction> onPublish = new ArrayList<>();

        private Build(SnapshotRegistry<T> live, SimpleRegistry<T> next) {
            this.live = live;
            this.next = next;
            this.view = ZRegistryManager.this.viewWith(live.type(), next);
        }

        private void issue(ReloadReport.Severity severity, String owner, @Nullable Key subject, String message) {
            this.issues.add(new ReloadReport.Issue(severity, owner, subject, message));
        }

        private SnapshotEditor<T> context(String owner) {
            Build<T> build = this;
            return new SnapshotEditor<>() {
                @Override
                public @NotNull String owner() {
                    return owner;
                }

                @Override
                public @NotNull RegistryAccess registries() {
                    return build.view;
                }

                @Override
                public <V extends T> @NotNull V register(@NotNull V value) {
                    try {
                        return build.next.register(owner, value);
                    } catch (RegistrationException exception) {
                        this.report(ReloadReport.Severity.ERROR, value.key(), exception.getMessage());
                        return value;
                    }
                }

                @Override
                public boolean remove(@NotNull Key key) {
                    return build.next.unregister(key);
                }

                @Override
                public @NotNull KeyedRegistry<T> previous() {
                    return build.live;
                }

                @Override
                public void onPublish(@NotNull Runnable action) {
                    build.onPublish.add(new PublishAction(owner, action));
                }

                @Override
                public void report(@NotNull ReloadReport.Severity severity, @Nullable Key subject, @NotNull String message) {
                    build.issue(severity, owner, subject, message);
                }
            };
        }
    }
}
