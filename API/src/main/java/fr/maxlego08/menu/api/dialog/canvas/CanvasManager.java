package fr.maxlego08.menu.api.dialog.canvas;

import fr.maxlego08.menu.api.dialog.inventory.DialogInventory;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Draws dialog canvases: images, text and click areas placed at pixel positions inside a dialog
 * {@code plain_message} body, using fonts zMenu generates into a resource pack.
 * <p>
 * Glyph sources are registered in {@link fr.maxlego08.menu.api.registry.Registries#GLYPH_PROVIDER}, the
 * ways to deliver the pack in {@link fr.maxlego08.menu.api.registry.Registries#CANVAS_PACK_TARGET}, and
 * element types in {@link fr.maxlego08.menu.api.registry.Registries#CANVAS_ELEMENT}.
 */
public interface CanvasManager {

    /**
     * Resolves a glyph reference such as {@code nexo:menu_items}, {@code itemsadder:my_pack:coin} or
     * {@code zmenu:shop/button}. A reference without a provider is read as a zMenu texture.
     *
     * @param reference The reference.
     * @return The glyph, or an empty result if its provider is missing or does not know it.
     */
    @NotNull
    Optional<ResolvedGlyph> resolveGlyph(@NotNull String reference);

    /**
     * Starts a new canvas, drawn with the fonts of the last generated pack.
     *
     * @param width  The width in GUI pixels, from 1 to 1014.
     * @param height The height in GUI pixels.
     * @return The canvas.
     */
    @NotNull
    CanvasBuilder newCanvas(int width, int height);

    /**
     * Starts a new canvas for one player, so its click areas work with the player's client version.
     *
     * @param width  The width in GUI pixels, from 1 to 1014.
     * @param height The height in GUI pixels.
     * @param viewer The player the canvas is drawn for.
     * @return The canvas.
     */
    @NotNull
    CanvasBuilder newCanvas(int width, int height, @NotNull Player viewer);

    /**
     * Creates the click event of a canvas area. The action runs on the player's thread, only for the player
     * the canvas was drawn for, as many times as the player clicks, until the next {@link #resetClicks(Player)}
     * (the next dialog opened for the player) or until {@code dialog-canvas.click-lifetime-seconds} have passed.
     *
     * @param viewer The player the canvas is drawn for.
     * @param action What a click does.
     * @return The click event.
     */
    @NotNull
    ClickEvent callback(@NotNull Player viewer, @NotNull Consumer<Player> action);

    /**
     * Creates the click event of an element of a canvas, on the one click path: on a click,
     * {@link fr.maxlego08.menu.api.event.CanvasClickEvent}, then the click handlers of the element, then its actions,
     * then a redraw when they or a handler ask for one. Outside a dialog, only the actions run.
     *
     * @param context The context the element is drawn in, which gives the dialog and the list entry.
     * @param element The name of the element.
     * @param actions The element's own requirements and actions, run unless a handler cancelled the click; true draws
     *                the dialog again.
     * @return The click event.
     * @since 1.2.0.0
     */
    @NotNull
    ClickEvent click(@NotNull CanvasRenderContext context, @NotNull String element, @NotNull Predicate<Player> actions);

    /**
     * Returns whether a plugin handles the clicks of an element.
     *
     * @param context The context the element is drawn in.
     * @param element The name of the element.
     * @return True when a plugin registered a click handler for the element of this dialog.
     * @since 1.2.0.0
     */
    boolean hasClickHandlers(@NotNull CanvasRenderContext context, @NotNull String element);

    /**
     * Announces a change of a value of the canvas state, made by a widget or an action, before it is written:
     * {@link fr.maxlego08.menu.api.event.CanvasStateChangeEvent}, then the change handlers of the key. The value is
     * not written here.
     *
     * @param player   The player.
     * @param dialog   The dialog.
     * @param element  The widget making the change, or null for an action.
     * @param key      The key.
     * @param previous The value before the change, or null when it is not set.
     * @param value    The new value, or null to remove it.
     * @return True when the change may be written, false when a listener or a handler refused it.
     * @since 1.2.0.0
     */
    boolean change(@NotNull Player player, @NotNull DialogInventory dialog, @Nullable String element, @NotNull String key, @Nullable String previous,
                   @Nullable String value);

    /**
     * Forgets the click areas of the canvases drawn for a player before: their clicks stop working. Called
     * each time a dialog is opened for the player, before its canvases are drawn.
     *
     * @param viewer The player.
     */
    void resetClicks(@NotNull Player viewer);

    /**
     * Finds the loader of an element type.
     *
     * @param type The {@code type} of an element.
     * @return Its loader, or an empty result for an unknown type.
     */
    @NotNull
    Optional<CanvasElementLoader> getElementLoader(@NotNull String type);

    /**
     * Generates the resource pack again from the loaded dialogs, then hands it to the active target.
     * <p>
     * The pack is generated off the server thread: this returns at once, and canvases keep the previous pack
     * until the new one is ready. Calls made while a generation runs are merged into one more generation,
     * started when it ends, with the reason of the last call.
     *
     * @param reason Why the pack is generated, for the console.
     */
    void regenerate(@NotNull String reason);

    /**
     * Generates the resource pack again for a plugin that is building its own pack right now and imports
     * zMenu's files into it. Unlike {@link #regenerate(String)}, this never asks that plugin to rebuild,
     * and can be called from any thread.
     *
     * @param reason Why the pack is generated, for the console.
     * @return The files, or an empty result if the generation failed.
     */
    @NotNull
    Optional<GeneratedPack> generateForPackBuild(@NotNull String reason);

    /**
     * Returns the last generated resource pack.
     *
     * @return The files of the last generation, or an empty result before the first one.
     */
    @NotNull
    Optional<GeneratedPack> getGeneratedPack();

    /**
     * Returns the target the resource pack is delivered with.
     *
     * @return The target the pack is delivered with, or an empty result when the server owner adds it by
     * hand.
     */
    @NotNull
    Optional<CanvasPackTarget> getActiveTarget();

    /**
     * Tells whether a player is shown canvases or their fallback, following
     * {@code dialog-canvas.require-pack}: {@code auto} trusts the pack plugin unless a pack failed for the
     * player, {@code true} needs a pack reported as loaded, {@code false} always shows canvases. Bedrock
     * players never see canvases.
     *
     * @param player The player.
     * @return True if the canvas is shown to the player.
     */
    boolean canSeeCanvas(@NotNull Player player);

    /**
     * Gives the player a canvas being built is shown to. A dialog with a {@code target-player} is built for its
     * target, but its canvas is drawn for the player who sees it: with their resource pack, client version and
     * canvas state, which their clicks change.
     *
     * @param builtFor The player the dialog is built for.
     * @return The player the dialog is shown to, or {@code builtFor} outside of an opening.
     */
    default @NotNull Player viewer(@NotNull Player builtFor) {
        return builtFor;
    }

    /**
     * Returns the item model that draws a real item moved from the slot of its dialog item body, if the generated
     * pack holds it. The pack holds the real items the canvases declare with {@link CanvasVariants#realItem}.
     *
     * @param item The item model, such as {@code minecraft:stone}.
     * @param dx   The offset to the right, in GUI pixels.
     * @param dy   The offset upwards, in GUI pixels.
     * @return The item model to give the item of the body, or an empty result if the pack cannot draw it.
     * @since 1.2.0.0
     */
    default @NotNull Optional<Key> realItemModel(@NotNull Key item, int dx, int dy) {
        return Optional.empty();
    }

    /**
     * Returns the item model that draws a real item moved from the slot of its dialog item body with a size and
     * rotation, if the generated pack holds it ({@link CanvasVariants#realItem(Key, int, int, RealItemPose)}).
     *
     * @param item The item model, such as {@code minecraft:player_head}.
     * @param dx   The offset of its centre to the right, in GUI pixels.
     * @param dy   The offset of its centre upwards, in GUI pixels.
     * @param pose Its size and rotation.
     * @return The item model to give the item of the body, or an empty result if the pack cannot draw it.
     * @since 1.2.0.0
     */
    default @NotNull Optional<Key> realItemModel(@NotNull Key item, int dx, int dy, @NotNull RealItemPose pose) {
        return pose.isDefault() ? this.realItemModel(item, dx, dy) : Optional.empty();
    }

    /**
     * Returns whether a player's client can draw real items: they are moved by the {@code transformation} of their
     * item definition, which clients before 26.1 ignore. Other players see the glyphs of these elements instead.
     *
     * @param player The player.
     * @return True if real items are drawn for the player.
     * @since 1.2.0.0
     */
    default boolean drawsRealItems(@NotNull Player player) {
        return true;
    }

    /**
     * Reports what a player's client answered to a resource pack. Bukkit only reports packs sent while the
     * player is in the world: packs sent during the configuration phase, such as CraftEngine's or the one of
     * {@code server.properties}, are reported here by the packet hooks that can read them.
     *
     * @param player The player.
     * @param pack   The id of the pack the client answered for, or null when the client sent none.
     * @param loaded True if the pack loaded, false if it failed.
     */
    void reportResourcePack(@NotNull UUID player, @Nullable UUID pack, boolean loaded);

    /**
     * Reports that a resource pack was declined. Behind a proxy the refusal may not come from the client: Velocity
     * answers it when a proxy plugin such as NexoProxy does not send again a pack the client still has. The refusal
     * of a required pack, which disconnects a client, or of a player who already loaded a pack, which a client no
     * longer sends, therefore counts as a loaded pack.
     *
     * @param player   The player.
     * @param pack     The id of the declined pack, or null when the client sent none.
     * @param required True if the pack is known to be required.
     * @since 1.2.0.0
     */
    void declineResourcePack(@NotNull UUID player, @Nullable UUID pack, boolean required);

    /**
     * Forgets the answer of a player's client for a pack the server removes. The client answers nothing to a
     * removal, so without this a pack that failed would keep the player on the fallback after another pack
     * replaced it. The packet hooks call it for the removals they see.
     *
     * @param player The player.
     * @param pack   The id of the removed pack, or null when every pack is removed.
     * @since 1.2.0.0
     */
    void forgetResourcePack(@NotNull UUID player, @Nullable UUID pack);

    /**
     * The answer of a player's client, kept per pack so the order of the answers does not matter. When zMenu
     * sends its own pack, only the answer for that pack counts; otherwise zMenu cannot tell which pack holds
     * its files, so one declined or failed pack is enough to show the fallback, until the server removes that
     * pack ({@link #forgetResourcePack(UUID, UUID)}).
     *
     * @param player The player.
     * @return True if the packs were reported loaded, false if one was declined or failed, or an empty result
     * when nothing was reported.
     */
    @NotNull
    Optional<Boolean> getResourcePackStatus(@NotNull UUID player);

    /**
     * Bedrock players, through Geyser and Floodgate, cannot load a Java resource pack, so they always get
     * the fallback of a canvas.
     *
     * @param player The player.
     * @return True if the player plays on Bedrock Edition.
     */
    boolean isBedrockPlayer(@NotNull Player player);

    /**
     * The problems found in the canvases when the pack was last generated: missing glyphs, unknown fonts,
     * elements outside their canvas, fixed text that does not fit its box.
     *
     * @return The problems, by dialog file name, in the order of the dialogs.
     */
    @NotNull
    Map<String, List<String>> getProblems();

    /**
     * Returns the service holding the canvas state.
     *
     * @return The state of canvas widgets, kept in memory only.
     */
    @NotNull
    CanvasStateService getStateService();

    /**
     * Opens a dialog again to show a change made by a click on its canvas, keeping the widget values that last
     * until the dialog is opened from outside.
     *
     * @param player The player.
     * @param dialog The dialog file name, or {@code <plugin>:<file name>}.
     */
    void reopen(@NotNull Player player, @NotNull String dialog);

    /**
     * Reads a condition written like the {@code visible} key of a canvas element: a value that gives
     * {@code true}, {@code yes} or {@code 1}, or a comparison ({@code ==}, {@code !=}, {@code >=}, {@code <=},
     * {@code >}, {@code <}, {@code has}, {@code !has}, {@code contains}, {@code !contains}).
     *
     * @param raw The condition as written.
     * @return The condition.
     */
    @NotNull
    CanvasCondition condition(@NotNull String raw);

    /**
     * Returns the folder of the resource pack sources.
     *
     * @return The {@code resource-pack} folder of zMenu, holding the source textures and fonts.
     */
    @NotNull
    Path getResourcePackFolder();
}
