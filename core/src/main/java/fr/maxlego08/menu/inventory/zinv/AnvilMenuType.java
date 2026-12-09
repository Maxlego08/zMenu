package fr.maxlego08.menu.inventory.zinv;

import fr.maxlego08.menu.api.config.load.LoadContext;
import fr.maxlego08.menu.api.exception.InventoryException;
import fr.maxlego08.menu.api.menu.type.AnvilMenu;
import fr.maxlego08.menu.api.menu.type.ContainerMenu;
import fr.maxlego08.menu.api.menu.type.MenuType;
import fr.maxlego08.menu.api.requirement.Requirement;
import net.kyori.adventure.key.Key;
import org.bukkit.event.inventory.InventoryType;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * {@code zmenu:anvil}: reads the {@code rename-requirements} run each time the player changes the text.
 */
public final class AnvilMenuType implements MenuType {

    @Override
    public @NotNull Key key() {
        return ZMenuType.defaultKey(InventoryType.ANVIL);
    }

    @Override
    public @NotNull InventoryType inventoryType() {
        return InventoryType.ANVIL;
    }

    @Override
    public void load(@NotNull LoadContext context, @NotNull ContainerMenu.Builder builder) throws InventoryException {
        if (!context.configuration().contains("rename-requirements")) return;
        List<Requirement> requirements = context.plugin().getButtonManager().loadRequirements(context.configuration(), "rename-requirements", context.file());
        builder.attribute(AnvilMenu.RENAME_REQUIREMENTS, List.copyOf(requirements));
    }
}
