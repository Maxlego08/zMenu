package fr.maxlego08.menu.registry;

import fr.maxlego08.menu.api.ZMenuKeys;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Objects;

/**
 * The loader of one type written in a file ({@code type: anvil}, {@code type: notice}...), as a registry entry.
 *
 * @param key    the type, {@code zmenu:anvil}
 * @param loader the loader
 * @param <L>    the loader type
 */
public record TypeLoader<L>(@NotNull Key key, @NotNull L loader) implements Keyed {

    public TypeLoader {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(loader, "loader");
    }

    /**
     * @param type an enum constant naming a type
     * @return its key: {@code zmenu:} and the constant in lower case
     */
    @NotNull
    public static Key key(@NotNull Enum<?> type) {
        return ZMenuKeys.key(type.name().toLowerCase(Locale.ROOT));
    }
}
