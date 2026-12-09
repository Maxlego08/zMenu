package fr.maxlego08.menu.players;

import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class ZData implements Data {

    private final String key;
    private final long expiredAt;
    private final Object value;

    public ZData(@NotNull String key, Object value, long expiredAt) {
        super();
        this.key = key;
        this.value = value;
        this.expiredAt = expiredAt;
    }

    @Override
    public @NonNull String getKey() {
        return this.key;
    }

    @Override
    public Object getValue() {
        return this.value;
    }

    @Override
    public long getExpiredAt() {
        return this.expiredAt;
    }

    @Override
    public boolean isExpired() {
        return this.expiredAt != 0 && System.currentTimeMillis() > this.expiredAt;
    }

}
