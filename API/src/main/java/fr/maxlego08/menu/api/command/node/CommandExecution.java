package fr.maxlego08.menu.api.command.node;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.requirement.Requirement;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What a command node does when it runs: run {@code requirements} (each runs its success or deny actions, without stopping
 * the command), run {@code actions}, then open {@code inventory}.
 *
 * @param inventory    the inventory to open, or {@code null}
 * @param actions      the actions to run
 * @param requirements the requirements run first
 */
public record CommandExecution(@Nullable String inventory, @NotNull List<Action> actions, @NotNull List<Requirement> requirements) {

    /**
     * Creates an execution; the lists are copied.
     *
     * @param inventory    the inventory to open, or {@code null}
     * @param actions      the actions to run
     * @param requirements the requirements run first
     */
    public CommandExecution {
        actions = List.copyOf(actions);
        requirements = List.copyOf(requirements);
    }
}
