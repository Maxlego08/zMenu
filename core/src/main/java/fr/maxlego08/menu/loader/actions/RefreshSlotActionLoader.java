package fr.maxlego08.menu.loader.actions;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionLoader;
import fr.maxlego08.menu.api.annotation.AutoActionLoader;
import fr.maxlego08.menu.api.config.TypedMapAccessor;
import fr.maxlego08.menu.requirement.actions.RefreshSlotAction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.List;

@AutoActionLoader
public class RefreshSlotActionLoader extends ActionLoader {

    public RefreshSlotActionLoader() {
        super("refresh_slot", "refresh-slot");
    }

    @Override
    public @Nullable Action load(@NotNull String path, @NotNull TypedMapAccessor accessor, @NotNull File file) {
        List<Integer> slots = accessor.getIntList("slots");
        boolean isInPlayerInventory = accessor.getBoolean("in-player-inventory", false);
        return new RefreshSlotAction(slots, isInPlayerInventory);
    }
}
