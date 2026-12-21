package fr.maxlego08.menu.hooks.phoenixpack;

import com.phoenixplugins.phoenixpack.api.PhoenixPackAPI;
import com.phoenixplugins.phoenixpack.api.events.ContentLoadEvent;
import com.phoenixplugins.phoenixpack.api.events.ContentReloadEvent;
import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.text.MetaUpdater;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.OptionalInt;

/**
 * Registers the {@code <phoenixpack:glyph_id>} tag (or {@code <phoenixpack:glyph_id:index>} for one cell of a glyph),
 * replaced by the glyph's character, and clears the text cache whenever PhoenixPack loads or reloads its content.
 */
public class PhoenixPackTagResolverLoader implements Listener {

    private static final TagResolver RESOLVER = TagResolver.resolver("phoenixpack", (arguments, context) -> {
        String id = arguments.popOr("A glyph id is required").value();
        OptionalInt index = arguments.hasNext() ? arguments.pop().asInt() : OptionalInt.empty();
        String character = PhoenixPackAPI.find()
                .flatMap(pack -> index.isPresent() ? pack.glyphs().character(id, index.getAsInt()) : pack.glyphs().character(id))
                .orElse("");
        return Tag.selfClosingInserting(Component.text(character));
    });

    private final MetaUpdater metaUpdater;
    private boolean registered = false;

    public PhoenixPackTagResolverLoader(MenuPlugin plugin, MetaUpdater metaUpdater) {
        this.metaUpdater = metaUpdater;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        PhoenixPackAPI.find().ifPresent(pack -> pack.whenLoaded(this::refresh));
    }

    @EventHandler
    public void onLoad(ContentLoadEvent event) {
        this.refresh();
    }

    @EventHandler
    public void onReload(ContentReloadEvent event) {
        this.refresh();
    }

    private synchronized void refresh() {
        this.metaUpdater.clearCache();
        if (!this.registered) {
            this.registered = true;
            this.metaUpdater.withTagResolver(RESOLVER);
            this.metaUpdater.buildMiniMessage();
        }
    }
}
