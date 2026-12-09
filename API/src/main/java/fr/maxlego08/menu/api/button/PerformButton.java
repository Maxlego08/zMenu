package fr.maxlego08.menu.api.button;

import fr.maxlego08.menu.api.MenuPlugin;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.api.scheduler.MenuScheduler;
import fr.maxlego08.menu.api.scheduler.MenuTask;
import fr.maxlego08.menu.api.text.Placeholders;
import fr.maxlego08.menu.api.text.TextService;
import fr.robie.minimessageflow.TextTemplate;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A button that runs commands on click, as the player or as the console, by click side and permission.
 */
public abstract class PerformButton extends SlotButton {

    private static final ComponentLogger LOGGER = ComponentLogger.logger("zMenu");

    private List<String> commands = new ArrayList<>();
    private List<String> leftCommands = new ArrayList<>();
    private List<String> rightCommands = new ArrayList<>();
    private List<String> consoleCommands = new ArrayList<>();
    private List<String> consoleRightCommands = new ArrayList<>();
    private List<String> consoleLeftCommands = new ArrayList<>();
    private List<String> consolePermissionCommands = new ArrayList<>();
    private String consolePermission;
    /**
     * Each command list compiled once, by list, compiled again when its lines change: read as text, values placed as
     * written.
     */
    private final transient Map<List<String>, CompiledCommands> compiledCommands = Collections.synchronizedMap(new IdentityHashMap<>());

    /**
     * Returns the commands the player runs on any click.
     *
     * @return the commands
     */
    @Contract(pure = true)
    @NotNull
    public List<String> getCommands() {
        return this.commands;
    }

    /**
     * Sets the commands the player runs on any click.
     *
     * @param commands the commands to set
     */
    public void setCommands(@NotNull List<String> commands) {
        this.compiledCommands.clear();
        this.commands = commands;
    }

    /**
     * Returns the commands the player runs on a left click.
     *
     * @return the left click commands
     */
    @Contract(pure = true)
    @NotNull
    public List<String> getLeftCommands() {
        return this.leftCommands;
    }

    /**
     * Sets the commands the player runs on a left click.
     *
     * @param leftCommands the left click commands to set
     */
    public void setLeftCommands(@NotNull List<String> leftCommands) {
        this.compiledCommands.clear();
        this.leftCommands = leftCommands;
    }

    /**
     * Returns the commands the player runs on a right click.
     *
     * @return the right click commands
     */
    @Contract(pure = true)
    @NotNull
    public List<String> getRightCommands() {
        return this.rightCommands;
    }

    /**
     * Sets the commands the player runs on a right click.
     *
     * @param rightCommands the right click commands to set
     */
    public void setRightCommands(@NotNull List<String> rightCommands) {
        this.compiledCommands.clear();
        this.rightCommands = rightCommands;
    }

    /**
     * Returns the commands the console runs on any click.
     *
     * @return the console commands
     */
    @Contract(pure = true)
    @NotNull
    public List<String> getConsoleCommands() {
        return this.consoleCommands;
    }

    /**
     * Sets the commands the console runs on any click.
     *
     * @param consoleCommands the consoleCommands to set
     */
    public void setConsoleCommands(@NotNull List<String> consoleCommands) {
        this.compiledCommands.clear();
        this.consoleCommands = consoleCommands;
    }

    /**
     * Returns the commands the console runs on click when the player has the console permission.
     *
     * @return the console permission commands
     */
    @Contract(pure = true)
    @NotNull
    public List<String> getConsolePermissionCommands() {
        return this.consolePermissionCommands;
    }

    /**
     * Sets the commands the console runs on click when the player has the console permission.
     *
     * @param consolePermissionCommands the consolePermissionCommands to set
     */
    public void setConsolePermissionCommands(@NotNull List<String> consolePermissionCommands) {
        this.compiledCommands.clear();
        this.consolePermissionCommands = consolePermissionCommands;
    }

    /**
     * Returns the permission required for the console permission commands.
     *
     * @return the permission, or null to run them for everyone
     */
    @Contract(pure = true)
    @Nullable
    public String getConsolePermission() {
        return this.consolePermission;
    }

    /**
     * Sets the permission required for the console permission commands.
     *
     * @param consolePermission the consolePermission to set
     */
    public void setConsolePermission(@Nullable String consolePermission) {
        this.consolePermission = consolePermission;
    }

