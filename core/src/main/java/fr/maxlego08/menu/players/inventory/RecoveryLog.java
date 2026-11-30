package fr.maxlego08.menu.players.inventory;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Writes what zMenu kept for a player to {@code plugins/zMenu/recovery/} whenever something goes out of the ordinary:
 * an inventory given back after a crash, a copy set aside as a suspected duplicate, a record or items that cannot be
 * read, an inventory saved by zMenu 1.1. Normal menus write nothing.
 *
 * <p>Each file is YAML: the event, the player, the time, the details, and the items as base64 of
 * {@code ItemStack#serializeAsBytes()} ({@code ItemStack.deserializeBytes(Base64.getDecoder().decode(...))} gives them
 * back). A record that cannot be read is written as base64 of the whole container
 * ({@code PersistentDataContainer#serializeToBytes()}). The text is built on the player's thread, the file written in
 * the background.</p>
 */
final class RecoveryLog {

    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");

    private final ZMenuPlugin plugin;

    RecoveryLog(@NotNull ZMenuPlugin plugin) {
        this.plugin = plugin;
    }

    void write(@NotNull Player player, @NotNull String event, @NotNull Map<String, String> details, @NotNull String itemsName, @NotNull Collection<byte[]> items) {
        YamlConfiguration configuration = this.header(player, event, details);
        List<String> encoded = new ArrayList<>(items.size());
        for (byte[] bytes : items) encoded.add(Base64.getEncoder().encodeToString(bytes));
        configuration.set(itemsName, encoded);
        this.save(player, event, configuration);
    }

    void write(@NotNull Player player, @NotNull String event, @NotNull Map<String, String> details, @NotNull Map<String, Collection<byte[]>> items) {
        YamlConfiguration configuration = this.header(player, event, details);
        items.forEach((name, list) -> {
            List<String> encoded = new ArrayList<>(list.size());
            for (byte[] bytes : list) encoded.add(Base64.getEncoder().encodeToString(bytes));
            configuration.set(name, encoded);
        });
        this.save(player, event, configuration);
    }

    void write(@NotNull Player player, @NotNull String event, @NotNull Map<String, String> details, @NotNull PersistentDataContainer container) {
        YamlConfiguration configuration = this.header(player, event, details);
        try {
            configuration.set("container", Base64.getEncoder().encodeToString(container.serializeToBytes()));
        } catch (Exception exception) {
            configuration.set("container", "unavailable: " + exception);
        }
        this.save(player, event, configuration);
    }

    private YamlConfiguration header(Player player, String event, Map<String, String> details) {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.set("event", event);
        configuration.set("player", player.getName());
        configuration.set("uuid", player.getUniqueId().toString());
        configuration.set("time", LocalDateTime.now().toString());
        details.forEach((key, value) -> configuration.set("details." + key, value));
        return configuration;
    }

    private void save(Player player, String event, YamlConfiguration configuration) {
        String text = configuration.saveToString();
        File file = new File(new File(this.plugin.getDataFolder(), "recovery"), player.getUniqueId() + "-" + LocalDateTime.now().format(FILE_TIME) + "-" + event + ".yml");
        Runnable write = () -> {
            try {
                Files.createDirectories(file.getParentFile().toPath());
                Files.writeString(file.toPath(), text, StandardCharsets.UTF_8);
            } catch (Exception exception) {
                Logger.error("Unable to write the recovery file " + file + ", its content:\n" + text, exception);
            }
        };
        if (this.plugin.isEnabled()) this.plugin.getScheduler().runAsync(task -> write.run());
        else write.run();
    }
}
