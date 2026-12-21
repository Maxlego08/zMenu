package fr.maxlego08.menu.save;

import dev.dejvokep.boostedyaml.YamlDocument;
import dev.dejvokep.boostedyaml.block.Block;
import dev.dejvokep.boostedyaml.block.Comments;
import dev.dejvokep.boostedyaml.libs.org.snakeyaml.engine.v2.comments.CommentLine;
import dev.dejvokep.boostedyaml.libs.org.snakeyaml.engine.v2.comments.CommentType;
import dev.dejvokep.boostedyaml.route.Route;
import dev.dejvokep.boostedyaml.settings.general.GeneralSettings;
import dev.dejvokep.boostedyaml.utils.format.NodeRole;
import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.config.yaml.LegacyBooleanSchema;
import fr.maxlego08.menu.api.configuration.ZMenuSettings;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.common.utils.Messages;
import fr.maxlego08.menu.settings.SettingsFileStore;
import fr.maxlego08.menu.settings.SettingsTestSupport;
import fr.maxlego08.menu.settings.ZSettings;
import fr.maxlego08.menu.settings.ZSettingsTexts;
import fr.maxlego08.menu.zcore.utils.VersionedYamlFile;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The language files of the jar, {@code src/main/resources/lang/<code>/}: {@code en} is written from the code (the
 * {@code Message} enum and zMenu's settings), every other folder follows it. Run the tests with
 * {@code -Dzmenu.generateLanguages=true} after changing an English text or adding a language folder (even empty): each
 * language keeps its translations, gets the new keys in English marked {@code # TODO translate}, the keys whose English
 * changed marked {@code # TODO translate again}, loses the keys English no longer has, and its {@code config-version}
 * goes up when its file changes, so that servers get the new keys.
 */
class LanguageFilesTest {

    private static final Path LANG = Path.of("src/main/resources/lang");
    private static final Pattern PLACEHOLDER = Pattern.compile("%[A-Za-z0-9_.-]+%");
    private static final String TODO_TRANSLATE = " TODO translate";
    private static final String TODO_CHANGED = " TODO translate again, the English text changed: ";

    @TempDir
    Path folder;

    private static YamlDocument newDocument() throws IOException {
        return YamlDocument.create(InputStream.nullInputStream(), GeneralSettings.DEFAULT, LegacyBooleanSchema.loaderSettings(),
                LegacyBooleanSchema.dumperSettings());
    }

    private static YamlDocument read(Path file) throws IOException {
        if (!Files.isRegularFile(file)) return null;
        try (InputStream stream = Files.newInputStream(file)) {
            return YamlDocument.create(stream, GeneralSettings.DEFAULT, LegacyBooleanSchema.loaderSettings(), LegacyBooleanSchema.dumperSettings());
        }
    }

    private static String readText(Path file) throws IOException {
        return Files.isRegularFile(file) ? Files.readString(file, StandardCharsets.UTF_8).replace("\r\n", "\n") : null;
    }

    private static List<String> codes() throws IOException {
        List<String> codes = new ArrayList<>(List.of(LanguageFiles.DEFAULT));
        try (Stream<Path> folders = Files.list(LANG)) {
            folders.filter(Files::isDirectory).map(path -> path.getFileName().toString()).filter(code -> !code.equals(LanguageFiles.DEFAULT))
                    .sorted().forEach(codes::add);
        }
        return codes;
    }

    private static String language(String code) {
        return Locale.forLanguageTag(code.replace('_', '-')).getDisplayName(Locale.ENGLISH);
    }

    private static void header(YamlDocument document, List<String> lines) {
        List<CommentLine> comments = new ArrayList<>();
        for (String line : lines) {
            comments.add(line == null ? Comments.BLANK_LINE : Comments.create(line, Comments.Position.BEFORE));
        }
        Comments.set(document.getBlock(VersionedYamlFile.VERSION_ROUTE), NodeRole.KEY, Comments.Position.BEFORE, comments);
    }

    private static List<String> messagesHeader() {
        return Arrays.asList("", " Documentation: https://docs.groupez.dev/zmenu/getting-started", " Online editor: https://minecraft-inventory-builder.com/", "",
                null, " Version of this file, zMenu uses it to add its new messages. Do not change it.");
    }

    private static List<String> settingsTextsHeader(String code) {
        return Arrays.asList(" Texts of /zm settings in " + language(code) + ": titles, categories, settings, choices and problems.",
                " /zm settings texts export <settings> writes the texts of a plugin's settings here, to translate them.", null,
                " Version of this file, zMenu uses it to add its new texts. Do not change it.");
    }

    /**
     * Writes the keys of a translation: its own text when it has one, else the English one marked to translate.
     */
    private static void translate(YamlDocument target, Route route, YamlDocument old, Object oldEnglish, Object english, boolean translated) {
        Block<?> block = target.getBlock(route);
        List<CommentLine> comments = new ArrayList<>();
        Block<?> previous = old == null ? null : old.getBlock(route);
        if (previous != null && Comments.get(previous, NodeRole.KEY, Comments.Position.BEFORE) != null) {
            for (CommentLine line : Comments.get(previous, NodeRole.KEY, Comments.Position.BEFORE)) {
                if (line.getCommentType() == CommentType.BLANK_LINE || line.getValue().startsWith(TODO_CHANGED)) continue;
                comments.add(line);
            }
        }
        if (!translated) {
            if (comments.stream().noneMatch(line -> line.getValue().equals(TODO_TRANSLATE))) comments.add(Comments.create(TODO_TRANSLATE, Comments.Position.BEFORE));
        } else if (oldEnglish != null && !oldEnglish.equals(english)) {
            comments.add(Comments.create(TODO_CHANGED + english, Comments.Position.BEFORE));
        } else if (previous != null) {
            Comments.get(previous, NodeRole.KEY, Comments.Position.BEFORE).stream().filter(line -> line.getValue().startsWith(TODO_CHANGED)).forEach(comments::add);
        }
        if (!comments.isEmpty()) Comments.set(block, NodeRole.KEY, Comments.Position.BEFORE, comments);
    }

    private static String messages(String code, YamlDocument old, String oldText, YamlDocument oldEnglish) throws IOException {
        YamlDocument document = newDocument();
        document.set(VersionedYamlFile.VERSION_ROUTE, 0);
        header(document, messagesHeader());
        Map<Message, Messages.Source> translations = old == null ? Map.of() : MessageLoader.read(old);
        Map<Message, Messages.Source> previousEnglish = oldEnglish == null ? Map.of() : MessageLoader.read(oldEnglish);
        boolean english = code.equals(LanguageFiles.DEFAULT);
        for (Message message : Message.values()) {
            Messages.Source source = Messages.Source.of(message);
            Messages.Source translation = english ? source : translations.get(message);
            MessageLoader.write(document, message.path(), translation == null ? source : translation);
            if (!english) {
                translate(document, Route.from(message.path()), old, previousEnglish.get(message), source, translation != null);
            }
        }
        return versioned(document, old, oldText);
    }

    private static Map<List<String>, String> englishTexts(Path folder) {
        ZSettings settings = new ZSettings(ZMenuKeys.fileKey("zMenu", "zmenu"), SettingsTestSupport.plugin("zMenu"), ZMenuSettings.SCHEMA,
                new SettingsFileStore(folder.resolve("config.yml").toFile(), null), new SettingsTestSupport.DirectRuntime());
        settings.reload();
        ZSettingsTexts texts = new ZSettingsTexts(folder.resolve("none.yml").toFile(), Logger.getAnonymousLogger(), () -> "Other");
        texts.load();
        return texts.entries(List.of(settings));
    }

    private static Route route(List<String> path) {
        return Route.from(path.toArray());
    }

    private static String settingsTexts(String code, Map<List<String>, String> english, YamlDocument old, String oldText, YamlDocument oldEnglish) throws IOException {
        YamlDocument document = newDocument();
        document.set(VersionedYamlFile.VERSION_ROUTE, 0);
        header(document, settingsTextsHeader(code));
        boolean isEnglish = code.equals(LanguageFiles.DEFAULT);
        for (Map.Entry<List<String>, String> entry : english.entrySet()) {
            Route route = route(entry.getKey());
            String translation = isEnglish || old == null ? null : old.getOptionalString(route).orElse(null);
            document.set(route, translation == null ? entry.getValue() : translation);
            if (!isEnglish) {
                String previous = oldEnglish == null ? null : oldEnglish.getOptionalString(route).orElse(null);
                translate(document, route, old, previous, entry.getValue(), translation != null);
            }
        }
        return versioned(document, old, oldText);
    }

    /**
     * @return the file with the version of {@code old}, or the next one when its text changed
     */
    private static String versioned(YamlDocument document, YamlDocument old, String oldText) throws IOException {
        int version = old == null ? 0 : old.getOptionalInt(VersionedYamlFile.VERSION_ROUTE).orElse(0);
        if (version > 0) {
            document.set(VersionedYamlFile.VERSION_ROUTE, version);
            String text = document.dump();
            if (text.equals(oldText)) return text;
        }
        document.set(VersionedYamlFile.VERSION_ROUTE, version + 1);
        return document.dump();
    }

    private Map<Path, String> expectedFiles() throws IOException {
        Map<List<String>, String> english = englishTexts(this.folder);
        YamlDocument oldEnglishMessages = read(LANG.resolve(LanguageFiles.DEFAULT).resolve(LanguageFiles.MESSAGES));
        YamlDocument oldEnglishTexts = read(LANG.resolve(LanguageFiles.DEFAULT).resolve(LanguageFiles.SETTINGS_TEXTS));
        Map<Path, String> files = new LinkedHashMap<>();
        for (String code : codes()) {
            Path messages = LANG.resolve(code).resolve(LanguageFiles.MESSAGES);
            Path texts = LANG.resolve(code).resolve(LanguageFiles.SETTINGS_TEXTS);
            files.put(messages, messages(code, read(messages), readText(messages), oldEnglishMessages));
            files.put(texts, settingsTexts(code, english, read(texts), readText(texts), oldEnglishTexts));
        }
        return files;
    }

    @Test
    void theLanguageFilesFollowTheCode() throws IOException {
        Map<Path, String> expected = this.expectedFiles();
        List<String> outdated = new ArrayList<>();
        for (Map.Entry<Path, String> file : expected.entrySet()) {
            if (file.getValue().equals(readText(file.getKey()))) continue;
            if (Boolean.getBoolean("zmenu.generateLanguages")) {
                Files.createDirectories(file.getKey().getParent());
                Files.writeString(file.getKey(), file.getValue(), StandardCharsets.UTF_8);
            } else {
                outdated.add(file.getKey().toString());
            }
        }
        assertEquals(List.of(), outdated, "the language files do not follow the code, run the tests with -Dzmenu.generateLanguages=true");
    }

    private static Set<String> placeholders(Object text) {
        Set<String> placeholders = new TreeSet<>();
        Matcher matcher = PLACEHOLDER.matcher(String.valueOf(text));
        while (matcher.find()) placeholders.add(matcher.group());
        return placeholders;
    }

    @Test
    void theTranslationsKeepThePlaceholders() throws IOException {
        Map<List<String>, String> english = englishTexts(this.folder);
        List<String> problems = new ArrayList<>();
        for (String code : codes()) {
            YamlDocument messages = read(LANG.resolve(code).resolve(LanguageFiles.MESSAGES));
            YamlDocument texts = read(LANG.resolve(code).resolve(LanguageFiles.SETTINGS_TEXTS));
            if (messages != null) {
                MessageLoader.read(messages).forEach((message, source) -> {
                    Set<String> found = new TreeSet<>();
                    source.lines().forEach(line -> found.addAll(TextService.get().flow().compile(line).placeholders()));
                    Set<String> expected = new TreeSet<>();
                    message.defaultLines().forEach(line -> expected.addAll(TextService.get().flow().compile(line).placeholders()));
                    if (!found.equals(expected)) problems.add(code + " " + message.path() + " has " + found + " instead of " + expected);
                });
            }
            if (texts != null) {
                english.forEach((path, text) -> texts.getOptionalString(route(path)).ifPresent(translation -> {
                    if (!placeholders(translation).equals(placeholders(text))) {
                        problems.add(code + " " + path + " has " + placeholders(translation) + " instead of " + placeholders(text));
                    }
                }));
            }
        }
        assertEquals(List.of(), problems);
    }

    private Plugin plugin() {
        File dataFolder = this.folder.resolve("zMenu").toFile();
        Logger logger = Logger.getAnonymousLogger();
        return (Plugin) Proxy.newProxyInstance(Plugin.class.getClassLoader(), new Class[]{Plugin.class}, (proxy, method, args) -> switch (method.getName()) {
            case "getDataFolder" -> dataFolder;
            case "getLogger" -> logger;
            case "getResource" -> LanguageFilesTest.class.getClassLoader().getResourceAsStream((String) args[0]);
            case "getName" -> "zMenu";
            default -> null;
        });
    }

    @Test
    void aLanguageTheJarDoesNotHaveStartsAsACopyOfEnglish() throws IOException {
        Plugin plugin = this.plugin();

        YamlDocument document = LanguageFiles.open(plugin, "de", LanguageFiles.MESSAGES, Set.of(), false);

        assertTrue(LanguageFiles.file(plugin.getDataFolder(), "de", LanguageFiles.MESSAGES).isFile());
        assertEquals(Messages.Source.of(Message.SETTINGS_EDITOR_CLOSE), MessageLoader.read(document).get(Message.SETTINGS_EDITOR_CLOSE));
    }

    @Test
    void theSettingsTextsAreReadFromTheFolderOfTheLanguage() {
        Plugin plugin = this.plugin();
        ZSettings settings = new ZSettings(ZMenuKeys.fileKey("zMenu", "zmenu"), SettingsTestSupport.plugin("zMenu"), ZMenuSettings.SCHEMA,
                new SettingsFileStore(this.folder.resolve("config.yml").toFile(), null), new SettingsTestSupport.DirectRuntime());
        settings.reload();
        ZSettingsTexts texts = new ZSettingsTexts(code -> {
            try {
                LanguageFiles.open(plugin, code, LanguageFiles.SETTINGS_TEXTS, Set.of(), true);
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
            return LanguageFiles.file(plugin.getDataFolder(), code, LanguageFiles.SETTINGS_TEXTS);
        }, Logger.getAnonymousLogger(), () -> "Autres");

        texts.language("fr");

        assertEquals(List.of(), texts.checkAll(List.of(settings)));
        assertEquals("Langue", texts.label(settings, ZMenuSettings.LANGUAGE));
        assertEquals("Délai du rechargement à chaud", texts.label(settings, ZMenuSettings.HOT_RELOAD_DELAY));

        texts.language("en");

        assertEquals("Language", texts.label(settings, ZMenuSettings.LANGUAGE));
    }

    @Test
    void theFilesOfZMenu11MoveToTheEnglishFolder() throws IOException {
        Plugin plugin = this.plugin();
        Files.createDirectories(plugin.getDataFolder().toPath());
        Files.writeString(plugin.getDataFolder().toPath().resolve(LanguageFiles.MESSAGES), "prefix: 'x'\n");

        LanguageFiles.migrate(plugin);

        assertFalse(new File(plugin.getDataFolder(), LanguageFiles.MESSAGES).exists());
        assertEquals("prefix: 'x'\n", Files.readString(LanguageFiles.file(plugin.getDataFolder(), LanguageFiles.DEFAULT, LanguageFiles.MESSAGES).toPath()));
    }

    @Test
    void theLanguageCodeFallsBackOnEnglish() {
        assertEquals("fr", LanguageFiles.code(" FR "));
        assertEquals("pt_br", LanguageFiles.code("pt_BR"));
        assertEquals("en", LanguageFiles.code("../x"));
        assertEquals("en", LanguageFiles.code(null));
    }
}
