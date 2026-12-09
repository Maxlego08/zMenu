package fr.maxlego08.menu.api.menu.region;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.*;


/**
 * Represents a group of cuboids as a region, useful for area grouping, protection, or bulk operations.
 *
 * @param cuboids the cuboids of the region; a location is in the region when it is in any of them
 */
public record Region(List<Cuboid> cuboids) {
    /**
     * Creates an empty region, whose cuboids can be added with {@link #addCube(Cuboid)}.
     */
    public Region() {
        this(new ArrayList<>());
    }

    /**
     * Creates a region of fixed cuboids: {@link #addCube(Cuboid)} fails on it.
     *
     * @param cuboids the cuboids
     */
    public Region(Cuboid... cuboids) {
        this(Arrays.asList(cuboids));
    }

    /**
     * Adds a cuboid to the region.
     *
     * @param cube the cuboid
     * @throws UnsupportedOperationException when the list of cuboids is fixed-size
     */
    public void addCube(Cuboid cube) {
        this.cuboids.add(cube);
    }

    /**
     * Tells whether a block is in one of the cuboids.
     *
     * @param block the block
     * @return true when a cuboid contains the block
     */
    public boolean contains(Block block) {
        for (Cuboid cuboid : this.cuboids) {
            if (cuboid.contains(block)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the online players standing in the region.
     *
     * @return the players, each once
     */
    public Collection<Player> getPlayers() {
        Collection<Player> players = new LinkedHashSet<>();
        for (Cuboid cuboid : this.cuboids) {
            players.addAll(cuboid.getPlayers());
        }
        return new ArrayList<>(players);
    }

    /**
     * Returns the living entities standing in the region.
     *
     * @return the entities, each once
     */
    public Collection<LivingEntity> getEntities() {
        Collection<LivingEntity> entities = new LinkedHashSet<>();
        for (Cuboid cuboid : this.cuboids) {
            entities.addAll(cuboid.getEntities());
        }
        return new ArrayList<>(entities);
    }

    /**
     * Tells whether a location is in one of the cuboids.
     *
     * @param location the location
     * @return true when a cuboid contains the location
     */
    public boolean contains(Location location) {
        for (Cuboid cuboid : this.cuboids) {
            if (cuboid.contains(location)) {
                return true;
            }
        }
        return false;
    }
}
