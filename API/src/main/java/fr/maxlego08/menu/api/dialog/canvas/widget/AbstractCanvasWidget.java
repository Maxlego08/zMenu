package fr.maxlego08.menu.api.dialog.canvas.widget;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.dialog.DialogService;
import fr.maxlego08.menu.api.dialog.canvas.CanvasBuilder;
import fr.maxlego08.menu.api.dialog.canvas.CanvasManager;
import fr.maxlego08.menu.api.dialog.canvas.CanvasRenderContext;
import fr.maxlego08.menu.api.dialog.canvas.CanvasStateService;
import fr.maxlego08.menu.api.dialog.canvas.CanvasVariants;
import fr.maxlego08.menu.api.dialog.canvas.HAlign;
import fr.maxlego08.menu.api.dialog.canvas.ResolvedGlyph;
import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import fr.maxlego08.menu.api.text.Placeholders;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A canvas element with a state: a set of values, click areas that change the value, and visuals chosen by
 * the value. A click announces the change ({@link CanvasManager#change}: the event, then the change handlers of
 * the key), stores the new value in the canvas state, runs {@code on-change}, then opens the dialog again so the
 * change shows. A refused change only opens the dialog again.
 * <p>
 * Every image a widget can show is declared in {@link #collectVariants(CanvasVariants)}, since the pack is
 * generated before any player opens the dialog.
 * <p>
 * An addon reads the shared keys with {@link CanvasWidgetSettings#read}, its own keys with
 * {@link fr.maxlego08.menu.api.dialog.canvas.CanvasSections}, and registers its loader in
 * {@link fr.maxlego08.menu.api.registry.Registries#CANVAS_ELEMENT}:
 *
 * <pre>{@code
 * public CanvasElement load(MenuPlugin plugin, String name, ConfigurationSection section, String source) {
 *     CanvasSections.rejectUnknownKeys(section, CanvasWidgetSettings.keys("width"), name, source);
 *     return new QuantityWidget(CanvasWidgetSettings.read(plugin, name, section, source, "1"), section.getInt("width", 40));
 * }
 *
 * public void render(CanvasRenderContext context, CanvasBuilder builder) {
 *     int amount = Integer.parseInt(this.value(context));
 *     builder.text(this.text(context, "<white>%value%", String.valueOf(amount)), "default", this.settings.x(), this.settings.y());
 *     builder.area(this.settings.x(), this.settings.y(), this.width, 12, this.change(context, String.valueOf(amount + 1)), this.hover(context, this.value(context)));
 * }
 * }</pre>
 */
public abstract class AbstractCanvasWidget implements CanvasWidget {

    /**
     * The common settings.
     */
    protected final CanvasWidgetSettings settings;

    /**
     * Creates a widget.
     *
     * @param settings The common settings.
     */
    protected AbstractCanvasWidget(@NotNull CanvasWidgetSettings settings) {
        this.settings = settings;
    }

    @Override
    public @NotNull String name() {
        return this.settings.name();
    }

    @Override
    public @NotNull String key() {
        return this.settings.key();
    }

    @Override
    public @NotNull CanvasStateService.Keep keep() {
        return this.settings.keep();
    }

    /**
     * Returns the reference of a dialog in the canvas state.
     *
     * @param dialog A dialog.
     * @return The reference its canvas state is kept under.
     */
    protected static @NotNull String reference(@NotNull DialogInventory dialog) {
        return ZMenuKeys.inventoryReference(dialog, "dialogs");
    }

    private static @NotNull String dialogName(@NotNull CanvasRenderContext context, @NotNull DialogInventory dialog) {
        DialogService dialogs = context.plugin().getDialogManager();
        return dialogs == null ? dialog.getPlugin().getName() + ":" + reference(dialog) : dialogs.name(dialog);
    }

    @Override
    public boolean isClickable() {
        return true;
    }

    @Override
    public boolean isStatic() {
        return false;
    }

    /**
     * The smallest distance between two rows of click areas that clients before 1.21.11 can tell apart: they
     * find a click by its line of 9 pixels.
     */
    public static final int CLICK_ROW = 9;

    /**
     * Checks that a box stays inside the canvas.
     *
     * @param right       The right edge of the widget.
     * @param bottom      The bottom edge of the widget.
     * @param canvasWidth  The width of the canvas.
     * @param canvasHeight The height of the canvas.
     * @param what        What goes past, for the message.
     * @return The problems of a box going past the canvas.
     */
    protected static @NotNull List<String> outside(int right, int bottom, int canvasWidth, int canvasHeight, @NotNull String what) {
        List<String> problems = new ArrayList<>();
        if (right > canvasWidth) problems.add(what + " goes past the right edge of the canvas (to x " + right + ", the canvas is " + canvasWidth + " wide)");
        if (bottom > canvasHeight) problems.add(what + " goes past the bottom of the canvas (to y " + bottom + ", the canvas is " + canvasHeight + " high)");
        return problems;
    }

    /**
     * Returns the common settings.
     *
     * @return The common settings.
     */
    public @NotNull CanvasWidgetSettings settings() {
        return this.settings;
    }

    @Override
    public @NotNull String value(@NotNull CanvasRenderContext context) {
        DialogInventory dialog = context.dialog();
        if (dialog != null) {
            String stored = context.canvasManager().getStateService().get(context.player().getUniqueId(), reference(dialog), this.settings.key());
            if (stored != null) return stored;
        }
        return context.resolve(this.settings.defaultValue()).trim();
    }

    /**
     * Tests the {@code enabled} condition.
     *
     * @param context The player.
     * @return True if the widget takes clicks for the player.
     */
    protected boolean isEnabled(@NotNull CanvasRenderContext context) {
        return this.settings.enabled() == null || this.settings.enabled().test(context);
    }

    /**
     * Formats a text of the widget, with {@code %value%} replaced by a value.
     *
     * @param context The player.
     * @param text    The text as written.
     * @param value   The value.
     * @return The text.
     */
    protected @NotNull Component text(@NotNull CanvasRenderContext context, @NotNull String text, @NotNull String value) {
        return context.with(Map.of("value", value)).format(text, this.settings.escapePlaceholders());
    }

    /**
     * Renders the widget's tooltip.
     *
     * @param context The player.
     * @param value   The current value.
     * @return The tooltip, or null.
     */
    protected @Nullable Component hover(@NotNull CanvasRenderContext context, @NotNull String value) {
        if (this.settings.hover().isEmpty()) return null;
        List<Component> lines = new ArrayList<>(this.settings.hover().size());
        for (String line : this.settings.hover()) lines.add(this.text(context, line, value));
        return Component.join(JoinConfiguration.newlines(), lines);
    }

    /**
     * Renders the tooltip of a part.
     *
     * @param context The player.
     * @param value   The value, for {@code %value%}.
     * @param part    A clickable part.
     * @return The tooltip of the part when it has one, else the widget's.
     */
    protected @Nullable Component hover(@NotNull CanvasRenderContext context, @NotNull String value, @NotNull CanvasWidgetPart part) {
        return this.hover(context, value, part.hover());
    }

    /**
     * Renders tooltip lines.
     *
     * @param context The player.
     * @param value   The value, for {@code %value%}.
     * @param lines   Tooltip lines, empty for the widget's {@code hover}.
     * @return The tooltip, or null.
     */
    protected @Nullable Component hover(@NotNull CanvasRenderContext context, @NotNull String value, @NotNull List<String> lines) {
        if (lines.isEmpty()) return this.hover(context, value);
        List<Component> components = new ArrayList<>(lines.size());
        for (String line : lines) components.add(this.text(context, line, value));
        return Component.join(JoinConfiguration.newlines(), components);
    }

    /**
     * Draws the text of a part, where the part says or else where the widget puts it.
     *
     * @param context      The player.
     * @param builder      The canvas.
     * @param part         The part.
     * @param fallbackText The widget's text, or null.
     * @param value        The value, for {@code %value%}.
     * @param originX      What the part's x is relative to (the widget, or one of its options).
     * @param originY      What the part's y is relative to.
     * @param defaultX     The x the widget puts it at, relative to the origin.
     * @param defaultY     The y the widget puts it at, relative to the origin.
     * @param defaultWidth The width of its box, 0 to draw it as it is.
     * @param defaultAlign Its alignment in the box.
     * @param defaultFont  Its font.
     */
    protected void drawText(@NotNull CanvasRenderContext context, @NotNull CanvasBuilder builder, @NotNull CanvasWidgetPart part, @Nullable String fallbackText,
                            @NotNull String value, int originX, int originY, int defaultX, int defaultY, int defaultWidth, @NotNull HAlign defaultAlign,
                            @NotNull String defaultFont) {
        String text = part.text(fallbackText);
        if (text == null) return;
        int x = originX + part.x(defaultX);
        int y = originY + part.y(defaultY);
        int width = part.width(defaultWidth);
        Component component = this.text(context, text, value);
        if (width > 0) {
            builder.text(component, part.font(defaultFont), x, y, width, part.align(defaultAlign));
        } else {
            builder.text(component, part.font(defaultFont), x, y);
        }
    }

    /**
     * Declares the text of a part for the pack.
     *
     * @param variants     The collector.
     * @param part         The part.
     * @param fallbackText The widget's text, or null.
     * @param originY      What the part's y is relative to.
     * @param defaultY     The y the widget puts it at, relative to the origin.
     * @param defaultFont  Its font.
     */
    protected static void collectText(@NotNull CanvasVariants variants, @NotNull CanvasWidgetPart part, @Nullable String fallbackText, int originY, int defaultY,
                                      @NotNull String defaultFont) {
        collectTexts(variants, List.of(part), fallbackText, originY, defaultY, defaultFont);
    }

    /**
     * Declares the texts of several parts for the pack (the states of one text), each font and y once.
     *
     * @param variants     The collector.
     * @param parts        The parts.
     * @param fallbackText The widget's text, or null.
     * @param originY      What the parts' y is relative to.
     * @param defaultY     The y the widget puts them at, relative to the origin.
     * @param defaultFont  Their font.
     */
    protected static void collectTexts(@NotNull CanvasVariants variants, @NotNull List<CanvasWidgetPart> parts, @Nullable String fallbackText, int originY,
                                       int defaultY, @NotNull String defaultFont) {
        Set<String> declared = new HashSet<>();
        for (CanvasWidgetPart part : parts) {
            if (part.text(fallbackText) == null) continue;
            String font = part.font(defaultFont);
            int y = originY + part.y(defaultY);
            if (declared.add(font + "@" + y)) variants.text(font, y);
        }
    }

    /**
     * The click event that changes the value, or null when the widget is disabled for the player.
     *
     * @param context The player.
     * @param value   The value a click sets.
     * @return The click event, or null.
     */
    protected @Nullable ClickEvent change(@NotNull CanvasRenderContext context, @NotNull String value) {
        if (!this.isEnabled(context)) return null;
        Map<String, String> values = new LinkedHashMap<>();
        values.put(this.settings.key(), value);
        return this.update(context, values, value);
    }

    /**
     * The click event that sets several state keys at once, then opens the dialog again.
     *
     * @param context The player.
     * @param values  The keys to set, a null value removes the key.
     * @param changed The new value of the widget, which runs {@code on-change}, or null when the value does
     *                not change (the dropdown opening, for example).
     * @return The click event.
     */
    protected @NotNull ClickEvent update(@NotNull CanvasRenderContext context, @NotNull Map<String, String> values, @Nullable String changed) {
        String previous = this.value(context);
        Map<String, String> copy = new LinkedHashMap<>(values);
        return context.canvasManager().callback(context.player(), clicker -> this.apply(context, clicker, copy, previous, changed));
    }

    /**
     * Reads a value of the canvas state of the dialog.
     *
     * @param context The player.
     * @param key     A state key.
     * @return Its value, or null when it is not set.
     */
    protected @Nullable String stored(@NotNull CanvasRenderContext context, @NotNull String key) {
        DialogInventory dialog = context.dialog();
        return dialog == null ? null : context.canvasManager().getStateService().get(context.player().getUniqueId(), reference(dialog), key);
    }

    private void apply(@NotNull CanvasRenderContext context, @NotNull Player player, @NotNull Map<String, String> values, @NotNull String previous,
                       @Nullable String changed) {
        DialogInventory dialog = context.dialog();
        if (dialog == null) return;
        String name = dialogName(context, dialog);
        if (changed != null && !context.canvasManager().change(player, dialog, this.settings.name(), this.settings.key(), previous, changed)) {
            context.canvasManager().reopen(player, name);
            return;
        }
        CanvasStateService state = context.canvasManager().getStateService();
        values.forEach((key, value) -> {
            if (value == null) {
                state.remove(player.getUniqueId(), reference(dialog), key);
            } else {
                state.set(player.getUniqueId(), reference(dialog), key, value, this.settings.keep());
            }
        });

        if (changed != null) {
            Placeholders placeholders = context.placeholders().child();
            placeholders.registerRaw("value", changed);
            placeholders.registerRaw("previous", previous);
            for (Action action : this.settings.onChange()) action.preExecute(context.menuContext(player, placeholders));
        }

        context.canvasManager().reopen(player, name);
    }

    /**
     * The tallest click area, a hitbox glyph cell.
     */
    public static final int MAX_AREA_HEIGHT = 256;

    /**
     * Adds a click area over the whole canvas, in strips of {@link #MAX_AREA_HEIGHT} pixels. The client gives
     * a click to the last area with a click event under the cursor, so this area takes every click on the
     * elements drawn before it.
     *
     * @param builder The canvas.
     * @param click   What a click does: {@link #nothing(CanvasRenderContext)} to only stop the clicks.
     */
    protected static void coverCanvas(@NotNull CanvasBuilder builder, @NotNull ClickEvent click) {
        for (int top = 0; top < builder.height(); top += MAX_AREA_HEIGHT) {
            builder.area(0, top, builder.width(), Math.min(MAX_AREA_HEIGHT, builder.height() - top), click, null);
        }
    }

    /**
     * Creates a click event that does nothing.
     *
     * @param context The player.
     * @return A click event that does nothing, to stop clicks from reaching what is under an area.
     */
    protected static @NotNull ClickEvent nothing(@NotNull CanvasRenderContext context) {
        return context.canvasManager().callback(context.player(), player -> {
        });
    }

    /**
     * Declares the click areas of {@link #coverCanvas(CanvasBuilder, ClickEvent)}.
     *
     * @param variants The collector.
     */
    protected static void coverCanvas(@NotNull CanvasVariants variants) {
        int width = variants.canvasWidth();
        int height = variants.canvasHeight();
        if (width < 1 || height < 1) return;
        for (int top = 0; top < height; top += MAX_AREA_HEIGHT) variants.area(top, width, Math.min(MAX_AREA_HEIGHT, height - top));
    }

    /**
     * Draws a glyph when it exists.
     *
     * @param context   The player.
     * @param builder   The canvas.
     * @param reference The glyph reference.
     * @param x         Its x.
     * @param y         Its y.
     */
    protected void glyph(@NotNull CanvasRenderContext context, @NotNull CanvasBuilder builder, @Nullable String reference, int x, int y) {
        this.resolveGlyph(context, reference).ifPresent(glyph -> builder.glyph(glyph, x, y));
    }

    /**
     * Declares a glyph at a y for the pack, once per value of {@link CanvasWidgetSettings#textures()}, when it exists.
     *
     * @param variants  The collector.
     * @param reference The glyph reference, or null.
     * @param y         Its y.
     * @return The glyph with the default value, or null.
     */
    protected @Nullable ResolvedGlyph glyph(@NotNull CanvasVariants variants, @Nullable String reference, int y) {
        if (reference == null) return null;
        CanvasTextureValues textures = this.settings.textures();
        for (String expanded : textures.expand(reference)) {
            ResolvedGlyph glyph = variants.resolve(expanded);
            if (glyph != null) variants.glyph(glyph, y);
        }
        return this.resolveGlyph(variants, reference);
    }

    /**
     * Finds the glyph a player sees for a reference, with what the placeholder of
     * {@link CanvasWidgetSettings#textures()} gives.
     *
     * @param context   The player.
     * @param reference The glyph reference, or null.
     * @return The glyph, empty when the reference is null or unknown.
     */
    protected @NotNull Optional<ResolvedGlyph> resolveGlyph(@NotNull CanvasRenderContext context, @Nullable String reference) {
        String resolved = this.settings.textures().resolve(context, reference);
        return resolved == null ? Optional.empty() : context.canvasManager().resolveGlyph(resolved);
    }

    /**
     * Finds the glyph of a reference with the default value of {@link CanvasWidgetSettings#textures()}, to measure it
     * while the pack is generated.
     *
     * @param variants  The collector.
     * @param reference The glyph reference, or null.
     * @return The glyph, or null when the reference is null or unknown.
     */
    protected @Nullable ResolvedGlyph resolveGlyph(@NotNull CanvasVariants variants, @Nullable String reference) {
        String resolved = this.settings.textures().fallback(reference);
        return resolved == null ? null : variants.resolve(resolved);
    }
}
