package fr.maxlego08.menu.dialog.canvas.widget;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.dialog.canvas.CanvasBuilder;
import fr.maxlego08.menu.api.dialog.canvas.CanvasElement;
import fr.maxlego08.menu.api.dialog.canvas.CanvasLayoutable;
import fr.maxlego08.menu.api.dialog.canvas.CanvasManager;
import fr.maxlego08.menu.api.dialog.canvas.CanvasRenderContext;
import fr.maxlego08.menu.api.dialog.canvas.CanvasVariants;
import fr.maxlego08.menu.api.dialog.canvas.ResolvedGlyph;
import fr.maxlego08.menu.api.dialog.canvas.source.CanvasEntry;
import fr.maxlego08.menu.api.dialog.canvas.source.CanvasListQuery;
import fr.maxlego08.menu.api.dialog.canvas.source.CanvasListSource;
import fr.maxlego08.menu.api.dialog.canvas.source.CanvasPage;
import fr.maxlego08.menu.api.dialog.canvas.source.CanvasPagedSource;
import fr.maxlego08.menu.api.dialog.canvas.source.CanvasSource;
import fr.maxlego08.menu.api.dialog.canvas.widget.AbstractPagedCanvasWidget;
import fr.maxlego08.menu.api.dialog.canvas.widget.CanvasWidgetSettings;
import fr.maxlego08.menu.api.dialog.canvas.widget.PageNavigation;
import fr.maxlego08.menu.dialog.canvas.source.CanvasSources;
import fr.maxlego08.menu.dialog.canvas.source.EntryIconVariants;
import fr.maxlego08.menu.dialog.canvas.source.EntryIcons;
import fr.maxlego08.menu.zcore.logger.Logger;
import net.kyori.adventure.key.Key;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

/**
 * Entries shown a page at a time, each drawn with a template.
 *
 * <pre>
 * shop:
 *   type: list
 *   entries: [sword, bow, apple, bread, shield]   # or a placeholder giving a list: "%my_plugin_items%"
 *                                 # or a source a plugin registers: { source: "myhomes:homes" }
 *   separator: ","                # splits a placeholder result
 *   per-page: 3
 *   x: 10
 *   y: 20
 *   columns: 1                    # slots per row: 1 (a column, default), per-page (a row), or a grid
 *                                 # (direction: row is the same as columns: per-page)
 *   slot-width: 200
 *   slot-height: 16
 *   gap: 2
 *   template:                     # one element placed in each slot, like a child of a row or a column
 *     type: row
 *     children:
 *       icon: { type: image, glyph: "minecraft:item/%entry%", glyph-values: [diamond_sword, bow, apple] }
 *       name: { type: text, text: "&lt;white&gt;%entry%" }
 *   empty-text: "&lt;gray&gt;Nothing here"   # optional, at x and y when there is no entry
 *   filter: "%canvas_search%"     # optional: only the entries containing it (any case), all when it is empty
 *   filter-on: "%entry%"          # optional: the text searched for each entry, with %entry%, %index%...
 *   previous: { x: 10, y: 80, width: 30, height: 12 }
 *   next: { x: 180, y: 80, width: 30, height: 12 }
 *   page-text: { x: 10, y: 82, width: 200, align: center }
 * </pre>
 * In the template: {@code %entry%}, {@code %index%} (from 0) and {@code %number%} (from 1). Its pack keys
 * use {@code *-values} as anywhere, so an entry outside them draws the default. The entries of a source also give
 * {@code %entry_<field>%} and their item ({@code item: entry} on an item element), shown as written. A source is
 * asked once per drawing; a paged source filters itself, so its list cannot set {@code filter-on}. The value of the
 * widget is the page, from 1. Plus the keys of {@link CanvasWidgetSettings} and {@link PageNavigation}.
 */
public final class ListWidget extends AbstractPagedCanvasWidget {

    public static final String TYPE = "list";

    private final List<String> entries;
    private final String source;
    private final Key sourceKey;
    private final MenuPlugin plugin;
    private final String separator;
    private final int perPage;
    private final int columns;
    private final int slotWidth;
    private final int slotHeight;
    private final int gap;
    private final CanvasLayoutable template;
    private final String emptyText;
    private final String font;
    private final String filter;
    private final String filterOn;
    private final AtomicBoolean failureLogged = new AtomicBoolean();

