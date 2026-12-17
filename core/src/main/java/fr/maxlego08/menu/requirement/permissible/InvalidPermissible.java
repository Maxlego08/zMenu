package fr.maxlego08.menu.requirement.permissible;

import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.requirement.Permissible;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Stands for a requirement that could not be loaded (an unknown type, a wrong value). It always denies, so that a
 * mistake in a file never lets a player through, and it serializes back to the section as written.
 */
public class InvalidPermissible extends Permissible {

    private final Map<String, Object> section;

    public InvalidPermissible(@NotNull Map<String, Object> section) {
        super(List.of(), List.of());
        this.section = new LinkedHashMap<>(section);
    }

    @Override
    public boolean hasPermission(@NotNull MenuContext context) {
        return false;
    }

    @Override
    public boolean isValid() {
        return true;
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.putAll(this.section);
    }
}
