package fr.maxlego08.menu.api.text.placeholder;

import fr.maxlego08.menu.api.ZMenuKeys;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

import java.util.function.BiFunction;

public record AutoPlaceholder(String startWith, BiFunction<OfflinePlayer, String, String> biConsumer) implements Keyed {

    /**
     * The key in {@link fr.maxlego08.menu.api.registry.Registries#PLACEHOLDER}, read from {@link #startWith()}.
     *
     * @return the key
     */
    @Override
    public @NotNull Key key() {
        return ZMenuKeys.parse(this.startWith);
    }


    /**
     * @param startWith
     * @param biConsumer
     */
    public AutoPlaceholder {
    }

    /**
     * @return the startWith
     */
    @Override
    public String startWith() {
        return this.startWith;
    }

    /**
     * @return the biConsumer
     */
    @Override
    public BiFunction<OfflinePlayer, String, String> biConsumer() {
        return this.biConsumer;
    }

    public String accept(OfflinePlayer offlinePlayer, String value) {
        return this.biConsumer.apply(offlinePlayer, value);
    }

}
