package fr.maxlego08.menu.api.text.placeholder;

import org.bukkit.OfflinePlayer;

import java.util.function.BiFunction;

public record AutoPlaceholder(String startWith, BiFunction<OfflinePlayer, String, String> biConsumer) {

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
