package fr.maxlego08.menu.api.registry;

import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

/**
 * What {@link fr.maxlego08.menu.api.MenuPlugin#registerAutoClasses(org.bukkit.plugin.Plugin)} registered for an addon.
 *
 * @param registered the number of classes registered, by the simple name of their {@code @Auto*} annotation
 *                   (for example {@code AutoActionLoader}); an annotation with nothing registered is absent
 * @param failures   one message per class that was not registered although it is in the addon's index: it could not
 *                   be loaded or built, its name is already taken in its registry, or its annotation is not supported
 *                   for addons ({@code @AutoHook}, {@code @AutoFontImage}). The classes skipped by
 *                   {@code @RequiresPlugin}, {@code @SinceVersion}, {@code @UntilVersion} or {@code @RequireSupport}
 *                   are not failures
 */
public record AutoRegistration(@NotNull Map<String, Integer> registered, @NotNull List<String> failures) {

    public AutoRegistration {
        registered = Map.copyOf(registered);
        failures = List.copyOf(failures);
    }

    /**
     * @return the number of classes registered, all annotations together
     */
    public int total() {
        int total = 0;
        for (int count : this.registered.values()) total += count;
        return total;
    }

    /**
     * @return true when every class of the index that passed its filters was registered
     */
    public boolean isSuccessful() {
        return this.failures.isEmpty();
    }
}
