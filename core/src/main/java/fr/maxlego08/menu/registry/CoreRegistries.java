package fr.maxlego08.menu.registry;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.dialog.DialogType;
import fr.maxlego08.menu.api.menu.type.MenuType;
import fr.maxlego08.menu.api.registry.KeyedRegistry;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.api.registry.RegistryType;
import fr.maxlego08.menu.dialog.loader.DialogInventoryTypeLoader;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.inventory.zinv.ZMenuType;
import fr.maxlego08.menu.view.ContainerMenuView;
import fr.maxlego08.menu.view.ViewFactory;
import net.kyori.adventure.key.Key;
import org.bukkit.event.inventory.InventoryType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Registries whose entries are core types, so they are not in the API's {@link fr.maxlego08.menu.api.registry.Registries}:
 * an addon depending on zMenu's core can still register, replace or wrap their entries.
 */
public final class CoreRegistries {

    /**
     * How a dialog of each {@code type} is built ({@code zmenu:notice}, {@code zmenu:multi_action}...).
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final RegistryType<TypeLoader<DialogInventoryTypeLoader<?>>> DIALOG_TYPE =
            (RegistryType) RegistryType.createOpen(ZMenuKeys.key("dialog_type"), TypeLoader.class);

    /**
     * How the view of each menu type is created ({@code zmenu:chest}; NMS registers {@code zmenu:anvil}).
     */
    public static final RegistryType<ViewFactory> VIEW_FACTORY = RegistryType.createOpen(ZMenuKeys.key("view_factory"), ViewFactory.class);

    private CoreRegistries() {
    }

    /**
     * @param plugin zMenu
     * @param menu   a chest-like menu
     * @return the factory of its menu type, else of its inventory type, else the chest one
     */
    @NotNull
    public static ViewFactory viewFactory(@NotNull MenuPlugin plugin, @NotNull ContainerMenu menu) {
        KeyedRegistry<ViewFactory> registry = plugin.getInventoryManager().getRegistries().registry(VIEW_FACTORY);
        return registry.get(menu.menuType().key())
                .or(() -> registry.get(ZMenuType.defaultKey(menu.getType())))
                .or(() -> registry.get(ZMenuType.defaultKey(InventoryType.CHEST)))
                .orElseGet(() -> new ViewFactory(ZMenuType.defaultKey(InventoryType.CHEST), ContainerMenuView::new));
    }

    /**
     * @param plugin  zMenu
     * @param type    the inventory type of the menu file
     * @param menuKey its {@code menu-type}, null when it has none
     * @return the registered type of this key, or the one of the inventory type, or a plain one for an inventory type
     * nothing is registered for
     */
    @NotNull
    public static MenuType menuType(@NotNull MenuPlugin plugin, @NotNull InventoryType type, @Nullable Key menuKey) {
        KeyedRegistry<MenuType> registry = plugin.getInventoryManager().getRegistries().registry(Registries.MENU_TYPE);
        Key key = menuKey == null ? ZMenuType.defaultKey(type) : menuKey;
        return registry.get(key).orElseGet(() -> ZMenuType.plain(type));
    }

    /**
     * @return the loader of a dialog type, if one is registered
     */
    @NotNull
    public static Optional<DialogInventoryTypeLoader<?>> dialogType(@NotNull MenuPlugin plugin, @NotNull DialogType type) {
        return plugin.getInventoryManager().getRegistries().registry(DIALOG_TYPE).get(TypeLoader.key(type)).map(TypeLoader::loader);
    }
}
