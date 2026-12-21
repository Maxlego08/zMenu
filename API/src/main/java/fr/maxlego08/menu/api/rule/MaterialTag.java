package fr.maxlego08.menu.api.rule;

import fr.maxlego08.menu.api.ZMenuKeys;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.jetbrains.annotations.NotNull;

/**
 * A tag of materials the {@code tag} rule can check, by the name written in a menu. zMenu
 * registers every material tag of {@link Tag} by the name of its field: {@code Tag.WOOL} is
 * {@code zmenu:wool}, which {@code WOOL}, {@code wool} and {@code Wool} name.
 *
 * @param key the key the tag is named by
 * @param tag the tag
 */
public record MaterialTag(@NotNull Key key, @NotNull Tag<Material> tag) implements Keyed {

    /**
     * Creates a tag named as {@link ZMenuKeys#parse(String)} reads the name.
     *
     * @param name the name, such as {@code WOOL} or {@code myplugin:gems}
     * @param tag  the tag
     * @return the material tag
     */
    public static @NotNull MaterialTag of(@NotNull String name, @NotNull Tag<Material> tag) {
        return new MaterialTag(ZMenuKeys.parse(name), tag);
    }
}
