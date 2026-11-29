package com.undying.core.sentinel;

/**
 * What the main mod gives the sentinel: a read-only view, and nothing else.
 *
 * <h3>Why an interface and not direct access</h3>
 * The sentinel is loaded by its own class loader (V3.7). It cannot reference
 * {@code com.undying.core.PlayerState} or {@code ModConfig} without dragging the whole mod into
 * its class space, which would defeat the point — one loader could then be patched, and both the
 * watched code and the watcher would go with it.
 *
 * <p>So the only thing that crosses the boundary is this: a few methods returning plain values.
 * Everything the sentinel is allowed to know is named here, which also means the security of the
 * boundary is reviewable in one screen instead of "whatever it feels like reading today".
 *
 * <p>Implementations must be cheap and must not block: the sentinel calls these from its own
 * thread, and a stalled host method would stall the watcher.
 */
public interface SentinelHost {

    /** Whether protection is currently engaged (the baseline master switch). */
    boolean protectionActive();

    /** How many players are in the world. Zero means the sentinel can idle. */
    int onlinePlayers();

    /**
     * How many of the death-lock interception points are still installed.
     *
     * <p>This is the number that matters: a cancelled mixin does not crash anything, it simply
     * stops being called, and the only way to notice is to count what is still there.
     */
    int deathLockPointsPresent();

    /** A short human-readable line describing the current state, for the sentinel's report. */
    String describe();
}
