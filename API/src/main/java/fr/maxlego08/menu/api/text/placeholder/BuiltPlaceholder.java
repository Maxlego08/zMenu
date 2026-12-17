package fr.maxlego08.menu.api.text.placeholder;

import org.jetbrains.annotations.NotNull;

import java.util.function.Function;

/**
 * A placeholder made by {@link ZMenuPlaceholder.Builder}.
 */
record BuiltPlaceholder(@NotNull String name, @NotNull ZMenuPlaceholder.Match match, boolean needsPlayer, @NotNull String withoutPlayer,
                        @NotNull Function<PlaceholderContext, PlaceholderValue> resolver) implements ZMenuPlaceholder {

    @Override
    public @NotNull PlaceholderValue resolve(@NotNull PlaceholderContext context) {
        return this.resolver.apply(context);
    }
}
