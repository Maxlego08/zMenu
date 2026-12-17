package fr.maxlego08.menu.inventory.zinv;

import fr.maxlego08.menu.api.menu.type.AnvilMenu;
import fr.maxlego08.menu.api.requirement.Requirement;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ZAnvilMenu extends ZContainerMenu implements AnvilMenu {

    protected ZAnvilMenu(@NotNull ZContainerMenuBuilder builder) {
        super(builder);
    }

    @Override
    public void serialize(@NotNull ConfigurationSection section) {
        super.serialize(section);
        List<Requirement> renameRequirements = this.getRenameRequirements();
        if (renameRequirements.isEmpty()) return;
        ConfigurationSection requirementsSection = section.createSection("rename-requirements");
        for (int index = 0; index < renameRequirements.size(); index++) {
            renameRequirements.get(index).serialize(requirementsSection.createSection("requirement-" + (index + 1)));
        }
    }
}
