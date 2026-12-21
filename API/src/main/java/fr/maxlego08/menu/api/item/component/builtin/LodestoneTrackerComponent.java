package fr.maxlego08.menu.api.item.component.builtin;

import fr.maxlego08.menu.api.item.BuildContext;
import fr.maxlego08.menu.api.item.ItemComponent;
import fr.maxlego08.menu.api.resolvable.Resolvable;
import fr.maxlego08.menu.api.resolvable.bukkit.ResolvableLodestoneLocation;
import fr.maxlego08.menu.api.resolvable.lang.ResolvableBoolean;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.LodestoneTracker;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sets the {@code lodestone_tracker} data component: the location a compass points to.
 */
@SuppressWarnings("unused")
public class LodestoneTrackerComponent extends ItemComponent {
    private final @NotNull ResolvableBoolean lodestoneTracked;
    private final @Nullable ResolvableLodestoneLocation lodestoneLocation;

    /**
     * Creates the component.
     *
     * @param lodestoneTracked  whether the target is a lodestone, so the compass stops working when the lodestone is removed
     * @param lodestoneLocation the target location, or {@code null} for none (the compass spins)
     */
    public LodestoneTrackerComponent(@NotNull ResolvableBoolean lodestoneTracked, @Nullable ResolvableLodestoneLocation lodestoneLocation) {
        this.lodestoneTracked = lodestoneTracked;
        this.lodestoneLocation = lodestoneLocation;
    }

    /**
     * Returns whether the target is a tracked lodestone.
     *
     * @return the flag
     */
    public @NotNull ResolvableBoolean isLodestoneTracked() {
        return this.lodestoneTracked;
    }

    /**
     * Returns the target location.
     *
     * @return the location, or {@code null} for none
     */
    public @Nullable ResolvableLodestoneLocation getLodestoneLocation() {
        return this.lodestoneLocation;
    }

    @Override
    public @Nullable Object serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        if (!Boolean.TRUE.equals(this.lodestoneTracked.serialize())) map.put("tracked", this.lodestoneTracked.serialize());
        if (this.lodestoneLocation != null) map.put("target", this.lodestoneLocation.serialize());
        return map;
    }

    @Override
    public void apply(@NotNull BuildContext context, @NotNull ItemStack itemStack, @Nullable Player player) {
        LodestoneTracker.Builder lodestoneTracker = LodestoneTracker.lodestoneTracker();

        this.applyResolvable(context, lodestoneTracker::tracked, this.lodestoneTracked);
        Resolvable.applyResolvable(context, this.lodestoneLocation, lodestoneTracker::location);

        itemStack.setData(DataComponentTypes.LODESTONE_TRACKER, lodestoneTracker.build());
    }
}