    public ListWidget(@NotNull CanvasWidgetSettings settings, @NotNull PageNavigation navigation, @NotNull List<String> entries, @Nullable String source,
                      @NotNull String separator, int perPage, int columns, int slotWidth, int slotHeight, int gap, @NotNull CanvasLayoutable template,
                      @Nullable String emptyText, @NotNull String font) {
        this(settings, navigation, entries, source, separator, perPage, columns, slotWidth, slotHeight, gap, template, emptyText, font, null, "%entry%");
    }

    public ListWidget(@NotNull CanvasWidgetSettings settings, @NotNull PageNavigation navigation, @NotNull List<String> entries, @Nullable String source,
                      @NotNull String separator, int perPage, int columns, int slotWidth, int slotHeight, int gap, @NotNull CanvasLayoutable template,
                      @Nullable String emptyText, @NotNull String font, @Nullable String filter, @NotNull String filterOn) {
        this(settings, navigation, entries, source, null, null, separator, perPage, columns, slotWidth, slotHeight, gap, template, emptyText, font, filter,
                filterOn);
    }

    /**
     * @param sourceKey The key of the {@link CanvasSource} giving the entries, or null for the entries or the placeholder.
     * @param plugin    The plugin, to find the source; null only without a source.
     */
    public ListWidget(@NotNull CanvasWidgetSettings settings, @NotNull PageNavigation navigation, @NotNull List<String> entries, @Nullable String source,
                      @Nullable Key sourceKey, @Nullable MenuPlugin plugin, @NotNull String separator, int perPage, int columns, int slotWidth,
                      int slotHeight, int gap, @NotNull CanvasLayoutable template, @Nullable String emptyText, @NotNull String font,
                      @Nullable String filter, @NotNull String filterOn) {
        super(settings, navigation);
        this.entries = List.copyOf(entries);
        this.source = source;
        this.sourceKey = sourceKey;
        this.plugin = plugin;
        this.separator = separator;
        this.perPage = perPage;
        this.columns = Math.clamp(columns, 1, Math.max(1, perPage));
        this.slotWidth = slotWidth;
        this.slotHeight = slotHeight;
        this.gap = gap;
        this.template = template;
        this.emptyText = emptyText;
        this.font = font;
        this.filter = filter;
        this.filterOn = filterOn;
    }

    /**
     * @return The key of the source giving the entries, if the list has one.
     */
    public @NotNull Optional<Key> sourceKey() {
        return Optional.ofNullable(this.sourceKey);
    }

    /**
     * @param context The player.
     * @return The entries for the player, for a list without a source.
     */
    public @NotNull List<String> entries(@NotNull CanvasRenderContext context) {
        List<String> all = this.source == null ? this.entries : split(context.resolve(this.source), this.separator);
        String query = this.query(context);
        if (query.isEmpty()) return all;
        List<String> kept = new ArrayList<>();
        for (int index = 0; index < all.size(); index++) {
            String entry = all.get(index);
            String searched = this.entryContext(context, entry, index).resolve(this.filterOn).toLowerCase(Locale.ROOT);
            if (searched.contains(query)) kept.add(entry);
        }
        return kept;
    }

    /**
     * @param text      A list as text.
     * @param separator What separates two entries.
     * @return The entries, trimmed, without empty ones.
     */
    public static @NotNull List<String> split(@NotNull String text, @NotNull String separator) {
        List<String> entries = new ArrayList<>();
        for (String entry : text.split(Pattern.quote(separator), -1)) {
            String trimmed = entry.trim();
            if (!trimmed.isEmpty()) entries.add(trimmed);
        }
        return entries;
    }

    /**
     * @param slot A slot of the page.
     * @return Its x.
     */
    public int slotX(int slot) {
        return this.settings.x() + (slot % this.columns) * (this.slotWidth + this.gap);
    }

    /**
     * @param slot A slot of the page.
     * @return Its y.
     */
    public int slotY(int slot) {
        return this.settings.y() + (slot / this.columns) * (this.slotHeight + this.gap);
    }

    /**
     * @return The number of rows of a page.
     */
    public int rows() {
        return (this.perPage + this.columns - 1) / this.columns;
    }

    /**
     * @param slot A slot of the page.
     * @return The template placed in the slot.
     */
    public @NotNull CanvasElement placed(int slot) {
        return this.template.placed(this.slotX(slot), this.slotY(slot), this.slotWidth, this.slotHeight);
    }

    /**
     * @param count The number of entries.
     * @return The number of pages, at least 1.
     */
    public int pages(int count) {
        return Math.max(1, (count + this.perPage - 1) / this.perPage);
    }

    private @NotNull String query(@NotNull CanvasRenderContext context) {
        return this.filter == null ? "" : context.resolve(this.filter).trim().toLowerCase(Locale.ROOT);
    }

