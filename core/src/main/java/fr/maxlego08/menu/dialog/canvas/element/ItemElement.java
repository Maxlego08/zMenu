package fr.maxlego08.menu.dialog.canvas.element;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.dialog.button.body.DialogCanvasBody;
import fr.maxlego08.menu.api.dialog.canvas.CanvasBuilder;
import fr.maxlego08.menu.api.dialog.canvas.CanvasElement;
import fr.maxlego08.menu.api.dialog.canvas.CanvasLayoutable;
import fr.maxlego08.menu.api.dialog.canvas.CanvasRenderContext;
import fr.maxlego08.menu.api.dialog.canvas.CanvasVariants;
import fr.maxlego08.menu.api.dialog.canvas.GlyphCell;
import fr.maxlego08.menu.api.dialog.canvas.HAlign;
import fr.maxlego08.menu.api.dialog.canvas.RealItemElement;
import fr.maxlego08.menu.api.dialog.canvas.RealItemPose;
import fr.maxlego08.menu.api.dialog.canvas.ResolvedGlyph;
import fr.maxlego08.menu.api.dialog.canvas.source.CanvasEntry;
import fr.maxlego08.menu.api.item.MenuItem;
import fr.maxlego08.menu.api.requirement.Requirement;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.dialog.canvas.source.EntryIcons;
import fr.robie.minimessageflow.TextTemplate;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * An item: its icon, its amount, and its real tooltip on hover (name, lore, enchantments...), built with the
 * zMenu item format for each player.
 *
 * <pre>
 * sword:
 *   type: item
 *   x: 10
 *   y: 20
 *   item:                          # the zMenu item format, as in inventories
 *     material: DIAMOND_SWORD
 *     name: "&lt;aqua&gt;Sword of %player_name%"
 *     lore: ["&lt;gray&gt;Sharp"]
 *     # playerHead: "%player%"     # a PLAYER_HEAD gets this player's skin, as on a button
 *   glyph: minecraft:item/diamond_sword   # optional: minecraft-item:&lt;material&gt; by default
 *   height: 16                     # optional, the height of the icon; with render: item, the size of the real
 *                                  # item, from 8 to 64
 *   rotation: [0, 0, 0]            # optional, with render: item: the gui rotation it is drawn with (RealItemPose)
 *   show-amount: true              # optional, the amount at the bottom right when above 1
 *   render: glyph                  # optional, item: the client draws the real item (see below)
 *   actions: [ ... ]               # optional, like a button: click-requirement, refresh
 *   click: { ... }                 # optional, like a button, instead of actions: see {@link ClickValue}
 * </pre>
 * A canvas cannot draw an item model, so the icon is a glyph: by default {@code minecraft-item:<material>}, the
 * icon zMenu bakes from the item's model as the inventory draws it (or its flat texture, see
 * {@code dialog-canvas.item-icons}), any glyph otherwise (a Nexo or ItemsAdder glyph...). The tooltip is the
 * item's own.
 * <p>
 * In the template of a list fed by a source, {@code item: entry} draws the item of each entry. Its icon is, in
 * order: the entry's icon, the element's {@code glyph}, {@code minecraft-item:<material>}, {@code minecraft:item/<material>},
 * {@code minecraft:block/<material>}, then a barrier; the pack holds the icons the source declares. An entry
 * without an item draws nothing.
 * <p>
 * With {@code render: item} (or the canvas's {@code item-render: item}), the client draws the real item itself,
 * from an item body the canvas adds after its own body, moved onto the element by the generated pack (see
 * {@link RealItemElement}). The glyph is still drawn for players the pack cannot draw it for.
 */
public final class ItemElement implements CanvasElement, CanvasLayoutable, RealItemElement {

    /**
     * The value of {@code item} that draws the item of each entry of a list.
     */
    public static final String ENTRY = "entry";

    private static final int TEXT_HEIGHT = 8;
    private static final int ICON_SIZE = 16;

    private final String name;
    private final PositionValue x;
    private final PositionValue y;
    private final MenuItem item;
    private final PackValue glyph;
    private final Integer height;
    private final boolean showAmount;
    private final List<Action> actions;
    private final List<Requirement> clickRequirements;
    private final boolean refresh;
    private final ClickValue click;
    private final Supplier<Key> realModelSource;
    private volatile Key realModel;
    private final String playerHead;
    private final List<Integer> rotation;
    private final TextTemplate playerHeadTemplate;

    /**
     * @param item  The item, or null to draw the item of the list entry ({@code item: entry}).
     * @param glyph The icon, or null for an entry item without a {@code glyph}.
     */
    public ItemElement(@NotNull String name, @NotNull PositionValue x, @NotNull PositionValue y, @Nullable MenuItem item, @Nullable PackValue glyph,
                       @Nullable Integer height, boolean showAmount, @NotNull List<Action> actions, @NotNull List<Requirement> clickRequirements, boolean refresh,
                       @Nullable ClickValue click) {
        this(name, x, y, item, glyph, height, showAmount, actions, clickRequirements, refresh, click, (Supplier<Key>) null, null);
    }

    /**
     * @param realModel  The item model drawn as a real item, or null to draw the glyph. A real item needs an item
     *                   and a fixed position.
     * @param playerHead The {@code playerHead} of the item: the name of the player whose skin a head gets, with
     *                   placeholders, or null.
     */
    public ItemElement(@NotNull String name, @NotNull PositionValue x, @NotNull PositionValue y, @Nullable MenuItem item, @Nullable PackValue glyph,
                       @Nullable Integer height, boolean showAmount, @NotNull List<Action> actions, @NotNull List<Requirement> clickRequirements, boolean refresh,
                       @Nullable ClickValue click, @Nullable Key realModel, @Nullable String playerHead) {
        this(name, x, y, item, glyph, height, showAmount, actions, clickRequirements, refresh, click, realModel == null ? null : () -> realModel, playerHead);
    }

    /**
     * @param realModel  Gives the item model drawn as a real item, or null to draw the glyph. It is asked again
     *                   each time the pack is generated, and can give null while the model is not known (the item of
     *                   a plugin that has not loaded its items): the element then draws its glyph.
     * @param playerHead The {@code playerHead} of the item: the name of the player whose skin a head gets, with
     *                   placeholders, or null.
     */
    public ItemElement(@NotNull String name, @NotNull PositionValue x, @NotNull PositionValue y, @Nullable MenuItem item, @Nullable PackValue glyph,
                       @Nullable Integer height, boolean showAmount, @NotNull List<Action> actions, @NotNull List<Requirement> clickRequirements, boolean refresh,
                       @Nullable ClickValue click, @Nullable Supplier<Key> realModel, @Nullable String playerHead) {
        this(name, x, y, item, glyph, height, showAmount, actions, clickRequirements, refresh, click, realModel, playerHead, null);
    }

    /**
     * @param realModel  Gives the item model drawn as a real item, or null to draw the glyph.
     * @param playerHead The {@code playerHead} of the item, or null.
     * @param rotation   The gui rotation a real item is drawn with (x, y, z in degrees), or null for its model's.
     */
    public ItemElement(@NotNull String name, @NotNull PositionValue x, @NotNull PositionValue y, @Nullable MenuItem item, @Nullable PackValue glyph,
                       @Nullable Integer height, boolean showAmount, @NotNull List<Action> actions, @NotNull List<Requirement> clickRequirements, boolean refresh,
                       @Nullable ClickValue click, @Nullable Supplier<Key> realModel, @Nullable String playerHead, @Nullable List<Integer> rotation) {
        if (item != null && glyph == null) throw new IllegalArgumentException("an item element with an item needs a glyph");
        this.name = name;
        this.x = x;
        this.y = y;
        this.item = item;
        this.glyph = glyph;
        this.height = height;
        this.showAmount = showAmount;
        this.actions = List.copyOf(actions);
        this.clickRequirements = List.copyOf(clickRequirements);
        this.refresh = refresh;
        this.click = click;
        this.realModelSource = item == null || x.fixed() == null || y.fixed() == null ? null : realModel;
        this.realModel = this.realModelSource == null ? null : this.realModelSource.get();
        this.playerHead = item == null ? null : playerHead;
        this.playerHeadTemplate = this.playerHead == null ? null : TextService.get().flow().compileText(this.playerHead);
        this.rotation = rotation == null ? null : List.copyOf(rotation);
    }

    @Override
    public @NotNull RealItemPose realItemPose() {
        if (this.height == null && this.rotation == null) return RealItemPose.DEFAULT;
        return new RealItemPose(this.height == null ? DialogCanvasBody.ITEM_SIZE : this.height, this.rotation);
    }

    @Override
    public @Nullable Key realItemModel() {
        return this.realModel;
    }

    @Override
    public boolean isRealItem() {
        return this.realModelSource != null;
    }

    @Override
    public int realItemX() {
        return this.x.fixed() == null ? 0 : this.x.fixed();
    }

    @Override
    public int realItemY() {
        return this.y.fixed() == null ? 0 : this.y.fixed();
    }

    @Override
    public @Nullable ItemStack realItemStack(@NotNull CanvasRenderContext context) {
        return this.item == null ? null : this.build(context);
    }

    /**
     * Builds the item once per drawing of the canvas: the real item body and the canvas share it. Inside a list
     * entry the placeholders differ from entry to entry, so it is built each time.
     */
    private @Nullable ItemStack build(@NotNull CanvasRenderContext context) {
        if (context.scope().entry().isPresent()) return this.buildNow(context);
        return context.scope().cached(new BuiltStack(this), () -> Optional.ofNullable(this.buildNow(context))).orElse(null);
    }

    private @Nullable ItemStack buildNow(@NotNull CanvasRenderContext context) {
        ItemStack stack = this.item.build(context.player(), false, context.placeholders());
        if (this.playerHeadTemplate == null || stack == null) return stack;
        String name = this.playerHeadTemplate.render(context.placeholders().values(), context.player());
        return context.plugin().getItemStackService().applyPlayerHead(stack, name);
    }

    @Override
    public @NotNull String name() {
        return this.name;
    }

    /**
     * @return True when it draws the item of the list entry.
     */
    public boolean isEntryItem() {
        return this.item == null;
    }

    private @NotNull ResolvedGlyph scaled(@NotNull ResolvedGlyph glyph) {
        return this.height == null ? glyph : glyph.withHeight(this.height);
    }

    private @NotNull Optional<ResolvedGlyph> icon(@NotNull Function<String, Optional<ResolvedGlyph>> glyphs, @NotNull String reference) {
        return glyphs.apply(reference).map(this::scaled);
    }

    @Override
    public int preferredWidth(@NotNull Function<String, Optional<ResolvedGlyph>> glyphs) {
        if (this.glyph == null) return this.height == null ? ICON_SIZE : this.height;
        return this.icon(glyphs, this.glyph.fallback()).map(ItemElement::slotWidth).orElse(ICON_SIZE);
    }

    @Override
    public int preferredHeight(@NotNull Function<String, Optional<ResolvedGlyph>> glyphs) {
        if (this.glyph == null) return this.height == null ? ICON_SIZE : this.height;
        return this.icon(glyphs, this.glyph.fallback()).map(ResolvedGlyph::height).orElse(ICON_SIZE);
    }

    @Override
    public @NotNull CanvasElement placed(int x, int y, int width, int height) {
        return new ItemElement(this.name, PositionValue.of(x), PositionValue.of(y), this.item, this.glyph, this.height, this.showAmount, this.actions,
                this.clickRequirements, this.refresh, this.click, this.realModelSource, this.playerHead, this.rotation);
    }

    @Override
    public boolean isClickable() {
        return this.click != null || !this.actions.isEmpty() || !this.clickRequirements.isEmpty() || this.refresh;
    }

    @Override
    public void collectVariants(@NotNull CanvasVariants variants) {
        if (this.realModelSource != null) this.realModel = this.realModelSource.get();
        List<ResolvedGlyph> icons = new ArrayList<>();
        if (this.glyph != null) {
            for (String reference : this.glyph.values()) {
                ResolvedGlyph resolved = variants.resolve(reference);
                if (resolved != null) icons.add(this.scaled(resolved));
            }
        }
        List<ResolvedGlyph> entryIcons = new ArrayList<>();
        if (this.item == null) {
            for (ResolvedGlyph icon : variants.entryIcons()) entryIcons.add(this.scaled(icon));
        }
        for (int top : this.y.all()) {
            Set<Long> sizes = new LinkedHashSet<>();
            for (ResolvedGlyph icon : icons) {
                variants.glyph(icon, top);
                sizes.add(size(icon));
            }
            for (ResolvedGlyph icon : entryIcons) {
                variants.entryIcon(icon, top);
                sizes.add(size(icon));
            }
            for (long size : sizes) {
                int width = (int) (size >>> 32);
                int iconHeight = (int) size;
                if (this.showAmount) variants.text("default", top + Math.max(0, iconHeight - TEXT_HEIGHT));
                variants.area(top, width, iconHeight);
            }
        }
    }

    private static long size(@NotNull ResolvedGlyph icon) {
        return ((long) slotWidth(icon) << 32) | (icon.height() & 0xFFFFFFFFL);
    }

    /**
     * @return The width of the icon's whole texture, transparent columns included: the slot the amount is aligned
     * on, like in an inventory, whatever the item's shape.
     */
    static int slotWidth(@NotNull ResolvedGlyph icon) {
        int width = icon.visualWidth();
        for (List<GlyphCell> row : icon.rows()) {
            if (row.isEmpty()) continue;
            int[] offsets = icon.cellOffsets(row);
            GlyphCell last = row.getLast();
            width = Math.max(width, offsets[row.size() - 1] + (int) Math.round(last.cellWidth() * ((double) last.height() / last.cellHeight())));
        }
        return width;
    }

    @Override
    public void render(@NotNull CanvasRenderContext context, @NotNull CanvasBuilder builder) {
        int left = this.x.resolve(context);
        int top = this.y.resolve(context);
        ItemStack stack;
        Optional<ResolvedGlyph> icon;
        if (this.item == null) {
            CanvasEntry entry = context.scope().entry().orElse(null);
            stack = entry == null ? null : entry.item();
            if (stack == null) return;
            icon = this.entryIcon(context, builder, entry, stack, top);
        } else {
            icon = this.icon(context.canvasManager()::resolveGlyph, this.glyph.resolve(context));
            stack = null;
        }
        if (icon.isEmpty()) return;
        int width = slotWidth(icon.get());
        int height = icon.get().height();
        if (this.realModel == null || !RealItemElement.isDrawn(context, this.name)) builder.glyph(icon.get(), left, top);

        if (stack == null) stack = this.build(context);
        if (this.showAmount && stack != null && stack.getAmount() > 1) {
            builder.text(Component.text(stack.getAmount()), "default", left, top + Math.max(0, height - TEXT_HEIGHT), width, HAlign.RIGHT);
        }
        ClickEvent click;
        if (this.click != null) click = this.click.clickEvent(context);
        else click = this.isClickable() || context.hasClickHandlers(this.name) ? context.click(this.name, clicker -> this.click(context, clicker)) : null;
        builder.area(left, top, width, height, click, stack == null || stack.getType().isAir() ? null : stack);
    }

    private @NotNull Optional<ResolvedGlyph> entryIcon(@NotNull CanvasRenderContext context, @NotNull CanvasBuilder builder, @NotNull CanvasEntry entry,
                                                       @NotNull ItemStack stack, int top) {
        List<String> references = new ArrayList<>(4);
        if (entry.icon() != null) references.add(entry.icon());
        if (this.glyph != null) references.add(this.glyph.resolve(context));
        references.addAll(EntryIcons.references(stack));
        references.add(EntryIcons.DEFAULT_GLYPH);
        for (String reference : references) {
            Optional<ResolvedGlyph> icon = this.icon(context.canvasManager()::resolveGlyph, reference);
            if (icon.isPresent() && builder.hasGlyph(icon.get(), top)) return icon;
        }
        return Optional.empty();
    }

    private boolean click(@NotNull CanvasRenderContext context, @NotNull Player player) {
        Placeholders placeholders = context.placeholders();
        for (Requirement requirement : this.clickRequirements) {
            if (!requirement.execute(context.menuContext(player, placeholders))) return false;
        }
        for (Action action : this.actions) action.preExecute(context.menuContext(player, placeholders));
        return this.refresh;
    }

    private record BuiltStack(@NotNull ItemElement element) {
    }

    @Override
    public void serialize(@NotNull ConfigurationSection section) {
        section.set("type", "item");
        this.x.serialize(section, "x");
        this.y.serialize(section, "y");
        if (this.item == null) section.set("item", ENTRY);
        else this.item.serialize(section.createSection("item"));
        if (this.playerHead != null) section.set("item.playerHead", this.playerHead);
        if (this.glyph != null) this.glyph.serialize(section, "glyph");
        if (this.height != null) section.set("height", this.height);
        if (this.rotation != null) section.set("rotation", this.rotation);
        if (!this.showAmount) section.set("show-amount", false);
        if (!this.clickRequirements.isEmpty()) {
            ConfigurationSection requirements = section.createSection("click-requirement");
            for (int index = 0; index < this.clickRequirements.size(); index++) {
                this.clickRequirements.get(index).serialize(requirements.createSection(String.valueOf(index + 1)));
            }
        }
        if (!this.actions.isEmpty()) section.set("actions", this.actions.stream().map(Action::serialize).toList());
        if (this.refresh) section.set("refresh", true);
        if (this.realModelSource != null) section.set("render", "item");
        if (this.click != null) this.click.serialize(section);
    }
}
