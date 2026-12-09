package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.paper.PaperResolvableMapDecorationEntry;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.MapDecorations;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sets the {@code map_decorations} data component: the icons drawn on a filled map.
 */
public class MapDecorationsComponent extends ItemComponent {
    private final Map<@NotNull String, PaperResolvableMapDecorationEntry> decorations;

    /**
     * Creates the component.
     *
     * @param decorations the decorations, by unique id
     */
    public MapDecorationsComponent(@NotNull Map<@NotNull String, PaperResolvableMapDecorationEntry> decorations){
        this.decorations = decorations;
    }
    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        Resolvable.applyResolvable(context, this.decorations, resolved -> itemStack.setData(DataComponentTypes.MAP_DECORATIONS, MapDecorations.mapDecorations(resolved)));
    }

    @Override
    public @Nullable Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        for (Map.Entry<String, PaperResolvableMapDecorationEntry> entry : this.decorations.entrySet()) {
            map.put(entry.getKey(), entry.getValue().serialize());
        }
        return map;
    }
}
