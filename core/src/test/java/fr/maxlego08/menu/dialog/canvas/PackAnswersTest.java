package fr.maxlego08.menu.dialog.canvas;

import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PackAnswersTest {

    private static final UUID PLAYER = UUID.randomUUID();
    private static final UUID FIRST = UUID.randomUUID();
    private static final UUID SECOND = UUID.randomUUID();

    private final PackAnswers answers = new PackAnswers();

    @Test
    void nothingReported() {
        assertEquals(Optional.empty(), this.answers.status(PLAYER));
        assertEquals(Optional.empty(), this.answers.status(PLAYER, FIRST));
    }

    @Test
    void oneFailedPackIsEnough() {
        this.answers.report(PLAYER, FIRST, false);
        this.answers.report(PLAYER, SECOND, true);
        assertEquals(Optional.of(false), this.answers.status(PLAYER));
        assertEquals(Optional.of(true), this.answers.status(PLAYER, SECOND));
    }

    @Test
    void aFailedPackNoLongerCountsOnceEveryPackIsRemoved() {
        this.answers.report(PLAYER, FIRST, false);
        this.answers.forget(PLAYER, null);
        assertEquals(Optional.empty(), this.answers.status(PLAYER));
        this.answers.report(PLAYER, SECOND, true);
        assertEquals(Optional.of(true), this.answers.status(PLAYER));
    }

    @Test
    void aFailedPackNoLongerCountsOnceItIsRemoved() {
        this.answers.report(PLAYER, FIRST, false);
        this.answers.report(PLAYER, SECOND, true);
        this.answers.forget(PLAYER, FIRST);
        assertEquals(Optional.of(true), this.answers.status(PLAYER));
    }

    @Test
    void removingAnotherPackKeepsTheFailure() {
        this.answers.report(PLAYER, FIRST, false);
        this.answers.report(PLAYER, SECOND, true);
        this.answers.forget(PLAYER, SECOND);
        assertEquals(Optional.of(false), this.answers.status(PLAYER));
    }

    @Test
    void noPackLeftIsNotALoadedPack() {
        this.answers.report(PLAYER, FIRST, true);
        this.answers.forget(PLAYER, FIRST);
        assertEquals(Optional.empty(), this.answers.status(PLAYER));
    }

    @Test
    void aPackDeclinedBeforeAnyLoadedIsDeclined() {
        this.answers.decline(PLAYER, FIRST, false);
        assertEquals(Optional.of(false), this.answers.status(PLAYER));
    }

    @Test
    void aPackDeclinedByTheProxyAfterItsRemovalIsStillLoaded() {
        this.answers.report(PLAYER, FIRST, true);
        this.answers.forget(PLAYER, null);
        assertEquals(Optional.empty(), this.answers.status(PLAYER));
        this.answers.decline(PLAYER, FIRST, false);
        assertEquals(Optional.of(true), this.answers.status(PLAYER));
    }

    @Test
    void anotherPackDeclinedByTheProxyIsStillLoaded() {
        this.answers.report(PLAYER, FIRST, true);
        this.answers.forget(PLAYER, FIRST);
        this.answers.decline(PLAYER, SECOND, false);
        assertEquals(Optional.of(true), this.answers.status(PLAYER));
    }

    @Test
    void aRequiredPackIsOnlyDeclinedByTheProxy() {
        this.answers.decline(PLAYER, FIRST, true);
        assertEquals(Optional.of(true), this.answers.status(PLAYER));
        this.answers.decline(PLAYER, FIRST, false);
        assertEquals(Optional.of(true), this.answers.status(PLAYER));
    }

    @Test
    void aPackThatFailsAfterOneLoadedStillFails() {
        this.answers.report(PLAYER, FIRST, true);
        this.answers.report(PLAYER, SECOND, false);
        assertEquals(Optional.of(false), this.answers.status(PLAYER));
    }

    @Test
    void aPlayerWhoCameBackCanDecline() {
        this.answers.report(PLAYER, FIRST, true);
        this.answers.remove(PLAYER);
        this.answers.decline(PLAYER, FIRST, false);
        assertEquals(Optional.of(false), this.answers.status(PLAYER));
    }

    @Test
    void pruneKeepsOnlinePlayersAndRecentAnswers() {
        this.answers.report(PLAYER, FIRST, false);
        this.answers.prune(60_000L, player -> false);
        assertEquals(Optional.of(false), this.answers.status(PLAYER));
        this.answers.prune(-1L, player -> true);
        assertEquals(Optional.of(false), this.answers.status(PLAYER));
        this.answers.prune(-1L, player -> false);
        assertEquals(Optional.empty(), this.answers.status(PLAYER));
    }
}
