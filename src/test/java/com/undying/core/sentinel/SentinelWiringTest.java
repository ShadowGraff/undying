package com.undying.core.sentinel;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The two pieces around the watcher that decide whether its alarm is usable.
 *
 * <p>Nothing here needs a game: a gate is arithmetic, and the count is an injected supplier. What
 * cannot be tested here is whether Mixin actually reports the config as absent when it is — that
 * one line is an assumption, and it is named as one in the deployment doc rather than pretended to
 * be covered.
 */
class SentinelWiringTest {

    @Test
    void aRepairHappensOncePerCooldown() {
        RearmGate gate = new RearmGate(1200);

        assertTrue(gate.tryAcquire(0), "the first alarm must be allowed through");
        assertFalse(gate.tryAcquire(40), "40 ticks later is still the same incident");
        assertFalse(gate.tryAcquire(1199), "one tick short of the cooldown is still cooling down");
        assertTrue(gate.tryAcquire(1200), "a minute later it may repair again");
    }

    @Test
    void theGateResetsBetweenSessions() {
        RearmGate gate = new RearmGate(1200);
        assertTrue(gate.tryAcquire(5000));
        assertFalse(gate.tryAcquire(5001));
        gate.reset();
        assertTrue(gate.tryAcquire(5001), "a new session starts with a clean gate");
    }

    @Test
    void theHostReportsWhatTheProbeSays() {
        ModSentinelHost.setGuardProbeForTest(() -> 0);
        try {
            ModSentinelHost host = new ModSentinelHost(null);
            assertEquals(0, host.deathLockPointsPresent());
            assertEquals(5, host.expectedDeathLockPoints(), "the expected count is fixed by the build");
        } finally {
            ModSentinelHost.setGuardProbeForTest(null);
        }
    }

    @Test
    void aBrokenProbeIsNotAnAttack() {
        ModSentinelHost.setGuardProbeForTest(() -> {
            throw new IllegalStateException("mixin environment unavailable");
        });
        try {
            ModSentinelHost host = new ModSentinelHost(null);
            assertEquals(host.expectedDeathLockPoints(), host.deathLockPointsPresent(),
                    "an unreadable count must read as healthy, or every reload becomes an alarm");
        } finally {
            ModSentinelHost.setGuardProbeForTest(null);
        }
    }

    @Test
    void theSwitchesAreOffUnlessThePlayerTurnedThemOn() {
        // Defaults matter here more than anywhere else: V3.7 must change nothing for anyone who
        // does not go looking for it.
        assertEquals(false, com.undying.core.ModConfig.SENTINEL_VERIFY.getDefault());
        assertEquals(false, com.undying.core.ModConfig.SENTINEL_DETECT.getDefault());
        assertEquals(false, com.undying.core.ModConfig.SENTINEL_REARM.getDefault());
        assertEquals(false, com.undying.core.ModConfig.SENTINEL_FORENSICS.getDefault());
        assertEquals(false, com.undying.core.ModConfig.SENTINEL_AGENT.getDefault());
    }
}
