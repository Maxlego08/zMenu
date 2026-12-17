package fr.maxlego08.menu.api.action;

import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Represents an action that can be executed based on certain conditions.
 */
@SuppressWarnings("unused")
public abstract class Action {

    private final List<Action> denyChanceActions = new ArrayList<>();
    /**
     * The delay in ticks before the action is executed.
     * A value of 0 means no delay.
     */
    private int delay;
    /**
     * The chance, from 0 to 100, that the action runs; 100 (always) until set.
     */
    private float chance = 100;
    /**
     * Whether the action logs debug messages when it runs.
     */
    protected boolean debug = false;

    /**
     * The type of the action.
     */
    private String type;

    /**
     * Executes the action.
     *
     * @param context where it runs: the player, the menu and the view when there is one, the button, the placeholders
     */
    protected abstract void execute(@NotNull MenuContext context);

    /**
     * Runs the action, ignoring whether the ones after it should still run. Anything iterating a list of actions
     * should prefer {@link #runAll(List, MenuContext)} so that an action which failed a precondition can stop the rest
     * of the list.
     *
     * @param context where it runs
     */
    public void preExecute(@NotNull MenuContext context) {
        this.preExecuteChain(context);
    }

    /**
     * Runs the action and reports whether the actions after it should still run.
     *
     * <p>An action with a delay reports {@link ActionResult#CONTINUE}: it has not run yet when this returns. To keep a
     * delayed action that can fail ({@link #canStop()}) in front of the ones after it, run the list with
     * {@link #runAll(List, MenuContext)}.</p>
     *
     * @param context where it runs
     * @return Whether the remaining actions of the list should run.
     */
    public ActionResult preExecuteChain(@NotNull MenuContext context) {
        return this.preExecuteChain(context, 0);
    }

    private ActionResult preExecuteChain(MenuContext context, int elapsed) {
        Player player = context.player();
        context.placeholders().register("player", player.getName());
        if (this.chance < 100 && Math.random() > (this.chance / 100.0f)) {
            return runAll(this.denyChanceActions, context);
        }
        int wait = Math.max(0, this.delay - elapsed);
        if (wait == 0) return this.executeChain(context);

        context.plugin().getScheduler().runAtEntityLater(player, () -> this.executeChain(context), wait);
        return ActionResult.CONTINUE;
    }

    /**
     * Performs the action and reports whether the actions after it should still run.
     *
     * <p>The default simply runs {@link #execute} and lets the list carry on. Override this instead when the
     * action can fail in a way that must stop whatever follows it, and return true from {@link #canStop()}.</p>
     *
     * @param context where it runs
     * @return Whether the remaining actions of the list should run.
     */
    protected ActionResult executeChain(@NotNull MenuContext context) {
        this.execute(context);
        return ActionResult.CONTINUE;
    }

    /**
     * Tells whether the action can stop the actions after it ({@link #executeChain} may return
     * {@link ActionResult#STOP}). With a delay, such an action holds back the rest of its list in
     * {@link #runAll(List, MenuContext)} until it has run.
     *
     * @return false by default
     */
    public boolean canStop() {
        return false;
    }

    /**
     * Runs a list of actions in order, until one of them reports {@link ActionResult#STOP}.
     *
     * <p>A delayed action that {@link #canStop() can stop} the list holds back the actions after it: they run once it
     * has run, and only if it did not stop the list. Each of them still runs at its own delay counted from now, so the
     * timing of the list does not change. This returns before such a list has run, with
     * {@link ActionResult#CONTINUE}.</p>
     *
     * @param actions the actions
     * @param context where they run, shared by every action of the list
     * @return {@link ActionResult#STOP} when an action stopped the list
     */
    public static ActionResult runAll(@NotNull List<Action> actions, @NotNull MenuContext context) {
        return runAll(actions, context, action -> true, null);
    }

    /**
     * Runs the actions of a list that pass a filter, like {@link #runAll(List, MenuContext)}.
     *
     * @param actions the actions
     * @param context where they run, shared by every action of the list
     * @param filter  the actions to run; the others are skipped
     * @param onError called when an action throws, then the list goes on; null to let the exception through
     * @return {@link ActionResult#STOP} when an action stopped the list
     */
    public static ActionResult runAll(@NotNull List<Action> actions, @NotNull MenuContext context, @NotNull Predicate<Action> filter,
                                      @Nullable BiConsumer<Action, RuntimeException> onError) {
        return runFrom(actions, 0, 0, context, filter, onError);
    }

    private static ActionResult runFrom(List<Action> actions, int start, int elapsed, MenuContext context, Predicate<Action> filter,
                                        @Nullable BiConsumer<Action, RuntimeException> onError) {
        for (int index = start; index < actions.size(); index++) {
            Action action = actions.get(index);
            if (!filter.test(action)) continue;
            if (action.canStop() && action.delay > elapsed) {
                int next = index + 1;
                Player player = context.player();
                context.placeholders().register("player", player.getName());
                if (action.chance < 100 && Math.random() > (action.chance / 100.0f)) {
                    if (runAll(action.denyChanceActions, context) == ActionResult.STOP) return ActionResult.STOP;
                    continue;
                }
                context.plugin().getScheduler().runAtEntityLater(player, () -> {
                    if (!player.isOnline()) return;
                    if (run(action, () -> action.executeChain(context), onError) == ActionResult.CONTINUE) {
                        runFrom(actions, next, action.delay, context, filter, onError);
                    }
                }, action.delay - elapsed);
                return ActionResult.CONTINUE;
            }
            int now = elapsed;
            if (run(action, () -> action.preExecuteChain(context, now), onError) == ActionResult.STOP) return ActionResult.STOP;
        }
        return ActionResult.CONTINUE;
    }

