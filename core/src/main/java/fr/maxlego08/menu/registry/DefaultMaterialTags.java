package fr.maxlego08.menu.registry;

import fr.maxlego08.menu.api.registry.WritableRegistry;
import fr.maxlego08.menu.api.rule.MaterialTag;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;

/**
 * Registers the material tags of {@link Tag} in {@link fr.maxlego08.menu.api.registry.Registries#MATERIAL_TAG},
 * each by the name of its field.
 */
public final class DefaultMaterialTags {

    private DefaultMaterialTags() {
    }

    /**
     * @param registry the material tag registry
     * @param owner    the owner of the tags, zMenu
     * @return how many tags were registered
     */
    @SuppressWarnings("unchecked")
    public static int register(@NotNull WritableRegistry<MaterialTag> registry, @NotNull String owner) {
        int count = 0;
        for (Field field : Tag.class.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers()) || !Tag.class.isAssignableFrom(field.getType())) continue;
            try {
                if (!(field.getGenericType() instanceof ParameterizedType type) || !(type.getActualTypeArguments()[0] instanceof Class<?> genericType)
                        || !Material.class.isAssignableFrom(genericType)) continue;
                Object tag = field.get(null);
                if (tag == null) continue;
                MaterialTag materialTag = MaterialTag.of(field.getName(), (Tag<Material>) tag);
                if (registry.contains(materialTag.key())) continue;
                registry.register(owner, materialTag);
                count++;
            } catch (Exception ignored) {
            }
        }
        return count;
    }
}
