package fr.maxlego08.menu.save;

import dev.dejvokep.boostedyaml.YamlDocument;
import fr.maxlego08.menu.zcore.utils.VersionedYamlFile;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * The language files of zMenu: {@code plugins/zMenu/lang/<code>/messages.yml} and {@code settings-texts.yml}. Each one
 * is copied from {@code lang/<code>/} in the jar and versioned like {@code config.yml} ({@link VersionedYamlFile}): the
 * server owner edits it there, a new version of zMenu adds its new keys. A language the jar does not have (any code,
 * such as {@code de}) starts as a copy of the English files, to translate.
 */
public final class LanguageFiles {

    public static final String DEFAULT = "en";
    public static final String MESSAGES = "messages.yml";
    public static final String SETTINGS_TEXTS = "settings-texts.yml";
    private static final Pattern CODE = Pattern.compile("[a-z]{2,3}([_-][a-z0-9]{2,8})?");

    private LanguageFiles() {
    }

    /**
     * @param code a language code
     * @return whether it can name a language folder ({@code en}, {@code fr}, {@code pt_br})
     */
    public static boolean isCode(@Nullable String code) {
        return code != null && CODE.matcher(code).matches();
    }

    /**
     * @param code a language code, from {@code config.yml}
     * @return the code in lower case, or {@value #DEFAULT} when it cannot name a language
     */
    @NotNull
    public static String code(@Nullable String code) {
        String lower = code == null ? "" : code.trim().toLowerCase(Locale.ROOT);
        return isCode(lower) ? lower : DEFAULT;
    }

    /**
     * @return the path of a language file in the jar
     */
    @NotNull
    public static String resource(@NotNull String code, @NotNull String name) {
        return "lang/" + code + "/" + name;
    }

    /**
     * @return the language file in the data folder
     */
    @NotNull
    public static File file(@NotNull File dataFolder, @NotNull String code, @NotNull String name) {
        return new File(dataFolder, "lang" + File.separator + code + File.separator + name);
    }

    /**
     * Opens a language file of the data folder, created or updated from the jar: from the language's own file when the
     * jar has it, else from the English one.
     *
     * @param plugin        zMenu
     * @param code          the language
     * @param name          {@value #MESSAGES} or {@value #SETTINGS_TEXTS}
     * @param ignoredRoutes keys kept as the owner wrote them
     * @param keepAll       whether keys the jar no longer has are kept
     * @return the file, read
     * @throws IOException when it cannot be read or written
     */
    @NotNull
    public static YamlDocument open(@NotNull Plugin plugin, @NotNull String code, @NotNull String name, @NotNull Set<String> ignoredRoutes,
                                    boolean keepAll) throws IOException {
        String resource = hasResource(plugin, resource(code, name)) ? resource(code, name) : resource(DEFAULT, name);
        return VersionedYamlFile.open(file(plugin.getDataFolder(), code, name), () -> plugin.getResource(resource), plugin.getLogger(),
                ignoredRoutes, keepAll, Map.of());
    }

    private static boolean hasResource(Plugin plugin, String path) {
        try (InputStream stream = plugin.getResource(path)) {
            return stream != null;
        } catch (IOException exception) {
            return false;
        }
    }

    /**
     * Moves the files of zMenu 1.1 ({@code messages.yml}, and {@code settings-texts.yml} of the 1.2 previews) from the
     * data folder into {@code lang/en/}, where they are read now, unless that folder already has them.
     *
     * @param plugin zMenu
     */
    public static void migrate(@NotNull Plugin plugin) {
        for (String name : new String[]{MESSAGES, SETTINGS_TEXTS}) {
            File old = new File(plugin.getDataFolder(), name);
            File target = file(plugin.getDataFolder(), DEFAULT, name);
            if (!old.isFile() || target.exists()) continue;
            try {
                Files.createDirectories(target.getParentFile().toPath());
                Files.move(old.toPath(), target.toPath());
                plugin.getLogger().info(name + " is now read from lang/" + DEFAULT + "/" + name + ": moved there");
            } catch (IOException exception) {
                plugin.getLogger().warning("Cannot move " + name + " to lang/" + DEFAULT + "/" + name + ": " + exception.getMessage());
            }
        }
    }
}
