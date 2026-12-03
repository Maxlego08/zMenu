package fr.maxlego08.menu.registry;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.registry.AutoRegistration;
import fr.maxlego08.menu.api.registry.OwnedRegistry;
import fr.maxlego08.menu.api.registry.RegistrationContext;
import fr.maxlego08.menu.api.registry.RegistryAccess;
import fr.maxlego08.menu.api.registry.RegistryType;
import fr.maxlego08.menu.api.registry.reload.ReloadValidator;
import fr.maxlego08.menu.api.registry.reload.ReloadableProvider;
import fr.maxlego08.menu.zcore.logger.Logger;
import net.kyori.adventure.key.Keyed;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Runs the callbacks of {@link MenuPlugin#registerAddon(Plugin, Consumer)}: the ones given before zMenu's registration
 * step wait for it, the later ones run at once.
 */
public final class AddonRegistrations {

    private record Pending(Plugin addon, Consumer<RegistrationContext> callback) {
    }

    private final MenuPlugin plugin;
    private final ZRegistryManager registries;
    private final List<Pending> pending = new ArrayList<>();
    private boolean ready;

    public AddonRegistrations(@NotNull MenuPlugin plugin, @NotNull ZRegistryManager registries) {
        this.plugin = plugin;
        this.registries = registries;
    }

    /**
     * Runs the callback now if zMenu's registration step is over, or keeps it for that step.
     */
    public synchronized void register(@NotNull Plugin addon, @NotNull Consumer<RegistrationContext> callback) {
        if (addon.getName().equals(this.plugin.getName())) {
            throw new IllegalArgumentException("zMenu registers its own types itself");
        }
        if (this.ready) {
            this.run(addon, callback, true);
        } else {
            this.pending.add(new Pending(addon, callback));
        }
    }

    /**
     * zMenu's registration step: its own types are registered, its files are not read yet.
     */
    public synchronized void runPending() {
        this.ready = true;
        for (Pending entry : this.pending) {
            this.run(entry.addon(), entry.callback(), false);
        }
        this.pending.clear();
    }

    private void run(Plugin addon, Consumer<RegistrationContext> callback, boolean late) {
        Context context = new Context(addon);
        try {
            callback.accept(context);
        } catch (RuntimeException exception) {
            Logger.info("The registration of " + addon.getName() + " failed: " + exception, Logger.LogType.ERROR);
            Logger.error(exception);
        }
        if (late) {
            for (RegistryType<?> type : context.reloaded) {
                ZRegistryManager.logReport(this.registries.reload(type));
            }
        }
    }

    private final class Context implements RegistrationContext {

        private final Plugin addon;
        private final Set<RegistryType<?>> reloaded = new LinkedHashSet<>();

        private Context(Plugin addon) {
            this.addon = addon;
        }

        @Override
        public @NotNull Plugin plugin() {
            return this.addon;
        }

        @Override
        public @NotNull RegistryAccess registries() {
            return AddonRegistrations.this.registries;
        }

        @Override
        public <T extends Keyed> @NotNull OwnedRegistry<T> registry(@NotNull RegistryType<T> type) {
            if (!type.isOpen()) throw new IllegalArgumentException(type + " is not an open registry");
            ZRegistryManager registries = AddonRegistrations.this.registries;
            return new ZOwnedRegistry<>(registries.registry(type), registries.writable(type), this.addon.getName());
        }

        @Override
        public <T extends Keyed> void createRegistry(@NotNull RegistryType<T> type) {
            AddonRegistrations.this.registries.create(type, this.addon.getName());
        }

        @Override
        public <T extends Keyed> void reloadable(@NotNull RegistryType<T> type, @NotNull ReloadableProvider<T> provider) {
            AddonRegistrations.this.registries.provider(type, this.addon.getName(), provider);
            this.reloaded.add(type);
        }

        @Override
        public <T extends Keyed> void validator(@NotNull RegistryType<T> type, @NotNull ReloadValidator<T> validator) {
            AddonRegistrations.this.registries.validator(type, this.addon.getName(), validator);
            this.reloaded.add(type);
        }

        @Override
        public @NotNull AutoRegistration registerAutoClasses() {
            return AddonRegistrations.this.plugin.registerAutoClasses(this.addon);
        }
    }
}
