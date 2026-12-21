package fr.maxlego08.menu.website.sync;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The live-sync token only goes to a relay over TLS, or to this machine.
 */
class LiveSyncRelayTest {

    @Test
    void aTlsRelayIsAccepted() {
        assertTrue(LiveSyncManager.isSecureRelay("wss://ws.example.com/ws"));
        assertTrue(LiveSyncManager.isSecureRelay("WSS://ws.example.com:8443/ws"));
    }

    @Test
    void aPlainRelayIsOnlyAcceptedOnThisMachine() {
        assertTrue(LiveSyncManager.isSecureRelay("ws://localhost:6001/ws"));
        assertTrue(LiveSyncManager.isSecureRelay("ws://127.0.0.1:6001/ws"));
        assertTrue(LiveSyncManager.isSecureRelay("ws://[::1]:6001/ws"));
        assertFalse(LiveSyncManager.isSecureRelay("ws://ws.example.com/ws"));
        assertFalse(LiveSyncManager.isSecureRelay("ws://localhost.example.com/ws"));
    }

    @Test
    void anythingElseIsRefused() {
        assertFalse(LiveSyncManager.isSecureRelay(null));
        assertFalse(LiveSyncManager.isSecureRelay(""));
        assertFalse(LiveSyncManager.isSecureRelay("https://ws.example.com/ws"));
        assertFalse(LiveSyncManager.isSecureRelay("wss://"));
        assertFalse(LiveSyncManager.isSecureRelay("not a url"));
    }
}
