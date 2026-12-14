package fr.maxlego08.menu.api.dialog.button.body;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.dialog.DialogRenderContext;
import fr.maxlego08.menu.api.dialog.canvas.*;
import fr.maxlego08.menu.api.dialog.DialogBodyType;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.text.Placeholders;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;


import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * A dialog body drawing images and text at pixel positions, type {@code dialog-canvas}.
 * <p>
 * Its {@code width} and {@code height} may be placeholders: neither changes the resource pack, they only
 * set the width of the body and its number of lines. Players who cannot see the canvas, because they have
 * not loaded a resource pack, get the {@code fallback} lines as a plain message instead.
 * <p>
 * A canvas whose size and elements are all {@linkplain CanvasElement#isStatic() static} is drawn once and
 * reused for every player until the resource pack is generated again.
 */
public class DialogCanvasBody extends VanillaDialogBody {

    /**
     * The height of a text line of the canvas body, in GUI pixels.
     */
    public static final int LINE_HEIGHT = 9;
    /**
     * The padding of the client's text widget around a {@code plain_message} body, in GUI pixels: the canvas
     * starts this far below the top of its body, which is as much taller than its lines.
     */
    public static final int TEXT_PADDING = 4;
    /**
     * The space the client leaves between two bodies of a dialog, in GUI pixels.
     */
    public static final int BODY_SPACING = 10;
    /**
     * The size of a real item and of its item body, in GUI pixels.
     */
    public static final int ITEM_SIZE = 16;

    private final CanvasValue<Integer> canvasWidth;
    private final CanvasValue<Integer> canvasHeight;
    private final List<CanvasElement> elements;
    private final boolean[] overlays;
    private final List<String> fallback;
    private final boolean isStatic;
    private final Map<Set<String>, Rendered> rendered = new ConcurrentHashMap<>();
    private volatile Lines lines;
    private final List<RealItem> realItems;

    /**
     * Creates a canvas body.
     *
     * @param canvasWidth  the width of the canvas, in pixels, fixed or a placeholder
     * @param canvasHeight the height of the canvas, in pixels, fixed or a placeholder
     * @param elements     the elements, in drawing order
     * @param fallback     the lines shown instead to players who cannot see the canvas
     */
    public DialogCanvasBody(@NotNull CanvasValue<Integer> canvasWidth, @NotNull CanvasValue<Integer> canvasHeight, @NotNull List<CanvasElement> elements, @NotNull List<String> fallback) {
        super(DialogBodyType.PLAIN_MESSAGE, canvasWidth.fixedOrFallback());
        this.canvasWidth = canvasWidth;
        this.canvasHeight = canvasHeight;
        this.elements = List.copyOf(elements);
        this.overlays = new boolean[this.elements.size()];
        for (int index = 0; index < this.overlays.length; index++) this.overlays[index] = this.elements.get(index).hasOverlay();
        this.fallback = List.copyOf(fallback);
        this.isStatic = !canvasWidth.isPlaceholder() && !canvasHeight.isPlaceholder() && this.elements.stream().allMatch(CanvasElement::isStatic);
        this.realItems = this.realItems();
    }

    /**
     * Places the real items: each gets an item body after the canvas, in the order of the elements, and is moved
     * from that body's slot onto its place. The canvas body is centred, and as high as its text lines plus the
     * text padding above and below them; its lines end one pixel past its width. A canvas whose size is a placeholder has no real items.
     *
     * @return The real items, with their offsets.
     */
    private @NotNull List<RealItem> realItems() {
        Integer width = this.canvasWidth.fixed();
        Integer height = this.canvasHeight.fixed();
        if (width == null || height == null) return List.of();
        int lines = (height + LINE_HEIGHT - 1) / LINE_HEIGHT;
        int lineEnd = width + 1;
        List<RealItem> items = new ArrayList<>();
        for (CanvasElement element : this.elements) {
            if (!(element instanceof RealItemElement real)) continue;
            if (!real.isRealItem()) continue;
            int slotTop = lines * LINE_HEIGHT + TEXT_PADDING + BODY_SPACING + items.size() * (ITEM_SIZE + BODY_SPACING);
            int grow = (real.realItemPose().size() - ITEM_SIZE) / 2;
            int dx = real.realItemX() + ITEM_SIZE / 2 - lineEnd / 2 + grow;
            int dy = slotTop - real.realItemY() - grow;
            items.add(new RealItem(element.name(), real, dx, dy));
        }
        return List.copyOf(items);
    }

    /**
     * Returns the real items of this canvas.
     *
     * @return The elements drawn as real items, with the offset of each from the slot of its item body.
     */
    public @NotNull List<RealItem> getRealItems() {
        return this.realItems;
    }

    /**
     * An element drawn as a real item.
     *
     * @param name    The name of the element.
     * @param element The element.
     * @param dx      The offset from the slot of its item body to the right, in GUI pixels.
     * @param dy      The offset upwards.
     */
    public record RealItem(@NotNull String name, @NotNull RealItemElement element, int dx, int dy) {

        /**
         * @return The item model drawn, or null when it is not known yet.
         */
        public @Nullable Key model() {
            return this.element.realItemModel();
        }

        /**
         * @return Its size and rotation.
         */
        public @NotNull RealItemPose pose() {
            return this.element.realItemPose();
        }
    }

    /**
     * Returns the elements of the canvas.
     *
     * @return The elements, in drawing order.
     */
    public @NotNull List<CanvasElement> getElements() {
        return this.elements;
    }

    /**
     * Returns whether an element of this canvas reacts to clicks.
     *
     * @return True if an element of this canvas reacts to clicks.
     */
    public boolean hasClickableElements() {
        return this.elements.stream().anyMatch(CanvasElement::isClickable);
    }

    /**
     * Returns the width of the canvas.
     *
     * @return the width, in pixels, fixed or a placeholder
     */
    public @NotNull CanvasValue<Integer> getCanvasWidth() {
        return this.canvasWidth;
    }

    /**
     * Returns the height of the canvas.
     *
     * @return the height, in pixels, fixed or a placeholder
     */
    public @NotNull CanvasValue<Integer> getCanvasHeight() {
        return this.canvasHeight;
    }

    @Override
    public DialogBody build(@NotNull DialogRenderContext<DialogBody, DialogInventory, MetaUpdater, MenuPlugin> context) {
        return this.render(context, null);
    }

    /**
     * Gives the canvas body, then the item body of each real item.
     */
    @Override
    public void buildAll(@NotNull DialogRenderContext<DialogBody, DialogInventory, MetaUpdater, MenuPlugin> context, @NotNull Consumer<? super DialogBody> output) {
        if (this.realItems.isEmpty()) {
            super.buildAll(context, output);
            return;
        }
        List<DialogBody> items = new ArrayList<>(this.realItems.size());
        DialogBody body = this.render(context, items);
        if (body != null) output.accept(body);
        items.forEach(output);
    }

    private DialogBody render(@NotNull DialogRenderContext<DialogBody, DialogInventory, MetaUpdater, MenuPlugin> context, @Nullable List<DialogBody> items) {
        MenuPlugin plugin = context.getPlugin();
        CanvasManager canvasManager = plugin.getCanvasManager();
        Player player = canvasManager == null ? context.getPlayer() : canvasManager.viewer(context.getPlayer());
        if (canvasManager == null || !canvasManager.canSeeCanvas(player)) {
            return this.buildFallback(context);
        }

        GeneratedPack pack = canvasManager.getGeneratedPack().orElse(null);
        CanvasRenderContext renderContext = new CanvasRenderContext(plugin, canvasManager, player, plugin.getInventoryManager().detachedView(), context.getMetaUpdater(), context.getPlaceholders(), context.getInventory());
        Set<String> drawn = this.drawnRealItems(canvasManager, player);
        if (items != null && !drawn.isEmpty()) this.addRealItems(renderContext, drawn, items);
        renderContext.scope().cached(RealItemElement.class, () -> drawn);

        Rendered rendered = this.rendered.get(drawn);
        if (this.isStatic && pack != null && rendered != null && rendered.pack() == pack) return rendered.body();

        CanvasBuilder builder = canvasManager.newCanvas(this.canvasWidth.resolve(renderContext), this.canvasHeight.resolve(renderContext), player);
        Lines lines = this.lines;
        boolean useLines = lines != null && pack != null && lines.pack() == pack && lines.base().length == this.elements.size();
        for (int index = 0; index < this.elements.size(); index++) {
            builder.line(useLines ? lines.base()[index] : 0);
            this.elements.get(index).render(renderContext, builder);
        }
        for (int index = 0; index < this.elements.size(); index++) {
            if (!this.overlays[index]) continue;
            builder.line(useLines ? lines.overlay()[index] : 0);
            this.elements.get(index).renderOverlay(renderContext, builder);
        }
        DialogBody body = DialogBody.plainMessage(builder.build(), builder.bodyWidth());
        if (this.isStatic && pack != null) this.rendered.put(drawn, new Rendered(pack, body));
        return body;
    }

    /**
     * @return The real items drawn for the player: none when its client cannot move them
     * ({@link CanvasManager#drawsRealItems(Player)}), else those the pack holds. A static canvas is kept for each
     * of these sets.
     */
    private @NotNull Set<String> drawnRealItems(@NotNull CanvasManager canvasManager, @NotNull Player player) {
        if (this.realItems.isEmpty() || !canvasManager.drawsRealItems(player)) return Set.of();
        Set<String> drawn = new HashSet<>();
        for (RealItem item : this.realItems) {
            Key model = item.model();
            if (model != null && canvasManager.realItemModel(model, item.dx(), item.dy(), item.pose()).isPresent()) drawn.add(item.name());
        }
        return Set.copyOf(drawn);
    }

    /**
     * Adds the item body of every real item, in order: an item the pack cannot draw or that is hidden for the
     * player gets an item body that draws nothing, so the bodies after it keep their place.
     */
    private void addRealItems(@NotNull CanvasRenderContext context, @NotNull Set<String> drawn, @NotNull List<DialogBody> items) {
        CanvasManager canvasManager = context.canvasManager();
        for (RealItem item : this.realItems) {
            ItemStack stack = drawn.contains(item.name()) ? item.element().realItemStack(context) : null;
            Key source = item.model();
            Key model = source == null || stack == null || stack.getType().isAir() ? null : canvasManager.realItemModel(source, item.dx(), item.dy(), item.pose()).orElse(null);
            if (model == null) {
                stack = new ItemStack(Material.PAPER);
                model = RealItemElement.EMPTY_ITEM_MODEL;
            } else {
                stack = stack.clone();
            }
            NamespacedKey key = new NamespacedKey(model.namespace(), model.value());
            stack.editMeta(meta -> meta.setItemModel(key));
            items.add(DialogBody.item(stack, null, false, false, ITEM_SIZE, ITEM_SIZE));
        }
    }

    /**
     * Returns whether this canvas is static.
     *
     * @return True if this canvas is drawn once and reused for every player, until the pack is generated again.
     */
    public boolean isStatic() {
        return this.isStatic;
    }

    private record Rendered(@NotNull GeneratedPack pack, @NotNull DialogBody body) {
    }

    private record Lines(@NotNull GeneratedPack pack, int @NotNull [] base, int @NotNull [] overlay) {
    }

    /**
     * Sets the text line of each element, as the pack was generated: the canvas puts each element on its
     * line before drawing it (see {@link CanvasBuilder#line(int)}). Until it is called, or for another pack,
     * every element is drawn on the first line.
     *
     * @param pack    The pack the lines were generated with.
     * @param base    The line of each element, in the order of the elements.
     * @param overlay The line of the overlay of each element.
     */
    public void useLines(@NotNull GeneratedPack pack, int @NotNull [] base, int @NotNull [] overlay) {
        this.lines = new Lines(pack, base.clone(), overlay.clone());
    }

    private DialogBody buildFallback(@NotNull DialogRenderContext<DialogBody, DialogInventory, MetaUpdater, MenuPlugin> context) {
        if (this.fallback.isEmpty()) return null;
        Placeholders placeholders = context.getPlaceholders();
        List<Component> lines = new ArrayList<>(this.fallback.size());
        for (String line : this.fallback) {
            lines.add(context.getMetaUpdater().render(line, placeholders, context.getPlayer()));
        }
        return DialogBody.plainMessage(Component.join(JoinConfiguration.newlines(), lines), Math.min(1024, this.canvasWidth.fixedOrFallback() + 10));
    }

    @Override
    protected void serializeProperties(@NotNull ConfigurationSection section) {
        section.set("type", "dialog-canvas");
        this.canvasWidth.serialize(section, "width");
        this.canvasHeight.serialize(section, "height");
        if (!this.fallback.isEmpty()) section.set("fallback", this.fallback);
        ConfigurationSection elementsSection = section.createSection("elements");
        for (CanvasElement element : this.elements) element.serialize(elementsSection.createSection(element.name()));
    }
}
