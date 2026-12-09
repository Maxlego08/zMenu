package fr.maxlego08.menu.settings;

import fr.maxlego08.menu.api.event.SettingsChangeEvent;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.Settings;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

public final class SettingsTestSupport {

    private SettingsTestSupport() {
    }

    @SuppressWarnings("unchecked")
    public static <T> T proxy(Class<T> type, String name, Set<String> permissions) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (instance, method, arguments) -> switch (method.getName()) {
            case "getName" -> name;
            case "getUniqueId" -> UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8));
            case "hasPermission" -> arguments[0] instanceof String permission && permissions.contains(permission);
            case "toString" -> name;
            case "hashCode" -> System.identityHashCode(instance);
            case "equals" -> instance == arguments[0];
            default -> throw new UnsupportedOperationException(method.getName());
        });
    }

    public static Plugin plugin(String name) {
        return proxy(Plugin.class, name, Set.of());
    }

    public static Player player(String name, String... permissions) {
        return proxy(Player.class, name, Set.of(permissions));
    }

    public static ConsoleCommandSender console() {
        return proxy(ConsoleCommandSender.class, "CONSOLE", Set.of());
    }

    /**
     * Runs everything at once on the calling thread and records the log.
     */
    public static final class DirectRuntime implements SettingsRuntime {

        public final List<String> log = new ArrayList<>();
        public final List<SettingsChangeEvent> events = new ArrayList<>();
        Predicate<SettingsChangeEvent> eventHandler = event -> true;
        Predicate<CommandSender> permission = actor -> true;
        private final Logger logger = Logger.getAnonymousLogger();

        public DirectRuntime() {
            this.logger.setUseParentHandlers(false);
            this.logger.addHandler(new Handler() {
                @Override
                public void publish(LogRecord record) {
                    DirectRuntime.this.log.add(record.getLevel() + " " + record.getMessage());
                }

                @Override
                public void flush() {
                }

                @Override
                public void close() {
                }
            });
        }

        @Override
        public void sync(@NotNull Runnable task) {
            task.run();
        }

        @Override
        public void async(@NotNull Runnable task) {
            task.run();
        }

        @Override
        public boolean fire(@NotNull SettingsChangeEvent event) {
            this.events.add(event);
            return this.eventHandler.test(event) && !event.isCancelled();
        }

        @Override
        public boolean canEdit(@Nullable CommandSender actor, @NotNull Settings settings, @NotNull Setting<?> setting) {
            return actor == null || this.permission.test(actor);
        }

        @Override
        public @NotNull Logger logger() {
            return this.logger;
        }
    }
}
