package fr.maxlego08.menu;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.item.component.ItemComponentLoader;
import fr.maxlego08.menu.api.item.component.ItemComponentService;
import fr.maxlego08.menu.api.registry.KeyedRegistry;
import fr.maxlego08.menu.api.registry.Registries;
import fr.maxlego08.menu.registry.AutoRegistrar;
import fr.maxlego08.menu.registry.ZRegistryManager;
import fr.maxlego08.menu.zcore.logger.Logger;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class ZComponentsManager implements ItemComponentService {

    private final ZRegistryManager registries;

    public ZComponentsManager(@NotNull ZRegistryManager registries) {
        this.registries = registries;
    }

    @Override
    public void initializeDefaultComponents(MenuPlugin plugin) {
        int count = new AutoRegistrar(plugin, this.registries).registerZMenu(AutoRegistrar.COMPONENT);

        if (Configuration.enableInformationMessage) {
            Logger.info("Registered " + count + " auto component loader(s).");
        }
    }

    /**
     * @return every name a component can be written with, as each component declares them
     */
    public @NotNull Set<String> getRegisteredComponentNames() {
        Set<String> names = new HashSet<>();
        for (ItemComponentLoader loader : this.components()) {
            names.addAll(loader.getComponentNames());
        }
        return Collections.unmodifiableSet(names);
    }

    @Override
    public @NotNull Collection<ItemComponentLoader> getLoaders() {
        return this.components().values();
    }

    @Override
    public @NotNull Optional<ItemComponentLoader> getLoader(@NotNull String name) {
        Key key = ZMenuKeys.tryParse(name);
        return key == null ? Optional.empty() : this.components().get(key);
    }

    private KeyedRegistry<ItemComponentLoader> components() {
        return this.registries.registry(Registries.ITEM_COMPONENT);
    }
}