    private @NotNull CanvasRenderContext entryContext(@NotNull CanvasRenderContext context, @NotNull String entry, int index) {
        return context.with(Map.of("entry", entry, "index", String.valueOf(index), "number", String.valueOf(index + 1)));
    }

    private @NotNull Optional<CanvasSource> findSource(@Nullable MenuPlugin plugin) {
        return CanvasSources.find(plugin, this.sourceKey);
    }

    private @NotNull List<ResolvedGlyph> entryIcons() {
        CanvasManager canvasManager = this.plugin == null ? null : this.plugin.getCanvasManager();
        if (canvasManager == null) return List.of();
        return this.findSource(this.plugin).map(found -> EntryIcons.resolve(found.icons(), canvasManager::resolveGlyph)).orElse(List.of());
    }

    private @NotNull Shown shown(@NotNull CanvasRenderContext context) {
        if (this.sourceKey == null) return this.shownEntries(context);
        return context.scope().cached(new CacheKey(this, context.scope().entry().orElse(null)), () -> this.shownSource(context));
    }

    private @NotNull Shown shownEntries(@NotNull CanvasRenderContext context) {
        List<String> all = this.entries(context);
        int pages = this.pages(all.size());
        int page = page(this.value(context), pages);
        List<Slot> slots = new ArrayList<>();
        for (int index = page * this.perPage; index < Math.min(all.size(), (page + 1) * this.perPage); index++) {
            slots.add(new Slot(index, all.get(index), null));
        }
        return new Shown(slots, page, pages);
    }

    private @NotNull Shown shownSource(@NotNull CanvasRenderContext context) {
        Optional<CanvasSource> found = this.findSource(context.plugin());
        if (found.isEmpty()) return new Shown(List.of(), 0, 1);
        CanvasSource canvasSource = found.get();
        String query = this.query(context);
        int requested = page(this.value(context), Integer.MAX_VALUE);
        try {
            return switch (canvasSource) {
                case CanvasPagedSource paged -> this.shownPaged(context, paged, query, requested);
                case CanvasListSource list -> this.shownList(context, list, query, requested);
                default -> new Shown(List.of(), 0, 1);
            };
        } catch (RuntimeException exception) {
            if (this.failureLogged.compareAndSet(false, true)) {
                Logger.error("The canvas source " + this.sourceKey.asString() + " of the list " + this.name() + " failed: the list shows no entry",
                        exception);
            }
            return new Shown(List.of(), 0, 1);
        }
    }

    private @NotNull Shown shownPaged(@NotNull CanvasRenderContext context, @NotNull CanvasPagedSource paged, @NotNull String query, int requested) {
        CanvasPage result = paged.page(this.listQuery(context, query, requested));
        int pages = this.pages(result.total());
        int page = Math.min(requested, pages - 1);
        if (page != requested) result = paged.page(this.listQuery(context, query, page));
        List<Slot> slots = new ArrayList<>();
        List<CanvasEntry> entries = result.entries();
        for (int slot = 0; slot < Math.min(entries.size(), this.perPage); slot++) {
            slots.add(new Slot(page * this.perPage + slot, null, entries.get(slot)));
        }
        return new Shown(slots, page, pages);
    }

    private @NotNull Shown shownList(@NotNull CanvasRenderContext context, @NotNull CanvasListSource list, @NotNull String query, int requested) {
        List<CanvasEntry> all = list.entries(this.listQuery(context, query, requested));
        List<CanvasEntry> kept = all;
        if (!query.isEmpty()) {
            kept = new ArrayList<>();
            for (int index = 0; index < all.size(); index++) {
                CanvasEntry entry = all.get(index);
                String searched = context.withEntry(this.name(), entry, index).resolve(this.filterOn).toLowerCase(Locale.ROOT);
                if (searched.contains(query)) kept.add(entry);
            }
        }
        int pages = this.pages(kept.size());
        int page = Math.min(requested, pages - 1);
        List<Slot> slots = new ArrayList<>();
        for (int index = page * this.perPage; index < Math.min(kept.size(), (page + 1) * this.perPage); index++) {
            slots.add(new Slot(index, null, kept.get(index)));
        }
        return new Shown(slots, page, pages);
    }

    private @NotNull CanvasListQuery listQuery(@NotNull CanvasRenderContext context, @NotNull String query, int page) {
        return new CanvasListQuery(context.player(), context.data(), context, query, page + 1, this.perPage);
    }

