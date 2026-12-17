package fr.maxlego08.menu.storage;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.storage.spi.MessageBroker;
import fr.maxlego08.menu.api.storage.spi.StorageEvent;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StorageConfigurationTest {

    @Test
    void missingValuesUseTheDefaults() {
        StorageConfiguration configuration = StorageConfiguration.read(new YamlConfiguration(), null);

        assertEquals("SQLITE", configuration.storageType());
        assertEquals("zmenu_", configuration.tablePrefix());
        assertEquals(3306, configuration.port());
        assertEquals("zmenu", configuration.database());
        assertNull(configuration.maxLifetimeMillis());
        assertEquals(10, configuration.batchSeconds());
    }

    @Test
    void theSharedFileWinsOverConfigYml() {
        YamlConfiguration plugin = new YamlConfiguration();
        plugin.set("storage-type", "MYSQL");
        plugin.set("database-configuration.host", "plugin-host");
        plugin.set("database-configuration.user", "plugin-user");
        plugin.set("database-configuration.max-lifetime", 600);

        YamlConfiguration shared = new YamlConfiguration();
        shared.set("database-configuration.host", "shared-host");

        StorageConfiguration configuration = StorageConfiguration.read(plugin, shared);

        assertEquals("MYSQL", configuration.storageType());
        assertEquals("shared-host", configuration.host());
        assertEquals("plugin-user", configuration.user());
        assertEquals(600_000L, configuration.maxLifetimeMillis());
    }

    @Test
    void theServerIdIsGeneratedOnceWhenNotSet(@TempDir File folder) {
        StorageConfiguration empty = StorageConfiguration.read(new YamlConfiguration(), null);
        String generated = empty.resolveServerId(folder);

        assertTrue(generated.startsWith("server-"));
        assertEquals(generated, empty.resolveServerId(folder));

        YamlConfiguration configuration = new YamlConfiguration();
        configuration.set("server-id", " lobby-1 ");
        assertEquals("lobby-1", StorageConfiguration.read(configuration, null).resolveServerId(folder));
    }

    @Test
    void storageTypesSelectTheirProvider() {
        assertEquals(ZMenuKeys.key("sql"), ZStorageManager.providerKey("SQLITE"));
        assertEquals(ZMenuKeys.key("sql"), ZStorageManager.providerKey("mariadb"));
        assertEquals(ZMenuKeys.key("memory"), ZStorageManager.providerKey("NONE"));
        assertEquals(ZMenuKeys.parse("myaddon:redis"), ZStorageManager.providerKey("MyAddon:Redis"));
    }

    @Test
    void aPolledBrokerGetsTheTimeOfOneReadOnEachServer() {
        MessageBroker polled = new MessageBroker() {
            @Override
            public @NotNull CompletableFuture<Void> publish(@NotNull List<StorageEvent> events) {
                return CompletableFuture.completedFuture(null);
            }

            @Override
            public void subscribe(@NotNull Consumer<StorageEvent> listener) {
            }
        };
        YamlConfiguration plugin = new YamlConfiguration();
        plugin.set("messaging-poll-interval", 5);

        assertEquals(6500, ZStorageManager.handoffTimeout(StorageConfiguration.read(plugin, null), polled));
        assertEquals(3000, ZStorageManager.handoffTimeout(StorageConfiguration.read(plugin, null), null));
        assertEquals(3500, ZStorageManager.handoffTimeout(StorageConfiguration.read(new YamlConfiguration(), null), polled));
        plugin.set("session-handoff-timeout", 8000);
        assertEquals(8000, ZStorageManager.handoffTimeout(StorageConfiguration.read(plugin, null), polled));

        plugin.set("session-handoff-timeout", 0);
        assertEquals(0, ZStorageManager.handoffTimeout(StorageConfiguration.read(plugin, null), polled));
    }
}
