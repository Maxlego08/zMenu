package fr.maxlego08.menu.api.registry;

import fr.maxlego08.menu.api.registry.reload.ReloadValidator;
import fr.maxlego08.menu.api.registry.reload.ReloadableProvider;
import net.kyori.adventure.key.Keyed;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * What an addon registers with zMenu, given to the callback of
 * {@link fr.maxlego08.menu.api.MenuPlugin#registerAddon(Plugin, java.util.function.Consumer)}. Everything done through it
 * is owned by the addon: entries, aliases, replacements, wrappers, reload providers and validators are removed or undone
 * when the addon disables.
 * <p>
 * Registered from the addon's {@code onLoad}, the callback runs once zMenu has registered its own types and before it
 * reads its patterns, inventories, dialogs, Bedrock forms and commands, so they can use what the addon adds. Registered
 * later, it runs at once, and the registries the addon gave a provider to are reloaded.
 */
@ApiStatus.NonExtendable
public interface RegistrationContext {

    /**
     * Returns the addon this context registers for.
     *
     * @return the addon
     */
    @NotNull Plugin plugin();

    /**
     * Returns read access to the registries.
     *
     * @return every registry, to read
     */
    @NotNull RegistryAccess registries();

    /**
     * Returns an open registry to write in as the addon.
     *
     * @param type an open registry
     * @param <T>  the type of its entries
     * @return the registry, writing as the addon
     * @throws IllegalArgumentException if it does not exist or is not open
     */
    <T extends Keyed> @NotNull OwnedRegistry<T> registry(@NotNull RegistryType<T> type);

    /**
     * Creates a registry of the addon's own, with owners, reload and cleanup like zMenu's.
     *
     * @param type the registry; use a key in the addon's namespace
     * @param <T>  the type of its entries
     */
    <T extends Keyed> void createRegistry(@NotNull RegistryType<T> type);

    /**
     * Adds a provider to a reloadable registry: it runs at each reload of the registry, with zMenu's.
     *
     * @param type     the reloadable registry
     * @param provider fills the snapshot under construction
     * @param <T>      the type of its entries
     */
    <T extends Keyed> void reloadable(@NotNull RegistryType<T> type, @NotNull ReloadableProvider<T> provider);

    /**
     * Adds a validator to a reloadable registry: it checks each new snapshot before it goes live.
     *
     * @param type      the reloadable registry
     * @param validator the check
     * @param <T>       the type of its entries
     */
    <T extends Keyed> void validator(@NotNull RegistryType<T> type, @NotNull ReloadValidator<T> validator);

    /**
     * Registers the addon's {@code @Auto*} classes, as {@link fr.maxlego08.menu.api.MenuPlugin#registerAutoClasses(Plugin)}.
     *
     * @return what was registered and what failed
     */
    @NotNull AutoRegistration registerAutoClasses();
}
