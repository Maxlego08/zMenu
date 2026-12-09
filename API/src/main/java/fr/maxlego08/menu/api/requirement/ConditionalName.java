package fr.maxlego08.menu.api.requirement;

import fr.maxlego08.menu.api.menu.context.MenuContext;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A name shown in place of the default one when its requirements are met; the one with the highest priority wins.
 *
 * @param name         the name to show
 * @param permissibles the requirements the player must meet
 * @param priority     the priority, the highest wins among the names whose requirements are met
 */
public record ConditionalName(@NotNull String name,@NotNull List<Permissible> permissibles, int priority) {

    /**
     * Retrieves the name of the conditional name.
     *
     * <p>This name is used to display the name of the conditional name in the menu.</p>
     *
     * @return the name of the conditional name.
     */
    @Override
    @Contract(pure = true)
    @NotNull
    public String name() {
        return this.name;
    }

    /**
     * Retrieves a list of all permissibles associated with this conditional name.
     *
     * <p>This list is used to check if a player has permission to access a menu.
     * If the list is empty, the player will not be able to access the menu.</p>
     *
     * @return a list of all permissibles associated with this conditional name.
     */
    @Override
    @Contract(pure = true)
    @NotNull
    public List<Permissible> permissibles() {
        return this.permissibles;
    }

    /**
     * Retrieves the priority of this conditional name.
     *
     * <p>This priority is used to determine the order in which the conditional
     * name is evaluated or displayed in the menu.</p>
     *
     * @return the priority of this conditional name.
     */
    @Override
    @Contract(pure = true)
    public int priority() {
        return this.priority;
    }

    /**
     * Checks if the given player has permission to access the given menu.
     *
     * <p>This method is called whenever a player tries to access a menu that
     * has a conditional name. The method should return true if the player has
     * permission to access the menu, and false otherwise.</p>
     *
     * @param context where the name is resolved
     * @return true if the player has permission to access the menu, and false
     * otherwise.
     */
    public boolean hasPermission(@NotNull MenuContext context) {
        for (Permissible permissible : this.permissibles) {
            if (!permissible.hasPermission(context)) {
                return false;
            }
        }
        return true;
    }
}
