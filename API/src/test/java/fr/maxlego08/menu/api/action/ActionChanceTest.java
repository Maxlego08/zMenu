package fr.maxlego08.menu.api.action;

import fr.maxlego08.menu.api.menu.context.MenuContext;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ActionChanceTest {

    private static Action action() {
        return new Action() {
            @Override
            protected void execute(@NotNull MenuContext context) {
            }
        };
    }

    @Test
    public void anActionCreatedInCodeAlwaysRuns() {
        assertEquals(100f, action().getChance());
    }

    @Test
    public void aChanceSetIsKept() {
        Action action = action();
        action.setChance(25);
        assertEquals(25f, action.getChance());
    }
}
