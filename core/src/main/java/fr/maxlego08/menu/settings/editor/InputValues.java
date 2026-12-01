package fr.maxlego08.menu.settings.editor;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The values a player sent with a click on a settings page, by input key. Null when the page has no such input.
 */
public interface InputValues {

    InputValues NONE = new InputValues() {
        @Override
        public @Nullable String text(@NotNull String key) {
            return null;
        }

        @Override
        public @Nullable Boolean bool(@NotNull String key) {
            return null;
        }

        @Override
        public @Nullable Float number(@NotNull String key) {
            return null;
        }
    };

    @Nullable
    String text(@NotNull String key);

    @Nullable
    Boolean bool(@NotNull String key);

    @Nullable
    Float number(@NotNull String key);
}
