package fr.maxlego08.menu.requirement.actions;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.scheduler.MenuTask;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.maxlego08.menu.common.utils.ActionHelper;
import fr.maxlego08.menu.zcore.logger.Logger;
import fr.robie.minimessageflow.TextTemplate;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class ConsoleCommandAction extends ActionHelper {

    private final List<TextTemplate> commands;
    private final boolean stopOnFailure;

    public ConsoleCommandAction(List<String> commands) {
        this(commands, false);
    }

    public ConsoleCommandAction(List<String> commands, boolean stopOnFailure) {
        this.commands = TextService.texts(commands);
        this.stopOnFailure = stopOnFailure;
    }

    /**
     * @return true when a command that reports failure stops the remaining commands of this action.
     */
    public boolean isStopOnFailure() {
        return this.stopOnFailure;
    }

    @Override
    protected void execute(@NotNull MenuContext context) {
        Player player = context.player();
        Placeholders placeholders = context.placeholders();
        var scheduler = context.plugin().getScheduler();
        List<String> parsedCommands = render(this.commands, placeholders, player);

        Consumer<MenuTask> runnable = w -> this.dispatch(parsedCommands);

        if (context.plugin().isFolia()) {
            scheduler.runNextTick(runnable);
        } else {
            runnable.accept(null);
        }
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        map.put("type", "console-commands");
        map.put("commands", TextService.sources(this.commands));
        if (this.stopOnFailure) map.put("stop-on-failure", true);
    }

    private void dispatch(List<String> parsedCommands) {
        for (String command : parsedCommands) {
            boolean success;
            try {
                success = Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
            } catch (Exception exception) {
                Logger.info("The console command \"" + command + "\" threw: " + exception.getMessage(), Logger.LogType.ERROR);
                success = false;
            }

            if (!success && this.stopOnFailure) {
                Logger.info("The console command \"" + command + "\" reported a failure, the following commands of this action were not run (stop-on-failure).", Logger.LogType.WARNING);
                return;
            }
        }
    }
}
