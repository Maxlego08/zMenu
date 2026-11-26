package fr.maxlego08.menu.api.menu.pattern;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.action.Action;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public interface ActionPattern extends Keyed {

    /**
     * The key of this pattern in its registry, read from {@link #name()} like a name written in a menu file.
     *
     * @return the key
     */
    @Override
    default @NotNull Key key() {
        return ZMenuKeys.parse(this.name());
    }

    @NotNull
    String name();

    @NotNull
    List<Action> actions();

    @NotNull
    List<Action> denyActions();
}
