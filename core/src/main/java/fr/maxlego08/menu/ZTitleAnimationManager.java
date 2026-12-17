package fr.maxlego08.menu;

import fr.maxlego08.menu.api.animation.title.TitleAnimationLoader;
import fr.maxlego08.menu.api.animation.title.TitleAnimationService;
import fr.maxlego08.menu.api.registry.RegistryAccess;
import fr.maxlego08.menu.api.registry.Registries;

import java.util.Optional;

public class ZTitleAnimationManager implements TitleAnimationService {
    private final RegistryAccess registries;

    public ZTitleAnimationManager(RegistryAccess registries) {
        this.registries = registries;
    }

    @Override
    public Optional<TitleAnimationLoader> getFirstLoader() {
        return this.registries.registry(Registries.TITLE_ANIMATION).stream().findFirst();
    }
}
