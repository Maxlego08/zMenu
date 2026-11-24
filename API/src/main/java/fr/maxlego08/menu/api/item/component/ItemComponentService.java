package fr.maxlego08.menu.api.item.component;

import fr.maxlego08.menu.api.MenuPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Optional;

public interface ItemComponentService {

    void initializeDefaultComponents(MenuPlugin plugin);

    /**
     * Get an ItemComponentLoader by its name.
     * @param name The name of the loader
     * @return An Optional containing the loader if found, or empty if not found
     **/
    @NotNull
    Optional<ItemComponentLoader> getLoader(@NotNull String name);

    /**
     * @return Every registered loader, once each even when it has several names.
     */
    @NotNull
    Collection<ItemComponentLoader> getLoaders();
}
