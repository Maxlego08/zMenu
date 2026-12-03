package fr.maxlego08.menu.api.text;

import fr.maxlego08.menu.api.text.placeholder.LocalPlaceholder;
import fr.maxlego08.menu.api.text.placeholder.PlaceholderService;
import fr.maxlego08.menu.api.text.placeholder.PlaceholderValue;
import fr.robie.minimessageflow.Resolver;
import net.kyori.adventure.pointer.Pointered;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * zMenu's own placeholders ({@code %zmenu_...%}) in the text engine, asked through {@link PlaceholderService}, with
 * or without PlaceholderAPI, and also without a viewer (a placeholder that needs a player then gives its value without
 * one).
 *
 * <p>The engine asks {@link #resolveComponent} first: a {@link PlaceholderValue.Plain plain} value (what a player
 * typed) is inserted as a text component and a {@link PlaceholderValue.ComponentValue component} as it is, both never
 * parsed. A {@link PlaceholderValue.Text text} value is kept for the {@link #resolve} call the engine makes right
 * after on the same thread, so the placeholder runs once.</p>
 */
final class ZMenuPlaceholderResolver implements Resolver {

    static final ZMenuPlaceholderResolver INSTANCE = new ZMenuPlaceholderResolver();

    private static final ThreadLocal<Pending> PENDING = new ThreadLocal<>();

    private ZMenuPlaceholderResolver() {
    }

    @Override
    public @Nullable Component resolveComponent(@NotNull String key, @Nullable Pointered viewer) {
        if (!key.startsWith(TextService.ZMENU_PREFIX)) return null;
        PlaceholderValue value = value(key, viewer);
        if (value instanceof PlaceholderValue.ComponentValue component) return component.component();
        if (value instanceof PlaceholderValue.Plain plain) return Component.text(restorePercent(plain.value()));
        PENDING.set(new Pending(key, viewer, value));
        return null;
    }

    @Override
    public @Nullable String resolve(@NotNull String key, @Nullable Pointered viewer) {
        if (!key.startsWith(TextService.ZMENU_PREFIX)) return null;
        Pending pending = PENDING.get();
        PENDING.remove();
        PlaceholderValue value = pending != null && pending.matches(key, viewer) ? pending.value() : value(key, viewer);
        return switch (value) {
            case PlaceholderValue.Text text -> restorePercent(text.value());
            case PlaceholderValue.Plain plain -> MiniMessage.miniMessage().serialize(Component.text(restorePercent(plain.value())));
            case PlaceholderValue.ComponentValue component -> MiniMessage.miniMessage().serialize(component.component());
            case PlaceholderValue.None none -> null;
        };
    }

    private static @NotNull PlaceholderValue value(@NotNull String key, @Nullable Pointered viewer) {
        OfflinePlayer player = viewer instanceof OfflinePlayer offlinePlayer ? offlinePlayer : null;
        String name = key.substring(TextService.ZMENU_PREFIX.length());
        PlaceholderService service = PlaceholderService.installed();
        if (service != null) return service.resolve(name, player);
        return PlaceholderValue.text(LocalPlaceholder.getInstance().onRequest(player, name));
    }

    private static String restorePercent(String value) {
        return value.replace('', '%');
    }

    /**
     * A text value found by {@link #resolveComponent}, for the {@link #resolve} call that follows.
     */
    private record Pending(String key, @Nullable Pointered viewer, PlaceholderValue value) {

        private boolean matches(String key, @Nullable Pointered viewer) {
            return this.key.equals(key) && this.viewer == viewer;
        }
    }
}
