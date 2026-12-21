package fr.maxlego08.menu.inventory.zinv;

import fr.maxlego08.menu.api.menu.type.ChestMenu;
import org.jetbrains.annotations.NotNull;

public class ZChestMenu extends ZContainerMenu implements ChestMenu {

    protected ZChestMenu(@NotNull ZContainerMenuBuilder builder) {
        super(builder);
    }
}
