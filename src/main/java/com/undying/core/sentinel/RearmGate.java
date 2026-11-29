package com.undying.core.sentinel;

/**
 * Lets a repair happen at most once per cooldown, however loudly the alarm fires.
 *
 * <h3>Why this is its own class</h3>
 * It is three lines of arithmetic and it is the difference between a useful alarm and a log
 * spammer — the first version of the sentinel re-armed every 40 ticks because nothing throttled it,
 * and the repair itself (rebuilding slots, refreshing snapshots) is not free. Extracted so the
 * arithmetic can be tested without a server, a world, or a game.
 *
 * <p>Monotonic by construction: callers pass the server tick, which never goes backwards. A
 * wall-clock timestamp would have been wrong here — the clock can jump.
 */
public final class RearmGate {

    private final long cooldownTicks;
    private long lastAcquired = Long.MIN_VALUE / 2;

    public RearmGate(long cooldownTicks) {
        if (cooldownTicks < 0) throw new IllegalArgumentException("cooldown");
        this.cooldownTicks = cooldownTicks;
    }

    /** @return true when a repair may run now; false when it is still cooling down */
    public synchronized boolean tryAcquire(long nowTick) {
        if (nowTick - lastAcquired < cooldownTicks) return false;
        lastAcquired = nowTick;
        return true;
    }

    /** Only for tests and for a fresh session. */
    public synchronized void reset() {
        lastAcquired = Long.MIN_VALUE / 2;
    }
}
