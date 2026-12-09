package fr.maxlego08.menu.api.text.placeholder;

import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Resolves the {@code %zmenu_…%} placeholders of {@link fr.maxlego08.menu.api.registry.Registries#PLACEHOLDER}.
 * Kept in step with the registry: a placeholder registered, replaced or removed is seen at once.
 */
public interface PlaceholderService {

    /**
     * Returns the installed service.
     *
     * @return zMenu's service, or null before zMenu is enabled
     */
    static @Nullable PlaceholderService installed() {
        return PlaceholderServices.service;
    }

    /**
     * Sets the service {@link #installed()} gives. Called by zMenu when it creates its managers.
     *
     * @param service the service, or null to remove it
     */
    static void install(@Nullable PlaceholderService service) {
        PlaceholderServices.service = service;
    }

    /**
     * Finds the placeholder answering a key.
     *
     * @param key the key, without {@code %} and without {@code zmenu_} ({@code pagination_page_shop})
     * @return the placeholder answering it: the exact one of that name, else the longest prefix it starts with; null
     * when none does
     */
    @Contract(pure = true)
    @Nullable ZMenuPlaceholder find(@NotNull String key);

    /**
     * Resolves a key. A placeholder that needs a player gives its {@link ZMenuPlaceholder#withoutPlayer()} value
     * without one. A placeholder that throws gives {@link PlaceholderValue#none()}; the error is logged once per
     * placeholder.
     *
     * @param key    the key, without {@code %} and without {@code zmenu_}
     * @param player the player, or null
     * @return the value; {@link PlaceholderValue#none()} when no placeholder answers
     */
    @NotNull PlaceholderValue resolve(@NotNull String key, @Nullable OfflinePlayer player);

    /**
     * Replaces the {@code %zmenu_<key>%} placeholders of a text by their {@link PlaceholderValue#asText() text}; the
     * ones without a value are left as written.
     *
     * @param text   the text, or null
     * @param player the player, or null
     * @return the text with the values, or null for null text
     */
    @Contract("null, _ -> null; !null, _ -> !null")
    @Nullable String parse(@Nullable String text, @Nullable OfflinePlayer player);
}
