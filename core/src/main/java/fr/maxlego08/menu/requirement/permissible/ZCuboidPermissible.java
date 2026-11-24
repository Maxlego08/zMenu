package fr.maxlego08.menu.requirement.permissible;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.button.Button;
import fr.maxlego08.menu.api.menu.engine.InventoryEngine;
import fr.maxlego08.menu.api.requirement.type.CuboidPermissible;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.menu.region.Cuboid;
import fr.maxlego08.menu.api.menu.region.Region;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ZCuboidPermissible extends CuboidPermissible {

    private final Region region;

    public ZCuboidPermissible(List<Action> denyActions, List<Action> successActions, Region region) {
        super(denyActions, successActions);
        this.region = region;
    }

    @Override
    public Region getRegion() {
        return this.region;
    }

    @Override
    public boolean isValid() {
        return this.region != null;
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "cuboid");
        if (this.region == null || this.region.cuboids().isEmpty()) return;
        List<String> cuboids = new ArrayList<>(this.region.cuboids().size());
        for (Cuboid cuboid : this.region.cuboids()) {
            cuboids.add(cuboid.getWorldName() + "," + cuboid.getX1() + "," + cuboid.getY1() + "," + cuboid.getZ1()
                    + "," + cuboid.getX2() + "," + cuboid.getY2() + "," + cuboid.getZ2());
        }
        map.put("cuboids", cuboids);
    }

    @Override
    public boolean hasPermission(@NonNull Player player, Button button, @NonNull InventoryEngine inventoryEngine, @NonNull Placeholders placeholders) {
        return this.region.contains(player.getLocation());
    }
}
