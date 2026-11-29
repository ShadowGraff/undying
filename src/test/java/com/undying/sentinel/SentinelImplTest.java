package com.undying.sentinel;

import com.undying.core.sentinel.SentinelHost;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The watcher's decision logic, tested without a game.
 *
 * <h3>What this does and does not prove</h3>
 * It proves the part that was written wrongly once already: one bad reading must not alarm, two
 * consecutive ones must, and a healthy stream must never ask for a re-arm. It does <b>not</b> prove
 * that a cancelled mixin produces a bad reading in the first place — that needs the real game with a
 * guard actually disabled, and no fake host can stand in for it.
 *
 * <p>Testing it anyway is worth the twenty lines: the alarm is the only signal this feature has, and
 * "cries wolf on the first odd answer" is exactly the failure mode that gets an alarm ignored.
 */
class SentinelImplTest {

    /** Records what the watcher asks for, and answers with whatever the test wants. */
    private static final class FakeHost implements SentinelHost {
        int present = 5;
        int expected = 5;
        boolean rearm = true;
        boolean forensics;
        int rearmCalls;
        final List<String> notes = new ArrayList<>();

        @Override public boolean protectionActive() { return true; }
        @Override public int onlinePlayers() { return 1; }
        @Override public int deathLockPointsPresent() { return present; }
        @Override public int expectedDeathLockPoints() { return expected; }
        @Override public boolean rearmEnabled() { return rearm; }
        @Override public boolean forensicsEnabled() { return forensics; }

        @Override public void requestRearm(String reason) {
            rearmCalls++;
            notes.add(reason);
        }

        @Override public void appendForensics(String line) {
            notes.add(line);
        }

        @Override public String describe() { return "fake"; }
    }

    @Test
    void oneBadReadingIsNotAnAlarm() {
        FakeHost host = new FakeHost();
        host.present = 0;
        SentinelImpl sentinel = new SentinelImpl();

        sentinel.onTick(host, 40);

        assertEquals(0, host.rearmCalls, "a single odd reading must not start a repair");
        assertTrue(sentinel.healthy(), "and must not be reported as a violation yet");
    }

    @Test
    void twoConsecutiveBadReadingsTriggerARepair() {
        FakeHost host = new FakeHost();
        host.present = 0;
        SentinelImpl sentinel = new SentinelImpl();

        sentinel.onTick(host, 40);
        sentinel.onTick(host, 80);

        assertEquals(1, host.rearmCalls, "two consecutive readings is the threshold");
        assertTrue(!sentinel.healthy(), "and it counts as a violation");
        assertTrue(host.notes.get(0).contains("guards"), "the reason should carry the counts");
    }

    @Test
    void aHealthyStreamNeverRepairs() {
        FakeHost host = new FakeHost();
        SentinelImpl sentinel = new SentinelImpl();

        for (int i = 0; i < 50; i++) sentinel.onTick(host, 40L * i);

        assertEquals(0, host.rearmCalls);
        assertTrue(sentinel.healthy());
        assertTrue(host.notes.isEmpty(), "a healthy run must not write forensics lines either");
    }

    @Test
    void recoveryIsRecordedOnce() {
        FakeHost host = new FakeHost();
        host.forensics = true;
        host.present = 0;
        SentinelImpl sentinel = new SentinelImpl();

        sentinel.onTick(host, 40);
        sentinel.onTick(host, 80);      // violation, one forensics line

        host.present = 5;
        sentinel.onTick(host, 120);     // recovery, one line
        sentinel.onTick(host, 160);     // nothing more to say

        long recovery = host.notes.stream().filter(n -> n.contains("recovered")).count();
        assertEquals(1, recovery, "recovery is worth one line, not one per tick");
    }

    @Test
    void rearmIsNotRequestedWhenTheSwitchIsOff() {
        FakeHost host = new FakeHost();
        host.present = 0;
        host.rearm = false;
        SentinelImpl sentinel = new SentinelImpl();

        sentinel.onTick(host, 40);
        sentinel.onTick(host, 80);
        sentinel.onTick(host, 120);

        assertEquals(0, host.rearmCalls, "diagnose-only must observe without touching anything");
        assertTrue(!sentinel.healthy(), "but it still reports");
    }
}
