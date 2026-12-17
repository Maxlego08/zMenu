package fr.maxlego08.menu;

import fr.maxlego08.menu.api.action.Action;
import fr.maxlego08.menu.api.action.ActionResult;
import fr.maxlego08.menu.api.menu.context.MenuContext;
import fr.maxlego08.menu.api.menu.context.MenuTrigger;
import fr.maxlego08.menu.api.text.Placeholders;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A delayed action that can stop its list (withdraw, take_item) holds back the actions after it.
 */
class DelayedStopActionTest {

    private static ServerMock server;
    private static ZMenuPlugin plugin;

    @BeforeAll
    static void init() {
        server = MockBukkit.mock();
        server.addSimpleWorld("world");
        plugin = MockBukkit.load(ZMenuPlugin.class, true);
    }

    @AfterAll
    static void tearDown() {
        MockBukkit.unmock();
    }

    private static final class Recording extends Action {

        private final String name;
        private final List<String> log;
        private final ActionResult result;
        private final boolean canStop;

        private Recording(String name, List<String> log, int delay, ActionResult result, boolean canStop) {
            this.name = name;
            this.log = log;
            this.result = result;
            this.canStop = canStop;
            this.setDelay(delay);
        }

        @Override
        protected void execute(@NotNull MenuContext context) {
            this.log.add(this.name + "@" + server.getScheduler().getCurrentTick());
        }

        @Override
        protected ActionResult executeChain(@NotNull MenuContext context) {
            this.execute(context);
            return this.result;
        }

        @Override
        public boolean canStop() {
            return this.canStop;
        }
    }

    private static MenuContext context(PlayerMock player) {
        return MenuContext.builder(player, plugin).placeholders(new Placeholders()).trigger(MenuTrigger.CLICK).build();
    }

    @Test
    void aDelayedFailureStopsTheActionsAfterIt() {
        PlayerMock player = server.addPlayer();
        List<String> log = new ArrayList<>();
        long start = server.getScheduler().getCurrentTick();
        List<Action> actions = List.of(
                new Recording("pay", log, 10, ActionResult.STOP, true),
                new Recording("reward", log, 0, ActionResult.CONTINUE, false));

        Action.runAll(actions, context(player));
        server.getScheduler().performTicks(20);

        assertEquals(List.of("pay@" + (start + 10)), log);
    }

    @Test
    void aDelayedSuccessLetsTheRestRunAtTheirOwnTime() {
        PlayerMock player = server.addPlayer();
        List<String> log = new ArrayList<>();
        long start = server.getScheduler().getCurrentTick();
        List<Action> actions = List.of(
                new Recording("pay", log, 10, ActionResult.CONTINUE, true),
                new Recording("reward", log, 0, ActionResult.CONTINUE, false),
                new Recording("sound", log, 15, ActionResult.CONTINUE, false));

        Action.runAll(actions, context(player));
        server.getScheduler().performTicks(30);

        assertEquals(List.of("pay@" + (start + 10), "reward@" + (start + 10), "sound@" + (start + 15)), log);
    }

    @Test
    void aDelayedActionThatCannotStopKeepsTheOldTiming() {
        PlayerMock player = server.addPlayer();
        List<String> log = new ArrayList<>();
        long start = server.getScheduler().getCurrentTick();
        List<Action> actions = List.of(
                new Recording("message", log, 10, ActionResult.CONTINUE, false),
                new Recording("now", log, 0, ActionResult.CONTINUE, false));

        Action.runAll(actions, context(player));
        server.getScheduler().performTicks(20);

        assertEquals(List.of("now@" + start, "message@" + (start + 10)), log);
    }

    @Test
    void nothingRunsWhenThePlayerLeftBeforeTheDelayedAction() {
        PlayerMock player = server.addPlayer();
        List<String> log = new ArrayList<>();
        List<Action> actions = List.of(
                new Recording("pay", log, 10, ActionResult.CONTINUE, true),
                new Recording("reward", log, 0, ActionResult.CONTINUE, false));

        Action.runAll(actions, context(player));
        player.disconnect();
        server.getScheduler().performTicks(20);

        assertEquals(List.of(), log);
    }
}
