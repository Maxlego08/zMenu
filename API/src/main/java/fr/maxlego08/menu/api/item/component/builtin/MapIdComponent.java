package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.MapId;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sets the {@code map_id} data component: the id of the map shown by a filled map.
 */
@SuppressWarnings("unused")
public class MapIdComponent extends ItemComponent {
    private final ResolvableInt mapId;

    /**
     * Creates the component with a fixed id.
     *
     * @param mapId the map id
     */
    public MapIdComponent(int mapId) {
        this.mapId = ResolvableInt.of(mapId);
    }

    /**
     * Creates the component.
     *
     * @param mapId the map id, resolved when the item is built
     */
    public MapIdComponent(ResolvableInt mapId) {
        this.mapId = mapId;
    }

    /**
     * Returns the map id.
     *
     * @return the map id
     */
    public ResolvableInt getMapId() {
        return this.mapId;
    }

    @Override
    public @Nullable Object serialize() {
        return this.mapId.serialize();
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        this.applyResolvable(context, id -> itemStack.setData(DataComponentTypes.MAP_ID, MapId.mapId(id)), this.mapId);
    }
}
