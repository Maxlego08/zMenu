package fr.maxlego08.menu.api.menu.type;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.menu.MenuAttribute;
import fr.maxlego08.menu.api.requirement.Requirement;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * An anvil menu, whose rename field the player types in.
 *
 * @since 1.2.0.0 (was {@code AnvilInventory})
 */
public interface AnvilMenu extends ContainerMenu {

    /**
     * The requirements run each time the player changes the text, the {@code rename-requirements} key.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    MenuAttribute<List<Requirement>> RENAME_REQUIREMENTS = (MenuAttribute) MenuAttribute.of(ZMenuKeys.key("rename_requirements"), List.class);

    /**
     * Returns the requirements of the {@code rename-requirements} key.
     *
     * @return the requirements run each time the player changes the text
     */
    default @NotNull List<Requirement> getRenameRequirements() {
        return this.attribute(RENAME_REQUIREMENTS).orElse(List.of());
    }
}
