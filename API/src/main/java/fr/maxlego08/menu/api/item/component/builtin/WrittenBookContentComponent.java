package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableEnum;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableString;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.WrittenBookContent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sets the {@code written_book_content} data component: the title, author, generation and pages of a written book.
 */
@SuppressWarnings("unused")
public class WrittenBookContentComponent extends ItemComponent {
    private final @Nullable ResolvableString title;
    private final @Nullable ResolvableString author;
    private final @Nullable ResolvableEnum<BookMeta.Generation> generation;
    private final @NotNull List<@NotNull ResolvableString> pages;

    /**
     * Creates the component.
     *
     * @param title      the title, or {@code null} for none
     * @param author     the author, or {@code null} for none
     * @param generation the copy generation, or {@code null} for the original
     * @param pages      the page texts
     */
    public WrittenBookContentComponent(@Nullable ResolvableString title, @Nullable ResolvableString author, @Nullable ResolvableEnum<BookMeta.Generation> generation, @NotNull List<@NotNull ResolvableString> pages) {
        this.title = title;
        this.author = author;
        this.generation = generation;
        this.pages = pages;
    }

    /**
     * Returns the title.
     *
     * @return the title, or {@code null}
     */
    public @Nullable ResolvableString getTitle() {
        return this.title;
    }

    /**
     * Returns the author.
     *
     * @return the author, or {@code null}
     */
    public @Nullable ResolvableString getAuthor() {
        return this.author;
    }

    /**
     * Returns the copy generation.
     *
     * @return the generation, or {@code null} for the original
     */
    public @Nullable ResolvableEnum<BookMeta.Generation> getGeneration() {
        return this.generation;
    }

    /**
     * Returns the page texts.
     *
     * @return the pages
     */
    public @NotNull List<@NotNull ResolvableString> getPages() {
        return this.pages;
    }

    @Override
    public @Nullable Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        if (this.title != null) map.put("title", this.title.serialize());
        if (this.author != null) map.put("author", this.author.serialize());
        if (this.generation != null) map.put("generation", this.generation.serialize());
        if (!this.pages.isEmpty()) {
            List<Map<String, Object>> rawPages = new ArrayList<>();
            for (ResolvableString page : this.pages) {
                Map<String, Object> rawPage = new LinkedHashMap<>();
                rawPage.put("raw", page.serialize());
                rawPages.add(rawPage);
            }
            map.put("pages", rawPages);
        }
        return map;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        String resolvedTitle = Resolvable.resolve(context, this.title);
        String resolvedAuthor = Resolvable.resolve(context, this.author);
        WrittenBookContent.Builder builder = WrittenBookContent.writtenBookContent(resolvedTitle != null ? resolvedTitle : "", resolvedAuthor != null ? resolvedAuthor : "");

        Resolvable.applyResolvable(context, this.generation, generation -> builder.generation(generation.ordinal()));
        for (ResolvableString page : this.pages) {
            Resolvable.applyResolvable(context, page, resolvedPage -> builder.addPage(LegacyComponentSerializer.legacySection().deserialize(resolvedPage)));
        }
        builder.resolved(true);

        itemStack.setData(DataComponentTypes.WRITTEN_BOOK_CONTENT, builder.build());
    }
}
