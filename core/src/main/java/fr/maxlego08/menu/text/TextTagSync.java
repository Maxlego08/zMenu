package fr.maxlego08.menu.text;

import fr.maxlego08.menu.api.registry.RegistryListener;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.api.text.TextTag;
import net.kyori.adventure.key.Key;
import org.jetbrains.annotations.NotNull;

/**
 * Keeps the text engine's tags in step with {@link fr.maxlego08.menu.api.registry.Registries#TEXT_TAG}: an entry
 * registered adds its tags, replaced swaps them, removed takes them out. The engine compiles its texts again after each
 * change.
 */
public final class TextTagSync implements RegistryListener<TextTag> {

    @Override
    public void onRegister(@NotNull Key key, @NotNull TextTag value, @NotNull String owner) {
        TextService.get().flow().tags(value.resolver());
    }

    @Override
    public void onReplace(@NotNull Key key, @NotNull TextTag previous, @NotNull TextTag value, @NotNull String owner) {
        TextService.get().flow().removeTags(previous.resolver());
        TextService.get().flow().tags(value.resolver());
    }

    @Override
    public void onUnregister(@NotNull Key key, @NotNull TextTag value) {
        TextService.get().flow().removeTags(value.resolver());
    }
}
