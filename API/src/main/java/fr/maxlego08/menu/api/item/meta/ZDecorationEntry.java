package fr.maxlego08.menu.api.item.meta;

import io.papermc.paper.datacomponent.item.MapDecorations;
import org.bukkit.map.MapCursor;

/**
 * A map decoration (icon) drawn on a filled map.
 *
 * @param type     the icon type
 * @param x        the x position in the world
 * @param z        the z position in the world
 * @param rotation the rotation, in degrees
 */
public record ZDecorationEntry(
    MapCursor.Type type,
    double x,
    double z,
    float rotation
) implements MapDecorations.DecorationEntry {
    @Override
    public MapCursor.Type type() {
        return this.type;
    }

    @Override
    public double x() {
        return this.x;
    }

    @Override
    public double z() {
        return this.z;
    }

    @Override
    public float rotation() {
        return this.rotation;
    }
}