    private @NotNull CanvasRenderContext slotContext(@NotNull CanvasRenderContext context, @NotNull Slot slot) {
        if (slot.entry() != null) return context.withEntry(this.name(), slot.entry(), slot.index());
        return this.entryContext(context, slot.text(), slot.index());
    }

    @Override
    public void collectVariants(@NotNull CanvasVariants variants) {
        CanvasVariants slotVariants = this.sourceKey == null ? variants : new EntryIconVariants(variants, this::entryIcons);
        for (int slot = 0; slot < this.perPage; slot++) this.placed(slot).collectVariants(slotVariants);
        if (this.emptyText != null) variants.text(this.font, this.settings.y());
        this.collectNavigation(variants);
    }

    @Override
    public void render(@NotNull CanvasRenderContext context, @NotNull CanvasBuilder builder) {
        Shown shown = this.shown(context);
        CanvasRenderContext pageContext = pageContext(context, shown.page(), shown.pages());

        if (shown.slots().isEmpty() && this.emptyText != null) {
            builder.text(pageContext.format(this.emptyText, this.settings.escapePlaceholders()), this.font, this.settings.x(), this.settings.y());
        }
        for (int slot = 0; slot < shown.slots().size(); slot++) {
            this.placed(slot).render(this.slotContext(pageContext, shown.slots().get(slot)), builder);
        }
        this.renderNavigation(pageContext, builder, shown.page(), shown.pages());
    }

    @Override
    public boolean hasOverlay() {
        return this.template instanceof CanvasElement element && element.hasOverlay();
    }

    @Override
    public void renderOverlay(@NotNull CanvasRenderContext context, @NotNull CanvasBuilder builder) {
        Shown shown = this.shown(context);
        CanvasRenderContext pageContext = pageContext(context, shown.page(), shown.pages());
        for (int slot = 0; slot < shown.slots().size(); slot++) {
            this.placed(slot).renderOverlay(this.slotContext(pageContext, shown.slots().get(slot)), builder);
        }
    }

    @Override
    public @NotNull List<String> problems(int canvasWidth, int canvasHeight) {
        List<String> problems = new ArrayList<>(outside(this.slotX(this.columns - 1) + this.slotWidth, this.slotY(this.perPage - 1) + this.slotHeight,
                canvasWidth, canvasHeight, "the slots"));
        boolean clickable = this.template instanceof CanvasElement element && element.isClickable();
        if (clickable && this.rows() > 1 && this.slotHeight + this.gap < CLICK_ROW) {
            problems.add("its clickable slots are " + (this.slotHeight + this.gap) + " pixels apart: clients before 1.21.11 find a click by its line of "
                    + CLICK_ROW + " pixels and may click the wrong entry (slot-height + gap of " + CLICK_ROW + " or more)");
        }
        if (this.sourceKey != null) {
            Optional<CanvasSource> found = this.findSource(this.plugin);
            if (found.isEmpty()) {
                problems.add("its source " + this.sourceKey.asString() + " is not registered: the list shows no entry (register it in the plugin's onLoad)");
            } else if (found.get() instanceof CanvasPagedSource && !this.filterOn.equals("%entry%")) {
                problems.add("its source " + this.sourceKey.asString() + " gives pages and filters itself: filter-on is not used");
            }
        }
        return problems;
    }

    @Override
    public void serialize(@NotNull ConfigurationSection section) {
        this.settings.serialize(section, TYPE, "1");
        if (this.sourceKey != null) {
            section.createSection("entries").set("source", this.sourceKey.asString());
        } else if (this.source == null) {
            section.set("entries", this.entries);
        } else {
            section.set("entries", this.source);
            if (!this.separator.equals(",")) section.set("separator", this.separator);
        }
        section.set("per-page", this.perPage);
        if (this.columns != 1) section.set("columns", this.columns);
        if (this.filter != null) section.set("filter", this.filter);
        if (!this.filterOn.equals("%entry%")) section.set("filter-on", this.filterOn);
        section.set("slot-width", this.slotWidth);
        section.set("slot-height", this.slotHeight);
        if (this.gap != 0) section.set("gap", this.gap);
        if (this.template instanceof CanvasElement element) element.serialize(section.createSection("template"));
        if (this.emptyText != null) section.set("empty-text", this.emptyText);
        if (!this.font.equals("default")) section.set("font", this.font);
        this.navigation.serialize(section);
    }

    private record CacheKey(@NotNull ListWidget list, @Nullable CanvasEntry entry) {
    }

    private record Slot(int index, @Nullable String text, @Nullable CanvasEntry entry) {
    }

    private record Shown(@NotNull List<Slot> slots, int page, int pages) {
    }
}
