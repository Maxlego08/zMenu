package fr.maxlego08.menu.save;

import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.text.MessageType;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.Messages;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Reads {@code messages.yml} into {@link Messages}: each message as the server writes it (a text, a list of lines, or a
 * section with {@code type} and {@code message}/{@code messages}), the English text for the others, which are added
 * to the file. A time message still written with {@code %02d} (before the named placeholders) is replaced by its new
 * text, with a log line.
 */
public class MessageLoader {

    private final ZMenuPlugin plugin;

    public MessageLoader(ZMenuPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        File file = new File(this.plugin.getDataFolder(), "messages.yml");
        YamlConfiguration configuration = YamlConfiguration.loadConfiguration(file);
        Map<Message, Messages.Source> sources = read(configuration);
        for (Message reset : resetLegacyTimes(configuration, sources)) {
            Logger.info("messages.yml: " + reset.path() + " used %02d, it now uses named placeholders and is reset to " + reset.defaultLines().getFirst(),
                    Logger.LogType.WARNING);
        }
        if (addMissing(configuration, sources)) {
            try {
                configuration.save(file);
            } catch (IOException exception) {
                Logger.error(exception);
            }
        }
        Messages.install(sources);
    }

    /**
     * @param configuration the content of {@code messages.yml}
     * @return the messages the file gives, as written
     */
    @NotNull
    public static Map<Message, Messages.Source> read(@NotNull ConfigurationSection configuration) {
        Map<Message, Messages.Source> sources = new EnumMap<>(Message.class);
        for (Message message : Message.values()) {
            Messages.Source source = read(configuration, message.path());
            if (source != null) {
                sources.put(message, source);
            }
        }
        return sources;
    }

    private static Messages.Source read(ConfigurationSection configuration, String path) {
        if (configuration.isConfigurationSection(path)) {
            MessageType type;
            try {
                type = MessageType.valueOf(configuration.getString(path + ".type", "TCHAT").toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException exception) {
                type = MessageType.TCHAT;
            }
            List<String> lines = configuration.getStringList(path + ".messages");
            if (lines.isEmpty() && configuration.isString(path + ".message")) {
                lines = List.of(configuration.getString(path + ".message"));
            }
            return lines.isEmpty() ? null : new Messages.Source(type, lines);
        }
        if (configuration.isList(path)) {
            List<String> lines = configuration.getStringList(path);
            return lines.isEmpty() ? null : new Messages.Source(MessageType.TCHAT, lines);
        }
        if (configuration.isString(path)) {
            return new Messages.Source(MessageType.TCHAT, List.of(configuration.getString(path)));
        }
        return null;
    }

    /**
     * Removes the time messages still written with {@code %02d}, so that {@link #addMissing} writes their new text.
     *
     * @return the messages removed
     */
    static List<Message> resetLegacyTimes(ConfigurationSection configuration, Map<Message, Messages.Source> sources) {
        List<Message> reset = new ArrayList<>();
        for (Message message : Message.values()) {
            Messages.Source source = sources.get(message);
            if (source != null && message.name().startsWith("TIME_") && source.lines().stream().anyMatch(line -> line.contains("%02d"))) {
                sources.remove(message);
                configuration.set(message.path(), null);
                reset.add(message);
            }
        }
        return reset;
    }

    /**
     * Writes the messages the file does not have.
     *
     * @return whether the file changed
     */
    static boolean addMissing(ConfigurationSection configuration, Map<Message, Messages.Source> sources) {
        boolean changed = false;
        for (Message message : Message.values()) {
            if (sources.containsKey(message)) continue;
            write(configuration, message);
            changed = true;
        }
        return changed;
    }

    /**
     * Writes the English text of a message in the form {@code messages.yml} uses.
     */
    public static void write(@NotNull ConfigurationSection configuration, @NotNull Message message) {
        String path = message.path();
        List<String> lines = message.defaultLines();
        if (message.defaultType() != MessageType.TCHAT) {
            configuration.set(path + ".type", message.defaultType().name());
            if (lines.size() > 1) {
                configuration.set(path + ".messages", lines);
            } else {
                configuration.set(path + ".message", lines.getFirst());
            }
        } else {
            configuration.set(path, lines.size() > 1 ? lines : lines.getFirst());
        }
    }
}
