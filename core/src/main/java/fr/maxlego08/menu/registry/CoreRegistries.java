package fr.maxlego08.menu.registry;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.dialog.DialogType;
import fr.maxlego08.menu.api.registry.RegistryType;
import fr.maxlego08.menu.dialog.loader.DialogInventoryTypeLoader;
import fr.maxlego08.menu.inventory.setter.ContainerInventorySetter;
import fr.maxlego08.menu.loader.container.ContainerInventoryTypeLoader;
import org.bukkit.event.inventory.InventoryType;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * Registries whose entries are core types, so they are not in the API's {@link fr.maxlego08.menu.api.registry.Registries}:
 * an addon depending on zMenu's core can still register, replace or wrap their entries.
 */
public final class CoreRegistries {

    /**
     * How an inventory of each Bukkit {@code type} is built ({@code zmenu:chest}, {@code zmenu:anvil}); a type without an
     * entry gets an empty container.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final RegistryType<TypeLoader<ContainerInventoryTypeLoader<? extends ContainerInventorySetter>>> CONTAINER_TYPE =
            (RegistryType) RegistryType.createOpen(ZMenuKeys.key("container_type"), TypeLoader.class);

    /**
     * How a dialog of each {@code type} is built ({@code zmenu:notice}, {@code zmenu:multi_action}...).
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final RegistryType<TypeLoader<DialogInventoryTypeLoader<?>>> DIALOG_TYPE =
            (RegistryType) RegistryType.createOpen(ZMenuKeys.key("dialog_type"), TypeLoader.class);

    private CoreRegistries() {
    }

    /**
     * @return the loader of a container type, if one is registered
     */
    @NotNull
    public static Optional<ContainerInventoryTypeLoader<? extends ContainerInventorySetter>> containerType(@NotNull MenuPlugin plugin, @NotNull InventoryType type) {
        return plugin.getInventoryManager().getRegistries().registry(CONTAINER_TYPE).get(TypeLoader.key(type)).map(TypeLoader::loader);
    }

    /**
     * @return the loader of a dialog type, if one is registered
     */
    @NotNull
    public static Optional<DialogInventoryTypeLoader<?>> dialogType(@NotNull MenuPlugin plugin, @NotNull DialogType type) {
        return plugin.getInventoryManager().getRegistries().registry(DIALOG_TYPE).get(TypeLoader.key(type)).map(TypeLoader::loader);
    }
}
