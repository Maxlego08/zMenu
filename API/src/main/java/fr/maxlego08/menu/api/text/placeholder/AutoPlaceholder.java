package fr.maxlego08.menu.api.text.placeholder;

import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

import java.util.function.BiFunction;

/**
 * A placeholder of the first shape: a prefix, resolved with the player (possibly null) and the rest of the key, giving
 * formatted text or null. What {@link fr.maxlego08.menu.api.MenuPlugin#registerPlaceholder} registers.
 *
 * @param startWith  the name, a {@link Match#PREFIX prefix}
 * @param biConsumer gives the value from the player and the argument, or null for no value
 */
public record AutoPlaceholder(String startWith, BiFunction<OfflinePlayer, String, String> biConsumer) implements ZMenuPlaceholder {

    @Override
    public @NotNull String name() {
        return this.startWith;
    }

    @Override
    public @NotNull Match match() {
        return Match.PREFIX;
    }

    @Override
    public boolean needsPlayer() {
        return false;
    }

    @Override
    public @NotNull String withoutPlayer() {
        return "";
    }

    @Override
    public @NotNull PlaceholderValue resolve(@NotNull PlaceholderContext context) {
        return PlaceholderValue.text(this.biConsumer.apply(context.player(), context.argument()));
    }

    public String accept(OfflinePlayer offlinePlayer, String value) {
        return this.biConsumer.apply(offlinePlayer, value);
    }

}
