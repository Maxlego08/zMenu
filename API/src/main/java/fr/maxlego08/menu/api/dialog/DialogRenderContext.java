package fr.maxlego08.menu.api.dialog;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.menu.Menu;
import fr.maxlego08.menu.api.text.MetaUpdater;
import fr.maxlego08.menu.api.text.Placeholders;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What a dialog or a Bedrock form is built with for one player: the list its elements are added to, the menu, and how
 * texts are rendered.
 *
 * @param <T> the type of the built elements
 * @param <I> the type of the menu
 * @param <M> the type of the text updater
 * @param <P> the type of the plugin
 */
public class DialogRenderContext<T, I extends Menu, M extends MetaUpdater, P extends Plugin> implements BuildContext {
    private final List<T> content;
    private final Player player;
    private final I inventory;
    private final M metaUpdater;
    private final Placeholders placeholders;
    private final P plugin;

    /**
     * Creates a context.
     *
     * @param content      the list the built elements are added to
     * @param player       the player the dialog is built for
     * @param inventory    the menu being built
     * @param metaUpdater  renders the texts
     * @param placeholders the placeholders of the dialog
     * @param plugin       the plugin
     */
    public DialogRenderContext(List<T> content, Player player, I inventory, M metaUpdater, Placeholders placeholders, P plugin) {
        this.content = content;
        this.player = player;
        this.inventory = inventory;
        this.metaUpdater = metaUpdater;
        this.placeholders = placeholders;
        this.plugin = plugin;
    }

    /**
     * Returns the list the built elements are added to.
     *
     * @return the mutable list of elements
     */
    public List<T> getContent() {
        return this.content;
    }

    @Override
    public Player getPlayer() {
        return this.player;
    }

    /**
     * Returns the menu being built.
     *
     * @return the menu
     */
    public I getInventory() {
        return this.inventory;
    }

    /**
     * Returns what renders the texts.
     *
     * @return the text updater
     */
    public M getMetaUpdater() {
        return this.metaUpdater;
    }

    @Override
    public @NotNull Placeholders getPlaceholders() {
        return this.placeholders;
    }

    /**
     * A dialog or form is rendered once per player, so its values are never cached.
     */
    @Override
    public boolean isUseCache() {
        return false;
    }

    /**
     * A dialog or form is not built on an item.
     */
    @Override
    public @Nullable ItemStack getItemStack() {
        return null;
    }

    /**
     * Returns the plugin.
     *
     * @return the plugin
     */
    public P getPlugin() {
        return this.plugin;
    }
}