    /**
     * Returns the commands the console runs on a right click.
     *
     * @return the console right click commands
     */
    @Contract(pure = true)
    @NotNull
    public List<String> getConsoleRightCommands() {
        return this.consoleRightCommands;
    }

    /**
     * Sets the commands the console runs on a right click.
     *
     * @param consoleRightCommands the consoleRightCommands to set
     */
    public void setConsoleRightCommands(@NotNull List<String> consoleRightCommands) {
        this.compiledCommands.clear();
        this.consoleRightCommands = consoleRightCommands;
    }

    /**
     * Returns the commands the console runs on a left click.
     *
     * @return the console left click commands
     */
    @Contract(pure = true)
    @NotNull
    public List<String> getConsoleLeftCommands() {
        return this.consoleLeftCommands;
    }

    /**
     * Sets the commands the console runs on a left click.
     *
     * @param consoleLeftCommands the consoleLeftCommands to set
     */
    public void setConsoleLeftCommands(@NotNull List<String> consoleLeftCommands) {
        this.compiledCommands.clear();
        this.consoleLeftCommands = consoleLeftCommands;
    }

    /**
     * Runs the commands matching a click: the right or left click lists by side, then the lists for any click, then
     * the console permission commands if the player has the console permission.
     *
     * @param plugin       the plugin whose scheduler runs the commands
     * @param type         the click type
     * @param placeholders the placeholders rendered into the commands
     * @param player       the player who clicked
     */
    @Contract(pure = true)
    public void execute(@NotNull MenuPlugin plugin, @NotNull ClickType type, @NotNull Placeholders placeholders, @NotNull Player player) {
        var scheduler = plugin.getScheduler();

        if (type.isRightClick()) {
            this.execute(plugin, player, this.rightCommands, scheduler, placeholders, player);
            this.execute(plugin, player, this.consoleRightCommands, scheduler, placeholders, Bukkit.getConsoleSender());
        }

        if (type.isLeftClick()) {
            this.execute(plugin, player, this.leftCommands, scheduler, placeholders, player);
            this.execute(plugin, player, this.consoleLeftCommands, scheduler, placeholders, Bukkit.getConsoleSender());
        }

        this.execute(plugin, player, this.commands, scheduler, placeholders, player);
        this.execute(plugin, player, this.consoleCommands, scheduler, placeholders, Bukkit.getConsoleSender());

        if (this.consolePermission == null || player.hasPermission(this.consolePermission)) {
            this.execute(plugin, player, this.consolePermissionCommands, scheduler, placeholders, Bukkit.getConsoleSender());
        }
    }

    /**
     * Executes a list of commands on behalf of the specified executor and player, using a scheduler to run the commands.
     *
     * @param plugin    the plugin
     * @param player    the Player for whom the commands are executed
     * @param strings   the list of commands to be executed
     * @param scheduler the MenuScheduler used to schedule the command executions
     * @param executor  the CommandSender executing the commands
     */
    @Contract(pure = true)
    private void execute(@NotNull MenuPlugin plugin, @NotNull Player player, @NotNull List<String> strings, @NotNull MenuScheduler scheduler, @NotNull Placeholders placeholders, @NotNull CommandSender executor) {
        if (strings.isEmpty()) {
            return;
        }
        CompiledCommands compiled = this.compiledCommands.get(strings);
        if (compiled == null || !compiled.sources().equals(strings)) {
            compiled = new CompiledCommands(new ArrayList<>(strings), TextService.texts(strings));
            this.compiledCommands.put(strings, compiled);
        }
        compiled.templates().forEach(template -> {
            String command = template.render(placeholders.values(), player);
            try {
                if (executor instanceof Player && Configuration.enablePlayerCommandInChat) {
                    player.chat("/" + command);
                } else {
                    Consumer<MenuTask> task = w -> Bukkit.dispatchCommand(executor, command);
                    if (executor instanceof Entity entity) {
                        scheduler.runAtEntity(entity, task);
                    } else {
                        scheduler.runNextTick(task);
                    }
                }
            } catch (Exception exception) {
                if (Configuration.enableDebug){
                    LOGGER.info("An error occurred while executing command: " + command);
                    LOGGER.error("An error occurred: " + exception.getMessage(), exception);
                }
            }
        });
    }

    /**
     * A command list compiled, with the lines it was compiled from: a list changed in place is compiled again.
     */
    private record CompiledCommands(@NotNull List<String> sources, @NotNull List<TextTemplate> templates) {
    }
}
