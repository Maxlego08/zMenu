package fr.maxlego08.menu.hooks.nexo.canvas;

import com.google.gson.stream.JsonWriter;
import fr.maxlego08.menu.common.canvas.TextureMetrics;
import fr.maxlego08.menu.dialog.canvas.pack.BuiltPackReader;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.StringWriter;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Reads Nexo's resource pack. Nexo describes it with its own copy of the creative library, which zMenu does
 * not compile against, so the pack is only reached by reflection.
 */
final class NexoPackAccess {

    private static final String DEFAULT_ZIP = "plugins/Nexo/pack/pack.zip";
    private static volatile PackContent lastPack;
    private static volatile Path zip;
    private static BuiltPackReader built;

    private NexoPackAccess() {
    }

    /**
     * What Nexo's pack holds when Nexo finished generating it. Nexo then renames the models and textures of the
     * same pack object to obfuscate it, so what it holds is kept apart: files generated later, on a dialog reload,
     * use the names zMenu's files had during the build, and only differ when the dialogs changed.
     *
     * @param loader   The class loader of Nexo's copy of creative.
     * @param formats  The formats of its {@code pack.mcmeta}, or null when unknown.
     * @param textures Its textures.
     * @param items    Its item definitions.
     * @param models   Its models.
     */
    private record PackContent(@NotNull ClassLoader loader, @Nullable Object formats, @NotNull Map<Key, Object> textures, @NotNull Map<Key, Object> items,
                               @NotNull Map<Key, Object> models) {

        private static @NotNull PackContent of(@NotNull Object pack) {
            return new PackContent(pack.getClass().getClassLoader(), invoke(invoke(pack, "packMeta"), "formats"), byKey(invoke(pack, "textures")),
                    byKey(invoke(pack, "items")), byKey(invoke(pack, "models")));
        }

        private static @NotNull Map<Key, Object> byKey(@Nullable Object resources) {
            Map<Key, Object> byKey = new HashMap<>();
            if (resources instanceof Collection<?> collection) {
                for (Object resource : collection) {
                    if (resource instanceof Keyed keyed) byKey.put(keyed.key(), resource);
                }
            }
            return byKey;
        }
    }

    /**
     * Keeps the textures, item definitions and models of the pack Nexo is building.
     *
     * @param event A {@code NexoPostPackGenerateEvent}.
     */
    static void remember(@NotNull Object event) {
        Object pack = invoke(event, "getResourcePack");
        if (pack != null) lastPack = PackContent.of(pack);
        zip = null;
    }

    /**
     * Adds a folder to the pack Nexo is building.
     *
     * @param event  A {@code NexoPostPackGenerateEvent}.
     * @param folder The folder, holding {@code assets/...}.
     * @return True if Nexo accepted it.
     */
    static boolean addFolder(@NotNull Object event, @NotNull File folder) {
        try {
            Method method = event.getClass().getMethod("addResourcePack", File.class);
            return Boolean.TRUE.equals(method.invoke(event, folder));
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return false;
        }
    }

    /**
     * Reads a texture of Nexo's pack, from the last pack Nexo built, or from its {@code pack} folder.
     *
     * @param texture The texture, such as {@code minecraft:required/ui/menu_items.png}.
     * @return The image, or an empty result.
     */
    static @NotNull Optional<BufferedImage> readTexture(@NotNull Key texture) {
        return readFile("assets/" + texture.namespace() + "/textures/" + texture.value()).map(TextureMetrics::read);
    }

    /**
     * Reads a file of Nexo's pack. While the pack Nexo builds is known (from its first build on), item definitions,
     * models and textures come from what it held before Nexo obfuscated it: the real item copies then use Nexo's own
     * names and its obfuscation renames them with its models, and a dialog reload writes the same files as the
     * build. A name read from the zip would be the one of the previous build, which obfuscation changes. Before the
     * first build they come from the zip Nexo last wrote, consistent with itself. Anything else comes from its
     * {@code pack} folder.
     *
     * @param path The path inside the pack, such as {@code assets/minecraft/textures/font/ascii.png}.
     * @return The bytes, or an empty result.
     */
    static @NotNull Optional<byte[]> readFile(@NotNull String path) {
        PackContent pack = lastPack;
        if (pack != null) {
            Key texture = textureKey(path);
            if (texture != null) {
                Object writable = invoke(pack.textures().get(texture), "data");
                if (invoke(writable, "toByteArray") instanceof byte[] data) return Optional.of(data);
            }
            Optional<byte[]> json = readJson(pack, path);
            if (json.isPresent()) return json;
        } else {
            Optional<byte[]> built = readBuilt(path);
            if (built.isPresent()) return built;
        }

        Plugin nexo = Bukkit.getPluginManager().getPlugin("Nexo");
        if (nexo == null || path.contains("..")) return Optional.empty();
        Path file = nexo.getDataFolder().toPath().resolve("pack").resolve(path);
        if (!Files.isRegularFile(file)) return Optional.empty();
        try {
            return Optional.of(Files.readAllBytes(file));
        } catch (IOException exception) {
            return Optional.empty();
        }
    }

