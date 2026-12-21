package fr.maxlego08.menu.api.menu.pattern;

import fr.maxlego08.menu.api.ZMenuKeys;
import fr.maxlego08.menu.api.action.Action;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.key.Keyed;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * A reusable list of actions, loaded from a file, that buttons and menus can refer to by name.
 */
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

    /**
     * Returns the name of the pattern.
     *
     * @return the name
     */
    @NotNull
    String name();

    /**
     * Returns the actions of the pattern.
     *
     * @return the actions
     */
    @NotNull
    List<Action> actions();

    /**
     * Returns the actions run instead when the requirement using the pattern is not met.
     *
     * @return the deny actions
     */
    @NotNull
    List<Action> denyActions();
}
