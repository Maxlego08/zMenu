package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableString;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.WritableBookContent;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sets the {@code writable_book_content} data component: the pages of a book and quill.
 */
@SuppressWarnings("unused")
public class WritableBookContentComponent extends ItemComponent {
    private final @Nullable ResolvableString title;
    private final @NotNull List<ResolvableString> pages;

    /**
     * Creates the component.
     *
     * @param title the title, or {@code null} for none
     * @param pages the page texts
     */
    public WritableBookContentComponent(@Nullable ResolvableString title, @NotNull List<ResolvableString> pages) {
        this.title = title;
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
     * Returns the page texts.
     *
     * @return the pages
     */
    public @NotNull List<ResolvableString> getPages() {
        return this.pages;
    }

    @Override
    public @Nullable Object serialize() {
        List<Map<String, Object>> rawPages = new ArrayList<>();
        for (ResolvableString page : this.pages) {
            Map<String, Object> rawPage = new LinkedHashMap<>();
            rawPage.put("raw", page.serialize());
            rawPages.add(rawPage);
        }
        if (this.title != null) {
            if (rawPages.isEmpty()) rawPages.add(new LinkedHashMap<>());
            rawPages.getFirst().put("title", this.title.serialize());
        }

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("pages", rawPages);
        return map;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        WritableBookContent.Builder builder = WritableBookContent.writeableBookContent();

        Resolvable.applyResolvable(context, this.pages, builder::addPages);

        itemStack.setData(DataComponentTypes.WRITABLE_BOOK_CONTENT, builder.build());
    }
}
