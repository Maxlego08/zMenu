package fr.maxlego08.menu.api.resolvable.bukkit;

import fr.maxlego08.menu.api.resolvable.ParsableResolvable;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A sound, given by its registry key or a placeholder expression; an unknown key resolves to null.
 */
public final class ResolvableSound extends ParsableResolvable<Sound> {

    private ResolvableSound(@Nullable Sound resolvedValue, @Nullable String expression) {
        super(resolvedValue, expression);
    }

    /**
     * Creates a resolvable holding a fixed sound.
     *
     * @param value the sound
     * @return the resolvable
     */
    public static @NotNull ResolvableSound of(@NotNull Sound value) {
        return new ResolvableSound(value, null);
    }

    /**
     * Creates a resolvable holding a placeholder expression, looked up in the registry at each build.
     *
     * @param expression the expression
     * @return the resolvable
     */
    public static @NotNull ResolvableSound of(@NotNull String expression) {
        return new ResolvableSound(null, expression);
    }

    /**
     * Reads a configured string: an expression when it contains {@code %} or is not a known key, a fixed sound otherwise.
     *
     * @param value the configured string
     * @return the resolvable
     */
    public static @NotNull ResolvableSound auto(@NotNull String value) {
        if (value.contains("%")) {
            return new ResolvableSound(null, value);
        }
        return auto(value, s -> {
            NamespacedKey k = NamespacedKey.fromString(s);
            return k != null ? Registry.SOUNDS.getOrThrow(k) : null;
        }, ResolvableSound::new);
    }

    /**
     * Like {@link #auto(String)}, but returns null for a null string.
     *
     * @param value the configured string, may be null
     * @return the resolvable, or null
     */
    @Nullable
    @Contract("null -> null; !null -> !null")
    public static ResolvableSound autoOrNull(@Nullable String value) {
        return autoOrNull(value, s -> {
            NamespacedKey k = NamespacedKey.fromString(s);
            return k != null ? Registry.SOUNDS.getOrThrow(k) : null;
        }, ResolvableSound::new);
    }

    @Override
    protected @Nullable Sound parse(@NotNull String value) {
        try {
            NamespacedKey key = NamespacedKey.fromString(value);
            return key != null ? Registry.SOUNDS.getOrThrow(key) : null;
        } catch (Exception e) {
            return null;
        }
    }
}
