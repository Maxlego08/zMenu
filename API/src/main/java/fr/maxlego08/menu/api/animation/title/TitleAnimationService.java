package fr.maxlego08.menu.api.animation.title;

import java.util.Optional;

/**
 * The title animation providers are in {@link fr.maxlego08.menu.api.registry.Registries#TITLE_ANIMATION}.
 */
public interface TitleAnimationService {

    /**
     * Gets the provider a menu uses when its {@code title-animation} names none.
     *
     * @return the first provider registered in {@link fr.maxlego08.menu.api.registry.Registries#TITLE_ANIMATION}, if any
     */
    Optional<TitleAnimationLoader> getFirstLoader();
}