    private static ActionResult run(Action action, Supplier<ActionResult> call, @Nullable BiConsumer<Action, RuntimeException> onError) {
        if (onError == null) return call.get();
        try {
            return call.get();
        } catch (RuntimeException exception) {
            onError.accept(action, exception);
            return ActionResult.CONTINUE;
        }
    }

    /**
     * Returns the delay before the action runs.
     *
     * @return the delay in ticks, 0 for none
     */
    @Contract(pure= true)
    public int getDelay() {
        return this.delay;
    }

    /**
     * Sets the delay before the action runs.
     *
     * @param delay the delay in ticks, 0 for none
     */
    public void setDelay(int delay) {
        this.delay = delay;
    }

    /**
     * Tells whether the action logs debug messages.
     *
     * @return true when debug is on
     */
    public boolean isDebug() {
        return this.debug;
    }

    /**
     * Turns the debug messages of the action on or off.
     *
     * @param debug true to log debug messages
     */
    public void setDebug(boolean debug) {
        this.debug = debug;
    }

    /**
     * Returns the chance that the action runs.
     *
     * @return the chance, from 0 to 100
     */
    @Contract(pure= true)
    public float getChance() {
        return this.chance;
    }

    /**
     * Sets the chance that the action runs. A value outside 0 to 100 throws when debug is enabled in the configuration,
     * otherwise it is replaced by 100.
     *
     * @param chance the chance, from 0 to 100
     */
    public void setChance(float chance) {
        if (chance < 0 || chance > 100) {
            if (Configuration.enableDebug) {
                throw new IllegalArgumentException("Chance must be between 0 and 100");
            }
            chance = 100;
        }
        this.chance = chance;
    }

    /**
     * Returns the list of deny chance actions associated with this action.
     *
     * @return The list of deny chance actions.
     */
    @Contract(pure= true)
    @NotNull
    public List<Action> getDenyChanceActions() {
        return this.denyChanceActions;
    }

    /**
     * Sets the list of deny chance actions associated with this action.
     *
     * @param denyChanceActions The list of deny chance actions.
     */
    public void setDenyChanceActions(@Nullable List<Action> denyChanceActions) {
        this.denyChanceActions.clear();
        if (denyChanceActions != null) {
            this.denyChanceActions.addAll(denyChanceActions);
        }
    }

    /**
     * Parses and flattens a list of commands by splitting each command by newline, replacing a
     * placeholder with the player's name, and returning a flattened list of processed commands.
     *
     * @param liste  The list of command strings to process and flatten.
     * @param player The player whose name will replace the "%player%" placeholder in the commands.
     * @return A list of commands that have been processed and flattened with placeholders replaced.
     */
    @NotNull
    protected List<String> parseAndFlattenCommands(@NotNull List<String> liste,@NotNull Player player) {
        List<String> commands = new ArrayList<>();
        final String playerName = player.getName();
        for (String cmd : liste) {
            String[] split = cmd.split("\n");
            for (String part : split) {
                commands.add(part.replace("%player%", playerName));
            }
        }
        return commands;
    }

    /**
     * Sets the type of the action, the name it is written with in the configuration.
     *
     * @param type the type
     */
    public void setType(@NotNull String type) {
        this.type = Objects.requireNonNull(type, "Type cannot be null");
    }

    /**
     * Returns the type of the action, the name it is written with in the configuration.
     *
     * @return the type
     */
    @NotNull
    public String getType() {
        return this.type;
    }

    /**
     * Writes this action in the zMenu format, as one entry of an actions list.
     * <p>
     * The fields shared by every action ({@code delay}, {@code chance}, {@code debug} and
     * {@code deny-chance-actions}) are written here; subclasses write their own fields in
     * {@link #serializeProperties}. Values equal to their default are left out.
     *
     * @return The action as a map, ready to be put in a YAML list.
     * @throws UnsupportedOperationException If this action type cannot be serialized.
     */
    @NotNull
    public Map<String, Object> serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        this.serializeProperties(map);
        if (this.delay != 0) map.put("delay", this.delay);
        if (this.chance < 100) map.put("chance", this.chance);
        if (this.debug) map.put("debug", true);
        if (!this.denyChanceActions.isEmpty()) {
            List<Map<String, Object>> denyChanceActions = new ArrayList<>();
            for (Action denyChanceAction : this.denyChanceActions) {
                denyChanceActions.add(denyChanceAction.serialize());
            }
            map.put("deny-chance-actions", denyChanceActions);
        }
        return map;
    }

    /**
     * Writes the fields specific to this action, starting with its {@code type} key.
     *
     * @param map The map to write into.
     * @throws UnsupportedOperationException If this action type cannot be serialized.
     */
    protected void serializeProperties(@NotNull Map<String, Object> map) {
        throw new UnsupportedOperationException("The action " + this.getClass().getName() + " cannot be serialized");
    }
}
