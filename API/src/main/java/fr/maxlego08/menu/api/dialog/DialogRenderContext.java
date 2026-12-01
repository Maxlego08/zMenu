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

public class DialogRenderContext<T, I extends Menu, M extends MetaUpdater, P extends Plugin> implements BuildContext {
    private final List<T> content;
    private final Player player;
    private final I inventory;
    private final M metaUpdater;
    private final Placeholders placeholders;
    private final P plugin;

    public DialogRenderContext(List<T> content, Player player, I inventory, M metaUpdater, Placeholders placeholders, P plugin) {
        this.content = content;
        this.player = player;
        this.inventory = inventory;
        this.metaUpdater = metaUpdater;
        this.placeholders = placeholders;
        this.plugin = plugin;
    }

    public List<T> getContent() {
        return this.content;
    }

    @Override
    public Player getPlayer() {
        return this.player;
    }

    public I getInventory() {
        return this.inventory;
    }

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

    public P getPlugin() {
        return this.plugin;
    }
}
