package fr.maxlego08.menu.loader.deluxemenu;

import org.jetbrains.annotations.NotNull;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionResult;
import fr.maxlego08.menu.zcore.logger.Logger;
import org.jspecify.annotations.NonNull;

import java.util.Map;

/**
 * Stands for a DeluxeMenus action zMenu cannot run.
 * <p>
 * It stops the actions after it: a shop line such as {@code [takeexp] 10} followed by the reward
 * must not hand out the reward when the payment could not be taken. It cannot be serialized, so a
 * menu using it is reported instead of converted.
 */
public class UnsupportedDeluxeMenusAction extends Action {

    private final String line;

    public UnsupportedDeluxeMenusAction(String line) {
        this.line = line;
    }

    @Override
    protected void execute(@NotNull MenuContext context) {
        this.executeChain(context);
    }

    @Override
    public boolean canStop() {
        return true;
    }

    @Override
    protected ActionResult executeChain(@NotNull MenuContext context) {
        Logger.info("The DeluxeMenus action \"" + this.line + "\" is not supported by zMenu, the actions after it were not run.", Logger.LogType.WARNING);
        return ActionResult.STOP;
    }

    @Override
    protected void serializeProperties(@NonNull Map<String, Object> map) {
        throw new UnsupportedOperationException("The DeluxeMenus action \"" + this.line + "\" has no zMenu equivalent");
    }
}
