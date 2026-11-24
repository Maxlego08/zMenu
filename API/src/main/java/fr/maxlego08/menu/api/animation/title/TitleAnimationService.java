package fr.maxlego08.menu.api.animation.title;

import fr.maxlego08.menu.api.animation.title.TitleAnimationLoader;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public interface TitleAnimationService {

    boolean registerLoader(@NotNull String id, @NotNull TitleAnimationLoader loader);

    Optional<TitleAnimationLoader> getLoader(@NotNull String id);

    Optional<TitleAnimationLoader> getFirstLoader();
}
