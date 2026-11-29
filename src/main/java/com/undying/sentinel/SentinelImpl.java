package com.undying.sentinel;

import com.undying.core.sentinel.ISentinel;
import com.undying.core.sentinel.SentinelHost;

/**
 * The watcher itself. Compiled into the jar, but <b>never shipped as a class file</b>:
 * the build encrypts it into {@code /undying/sentinel.bin} and the jar builder excludes
 * {@code com/undying/sentinel/**}. So this code only ever exists in memory, inside a class loader
 * the Mixin pipeline does not transform.
 *
 * <h3>Deliberately dependency-free</h3>
 * Imports: the two interfaces, and nothing else. No Minecraft, no Forge, no mod classes. That is
 * what lets it run inside a loader whose parent may or may not have the rest of the mod - and it
 * keeps the class small enough to audit by reading it once.
 *
 * <h3>What it can and cannot conclude</h3>
 * It can count guards and notice that the count dropped. It cannot know <i>why</i>: another mod
 * cancelling a mixin and a build that simply lacks one look identical from here. So it reports,
 * and asks the host to re-arm; the host is the side that knows what re-arming means.
 */
public final class SentinelImpl implements ISentinel {

    private int violations;
    private int checks;
    private String lastNote = "ok";
    private long lastTick = -1L;
    private int lastPresent = -1;
    private int streak;
    private boolean wroteForensics;

    @Override
    public void onTick(SentinelHost host, long serverTick) {
        lastTick = serverTick;
        checks++;
        try {
            int present = host.deathLockPointsPresent();
            int expected = host.expectedDeathLockPoints();

            if (present < expected) {
                // Two consecutive bad readings before saying anything: one odd answer during a
                // reload is not an attack, and crying wolf trains the player to ignore the only
                // alarm this feature has.
                streak++;
                if (streak < 2) { lastPresent = present; return; }
                violations++;
                lastNote = "guards " + present + "/" + expected;

                if (host.rearmEnabled()) host.requestRearm("guards missing: " + lastNote);
                if (host.forensicsEnabled()) host.appendForensics("violation at tick " + serverTick + ": " + lastNote);
                lastPresent = present;
                return;
            }

            // Only log the transition, not every tick: a healthy run would otherwise write a line
            // every 40 ticks forever, and a log nobody reads is worse than no log.
            if (host.forensicsEnabled() && (lastPresent >= 0 && lastPresent < expected) && !wroteForensics) {
                host.appendForensics("recovered at tick " + serverTick + ": guards " + present + "/" + expected);
                wroteForensics = true;
            }
            if (lastPresent < 0 || lastPresent < expected) lastNote = "ok";
            lastPresent = present;
            streak = 0;
        } catch (Throwable t) {
            // Never throw out of the tick: the bridge would disable us, and a watcher that dies on
            // the first odd host answer is not worth loading.
            lastNote = "error: " + t.getClass().getSimpleName();
        }
    }

    @Override
    public String report() {
        return "guards " + (lastPresent < 0 ? "?" : String.valueOf(lastPresent))
                + ", checks " + checks + ", violations " + violations
                + ", last tick " + lastTick + ", note " + lastNote;
    }

    @Override
    public boolean healthy() {
        return violations == 0;
    }
}
