package fr.maxlego08.menu.api.resolvable.bukkit;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableInt;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The block location a lodestone compass points to; resolves to null when a coordinate does not resolve or the world is
 * not loaded.
 */
public final class ResolvableLodestoneLocation implements Resolvable<Location> {

    private final @Nullable ResolvableInt x;
    private final @Nullable ResolvableInt y;
    private final @Nullable ResolvableInt z;
    private final @NotNull Resolvable<String> world;

    /**
     * Creates a location.
     *
     * @param x     the block x
     * @param y     the block y
     * @param z     the block z
     * @param world the world name
     */
    public ResolvableLodestoneLocation(
            @Nullable ResolvableInt x,
            @Nullable ResolvableInt y,
            @Nullable ResolvableInt z,
            @NotNull Resolvable<String> world
    ) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.world = world;
    }

    @Override
    public @Nullable Location resolve(@NotNull BuildContext context) {
        Integer xVal = this.x != null ? this.x.resolve(context) : null;
        Integer yVal = this.y != null ? this.y.resolve(context) : null;
        Integer zVal = this.z != null ? this.z.resolve(context) : null;
        if (xVal == null || yVal == null || zVal == null) return null;

        String worldName = this.world.resolve(context);
        if (worldName == null) return null;

        World world = Bukkit.getWorld(worldName);
        if (world == null) return null;

        return new Location(world, xVal, yVal, zVal);
    }

    @Override
    public @NotNull Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("pos", Resolvable.serializeList(Arrays.asList(this.x, this.y, this.z)));
        map.put("dimension", this.world.serialize());
        return map;
    }
}
