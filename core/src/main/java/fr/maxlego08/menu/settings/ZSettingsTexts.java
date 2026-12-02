package fr.maxlego08.menu.settings;

import fr.maxlego08.menu.api.settings.ChoiceSettingType;
import fr.maxlego08.menu.api.settings.ListSettingType;
import fr.maxlego08.menu.api.settings.Setting;
import fr.maxlego08.menu.api.settings.SettingCategory;
import fr.maxlego08.menu.api.settings.SettingMessage;
import fr.maxlego08.menu.api.settings.SettingMessages;
import fr.maxlego08.menu.api.settings.SettingType;
import fr.maxlego08.menu.api.settings.Settings;
import fr.maxlego08.menu.api.settings.SettingsTexts;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.settings.editor.SettingInputs;
import fr.robie.minimessageflow.Template;
import net.kyori.adventure.pointer.Pointered;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * The texts of the settings with the overrides of {@code settings-texts.yml}:
 * <pre>{@code
 * zmenu:zmenu:
 *   title: "..."
 *   categories:
 *     general: { label: "...", description: "..." }
 *   settings:
 *     enable-debug: { label: "...", description: "...", choices: { NAME: "..." } }
 * problems:
 *   between: "must be between %min% and %max%"
 * }</pre>
 * Keys are separated by {@code /} internally, so setting ids with dots ({@code hot-reload.delay-milliseconds}) stay one
 * key. A missing file or key keeps the text of the code. The file is read again with {@link #load()}; the texts are an
 * immutable map swapped at once.
 */
public final class ZSettingsTexts implements SettingsTexts {

    static final String PROBLEMS = "problems";
    private static final char SEPARATOR = '/';
    private static final Set<String> TEXT_FIELDS = Set.of("label", "description");

    private final File file;
    private final Logger logger;
    private final Supplier<String> otherCategory;
    private volatile Map<String, String> texts = Map.of();
    private final Map<String, Template> templates = new ConcurrentHashMap<>();

    /**
     * @param file          {@code settings-texts.yml}
     * @param logger        reports problems of the file
     * @param otherCategory the label of the settings without category, read each time (it comes from the messages)
     */
    public ZSettingsTexts(@NotNull File file, @NotNull Logger logger, @NotNull Supplier<String> otherCategory) {
        this.file = file;
        this.logger = logger;
        this.otherCategory = otherCategory;
    }

    @NotNull
    public File file() {
        return this.file;
    }

    private static YamlConfiguration newConfiguration() {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.options().pathSeparator(SEPARATOR);
        return configuration;
    }

    /**
     * Reads the file again. A file that cannot be read is reported and keeps the previous texts.
     */
    public void load() {
        if (!this.file.exists()) {
            this.texts = Map.of();
            return;
        }
        YamlConfiguration configuration = newConfiguration();
        try {
            configuration.loadFromString(Files.readString(this.file.toPath(), StandardCharsets.UTF_8));
        } catch (IOException | InvalidConfigurationException exception) {
            this.logger.warning(this.file.getName() + " cannot be read, the previous texts are kept: " + exception.getMessage());
            return;
        }
        Map<String, String> loaded = new HashMap<>();
        for (String path : configuration.getKeys(true)) {
            Object value = configuration.get(path);
            if (value instanceof String text) {
                loaded.put(path, text);
            } else if (!configuration.isConfigurationSection(path)) {
                this.logger.warning(this.file.getName() + ", " + path + ": expected a text");
            }
        }
        this.texts = Map.copyOf(loaded);
        this.templates.clear();
    }

    /**
     * Reports the keys of the file that name nothing of these settings (a typo in an id, a field that does not exist).
     *
     * @param settings registered settings
     * @return the unknown keys, each as {@code path: reason}
     */
    @NotNull
    public List<String> check(@NotNull Settings settings) {
        String prefix = settings.key().asString() + SEPARATOR;
        List<String> unknown = new ArrayList<>();
        for (String path : this.texts.keySet()) {
            if (!path.startsWith(prefix)) continue;
            String problem = problem(settings, path.substring(prefix.length()).split(String.valueOf(SEPARATOR)));
            if (problem != null) unknown.add(path + ": " + problem);
        }
        unknown.sort(null);
        for (String line : unknown) {
            this.logger.warning(this.file.getName() + ", " + line);
        }
        return unknown;
    }

    /**
     * Reports the top-level keys that are neither registered settings nor {@code problems}, then checks each settings.
     *
     * @param registered every registered settings
     * @return the unknown keys
     */
    @NotNull
    public List<String> checkAll(@NotNull Collection<Settings> registered) {
        Set<String> keys = registered.stream().map(settings -> settings.key().asString()).collect(Collectors.toSet());
        List<String> unknown = new ArrayList<>();
        for (String path : this.texts.keySet()) {
            String top = path.substring(0, Math.max(0, path.indexOf(SEPARATOR)));
            if (!top.equals(PROBLEMS) && !keys.contains(top)) unknown.add(path + ": no registered settings " + top);
        }
        unknown.sort(null);
        for (String line : unknown) {
            this.logger.warning(this.file.getName() + ", " + line);
        }
        for (Settings settings : registered) {
            unknown.addAll(this.check(settings));
        }
        return unknown;
    }

    private static String problem(Settings settings, String[] parts) {
        if (parts.length == 1 && parts[0].equals("title")) return null;
        if (parts.length == 3 && parts[0].equals("categories")) {
            boolean known = settings.schema().categories().stream().anyMatch(category -> category.id().equals(parts[1]));
            if (!known) return "no category " + parts[1];
            return TEXT_FIELDS.contains(parts[2]) ? null : "expected label or description";
        }
        if (parts.length >= 3 && parts[0].equals("settings")) {
            Setting<?> setting = settings.schema().setting(parts[1]).orElse(null);
            if (setting == null) return "no setting " + parts[1];
            if (parts.length == 3) return TEXT_FIELDS.contains(parts[2]) ? null : "expected label, description or choices";
            if (parts.length == 4 && parts[2].equals("choices")) {
                return choiceIds(setting).contains(parts[3]) ? null : "no choice " + parts[3];
            }
        }
        return "expected title, categories or settings";
    }

    private static List<String> choiceIds(Setting<?> setting) {
        SettingType<?> type = setting.type() instanceof ListSettingType<?> list ? list.elementType() : setting.type();
        if (!(type instanceof ChoiceSettingType<?> choices)) return List.of();
        return choices.choices().stream().map(choice -> format(type, choice)).toList();
    }

    @SuppressWarnings("unchecked")
    private static <E> String format(SettingType<E> type, Object value) {
        return type.format((E) value);
    }

    private String text(Settings settings, String... path) {
        return this.texts.get(settings.key().asString() + SEPARATOR + String.join(String.valueOf(SEPARATOR), path));
    }

    @Override
    public @NotNull String title(@NotNull Settings settings) {
        String override = this.text(settings, "title");
        return override != null ? override : settings.schema().title();
    }

    @Override
    public @NotNull String label(@NotNull Settings settings, @Nullable SettingCategory category) {
        if (category == null) return this.otherCategory.get();
        String override = this.text(settings, "categories", category.id(), "label");
        return override != null ? override : category.label();
    }

    @Override
    public @Nullable String description(@NotNull Settings settings, @Nullable SettingCategory category) {
        if (category == null) return null;
        String override = this.text(settings, "categories", category.id(), "description");
        return override != null ? override : category.description();
    }

    @Override
    public @NotNull String label(@NotNull Settings settings, @NotNull Setting<?> setting) {
        String override = this.text(settings, "settings", setting.id(), "label");
        return override != null ? override : setting.label();
    }

    @Override
    public @Nullable String description(@NotNull Settings settings, @NotNull Setting<?> setting) {
        String override = this.text(settings, "settings", setting.id(), "description");
        return override != null ? override : setting.description();
    }

    @Override
    public @NotNull String choice(@NotNull Settings settings, @NotNull Setting<?> setting, @NotNull Object choice) {
        SettingType<?> type = setting.type() instanceof ListSettingType<?> list ? list.elementType() : setting.type();
        String id = format(type, choice);
        String override = this.text(settings, "settings", setting.id(), "choices", id);
        if (override != null) return override;
        return SettingInputs.defaultChoiceLabel(setting, choice);
    }

    @Override
    public @NotNull String format(@NotNull SettingMessage message) {
        Map<String, String> texts = this.texts;
        return message.format(key -> texts.get(PROBLEMS + SEPARATOR + key));
    }

    @Override
    public @NotNull Component render(@NotNull SettingMessage message, @Nullable Pointered viewer) {
        String override = message.key() == null ? null : this.texts.get(PROBLEMS + SEPARATOR + message.key());
        String text = override == null ? message.fallback() : override;
        Template template = this.templates.computeIfAbsent(text, source -> TextService.get().flow().compile(source));
        Placeholders placeholders = new Placeholders();
        for (Map.Entry<String, Object> argument : message.arguments().entrySet()) {
            if (argument.getValue() instanceof SettingMessage nested) {
                placeholders.registerComponent(argument.getKey(), this.render(nested, viewer));
            } else {
                placeholders.registerRaw(argument.getKey(), String.valueOf(argument.getValue()));
            }
        }
        return template.render(placeholders.values(), viewer);
    }

    /**
     * Writes every current text of these settings (the override when there is one, else the code's) and every built-in
     * message into the file, keeping its other keys and comments, then reads it again. For translators.
     *
     * @param settings the settings to export
     * @return how many keys were written
     * @throws IOException when the file cannot be read or written
     */
    public int export(@NotNull Collection<Settings> settings) throws IOException {
        YamlConfiguration configuration = newConfiguration();
        if (this.file.exists()) {
            try {
                configuration.loadFromString(Files.readString(this.file.toPath(), StandardCharsets.UTF_8));
            } catch (InvalidConfigurationException exception) {
                throw new IOException(this.file.getName() + " cannot be read: " + exception.getMessage(), exception);
            }
        }
        int written = 0;
        for (Settings exported : settings) {
            String root = exported.key().asString() + SEPARATOR;
            written += put(configuration, root + "title", this.title(exported));
            for (SettingCategory category : exported.schema().categories()) {
                String path = root + "categories" + SEPARATOR + category.id() + SEPARATOR;
                written += put(configuration, path + "label", this.label(exported, category));
                written += put(configuration, path + "description", this.description(exported, category));
            }
            for (Setting<?> setting : exported.schema().settings()) {
                String path = root + "settings" + SEPARATOR + setting.id() + SEPARATOR;
                written += put(configuration, path + "label", this.label(exported, setting));
                written += put(configuration, path + "description", this.description(exported, setting));
                SettingType<?> type = setting.type() instanceof ListSettingType<?> list ? list.elementType() : setting.type();
                if (type instanceof ChoiceSettingType<?> choices) {
                    for (Object choice : choices.choices()) {
                        written += put(configuration, path + "choices" + SEPARATOR + format(type, choice), this.choice(exported, setting, choice));
                    }
                }
            }
        }
        for (Map.Entry<String, String> message : SettingMessages.defaults().entrySet()) {
            String path = PROBLEMS + SEPARATOR + message.getKey();
            if (!configuration.contains(path)) {
                written += put(configuration, path, message.getValue());
            }
        }
        File folder = this.file.getAbsoluteFile().getParentFile();
        if (folder != null) {
            Files.createDirectories(folder.toPath());
        }
        Files.writeString(this.file.toPath(), configuration.saveToString(), StandardCharsets.UTF_8);
        this.load();
        return written;
    }

    private static int put(YamlConfiguration configuration, String path, @Nullable String text) {
        if (text == null) return 0;
        configuration.set(path, text);
        return 1;
    }
}
