package fr.maxlego08.menu.api.registry;

import org.bukkit.Material;
import org.bukkit.Tag;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

public final class TagRegistry {
    private static final Map<String, Tag<Material>> TAGS = new HashMap<>();

    private TagRegistry() {
    }

    static {
        for (Field field : Tag.class.getDeclaredFields()) {
            if (Tag.class.isAssignableFrom(field.getType())) {
                try {
                    Class<?> genericType = (Class<?>) ((java.lang.reflect.ParameterizedType) field.getGenericType()).getActualTypeArguments()[0];
                    if (Material.class.isAssignableFrom(genericType)) {
                        //noinspection unchecked
                        registerTag(field.getName(), (Tag<Material>) field.get(null));
                    }
                } catch (Exception ignored) {
                }
            }
        }
    }

    public static void registerTag(@NotNull String key, @NotNull Tag<Material> tag) {
        TAGS.put(key, tag);
    }

    @Nullable
    public static Tag<Material> getMaterialTag(@NotNull String key) {
        return TAGS.get(key);
    }
}
