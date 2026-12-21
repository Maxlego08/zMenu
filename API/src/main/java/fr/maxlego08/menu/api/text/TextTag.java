package fr.maxlego08.menu.api.text;

import fr.maxlego08.menu.api.ZMenuKeys;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * MiniMessage tags added to zMenu's text engine, an entry of {@link fr.maxlego08.menu.api.registry.Registries#TEXT_TAG}.
 * Registering one makes its tags work in every text zMenu formats, removing it (or its owner disabling) takes them out,
 * and the texts already compiled are compiled again on their next use.
 *
 * @param key      the entry key
 * @param resolver the tags
 */
public record TextTag(@NotNull Key key, @NotNull TagResolver resolver) implements Keyed {

    /**
     * Creates an entry.
     *
     * @param key      the entry key
     * @param resolver the tags
     */
    public TextTag {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(resolver, "resolver");
    }

    /**
     * One tag, {@code <name>}, keyed by its name.
     *
     * @param name the tag name
     * @param tag  the tag
     * @return the entry
     */
    @NotNull
    public static TextTag of(@NotNull String name, @NotNull Tag tag) {
        return new TextTag(ZMenuKeys.parse(name), TagResolver.resolver(name, tag));
    }

    /**
     * Several tags under one key.
     *
     * @param id       the entry name
     * @param resolver the tags
     * @return the entry
     */
    @NotNull
    public static TextTag of(@NotNull String id, @NotNull TagResolver resolver) {
        return new TextTag(ZMenuKeys.parse(id), resolver);
    }
}