    /**
     * Writes an item definition or a model of the pack Nexo builds as JSON, with creative's own serializers.
     */
    private static @NotNull Optional<byte[]> readJson(@NotNull PackContent pack, @NotNull String path) {
        String[] parts = path.split("/", 4);
        if (parts.length < 4 || !parts[0].equals("assets") || !parts[3].endsWith(".json")) return Optional.empty();
        String serializer = switch (parts[2]) {
            case "items" -> "item.ItemSerializer";
            case "models" -> "model.ModelSerializer";
            default -> null;
        };
        String value = parts[3].substring(0, parts[3].length() - ".json".length());
        if (serializer == null || !Key.parseableNamespace(parts[1]) || !Key.parseableValue(value)) return Optional.empty();
        Object resource = (parts[2].equals("items") ? pack.items() : pack.models()).get(Key.key(parts[1], value));
        if (resource == null) return Optional.empty();
        try {
            Class<?> type = pack.loader().loadClass("team.unnamed.creative.serialize.minecraft." + serializer);
            Class<?> formatType = pack.loader().loadClass("team.unnamed.creative.metadata.pack.PackFormat");
            Object format = pack.formats();
            if (!formatType.isInstance(format)) format = formatType.getField("UNKNOWN").get(null);
            StringWriter output = new StringWriter();
            try (JsonWriter writer = new JsonWriter(output)) {
                type.getMethod("serializeToJson", Object.class, JsonWriter.class, formatType).invoke(type.getField("INSTANCE").get(null), resource, writer, format);
            }
            return Optional.of(output.toString().getBytes(StandardCharsets.UTF_8));
        } catch (ReflectiveOperationException | IOException | RuntimeException | LinkageError exception) {
            return Optional.empty();
        }
    }

    private static @NotNull Optional<byte[]> readBuilt(@NotNull String path) {
        BuiltPackReader reader;
        synchronized (NexoPackAccess.class) {
            if (built == null) built = BuiltPackReader.forServer();
            reader = built;
        }
        return reader.read(zipPath(), path);
    }

    /**
     * @return Where Nexo writes its zip: {@code Pack.generation.output_path} of its {@code settings.yml}, from the
     * server folder.
     */
    private static @Nullable Path zipPath() {
        Path known = zip;
        if (known != null) return known;
        Plugin nexo = Bukkit.getPluginManager().getPlugin("Nexo");
        if (nexo == null) return null;
        String output = DEFAULT_ZIP;
        File settings = new File(nexo.getDataFolder(), "settings.yml");
        if (settings.isFile()) output = YamlConfiguration.loadConfiguration(settings).getString("Pack.generation.output_path", DEFAULT_ZIP);
        known = Bukkit.getWorldContainer().toPath().resolve(output).normalize();
        zip = known;
        return known;
    }

    private static @Nullable Key textureKey(@NotNull String path) {
        String[] parts = path.split("/", 4);
        if (parts.length < 4 || !parts[0].equals("assets") || !parts[2].equals("textures")) return null;
        if (!Key.parseableNamespace(parts[1]) || !Key.parseableValue(parts[3])) return null;
        return Key.key(parts[1], parts[3]);
    }

    private static @Nullable Object invoke(@Nullable Object target, @NotNull String name, Object... arguments) {
        if (target == null) return null;
        try {
            for (Method method : target.getClass().getMethods()) {
                if (!method.getName().equals(name) || method.getParameterCount() != arguments.length) continue;
                Class<?>[] types = method.getParameterTypes();
                boolean matches = true;
                for (int index = 0; index < types.length; index++) {
                    if (!types[index].isInstance(arguments[index])) matches = false;
                }
                if (matches) return accessible(method).invoke(target, arguments);
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
        return null;
    }

    /**
     * The same method declared by a public type: creative's implementations ({@code TextureImpl}...) are not public,
     * and a method found on them cannot be called from another package, only through their public interfaces.
     */
    private static @NotNull Method accessible(@NotNull Method method) {
        if (Modifier.isPublic(method.getDeclaringClass().getModifiers())) return method;
        Method found = publicMethod(method.getDeclaringClass(), method);
        return found != null ? found : method;
    }

    private static @Nullable Method publicMethod(@Nullable Class<?> type, @NotNull Method method) {
        if (type == null) return null;
        if (Modifier.isPublic(type.getModifiers())) {
            try {
                return type.getMethod(method.getName(), method.getParameterTypes());
            } catch (NoSuchMethodException ignored) {
            }
        }
        for (Class<?> parent : type.getInterfaces()) {
            Method found = publicMethod(parent, method);
            if (found != null) return found;
        }
        return publicMethod(type.getSuperclass(), method);
    }
}
