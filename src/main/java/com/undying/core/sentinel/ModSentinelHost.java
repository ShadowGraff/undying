package com.undying.core.sentinel;

import com.undying.core.Environment;
import com.undying.core.ProtectionBaseline;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * The main mod's side of the {@link SentinelHost} contract.
 *
 * <h3>Kept in its own class on purpose</h3>
 * The sentinel's loader must not see Minecraft types. If this implementation lived inside the
 * bridge, the bridge would have to hold a reference to it, and a payload class checking
 * {@code host.getClass()} would end up pulling {@code ServerPlayer} into a loader that has no
 * business knowing about the game. A separate class keeps the boundary honest: the bridge passes
 * an interface, the payload only ever calls interface methods.
 */
public final class ModSentinelHost implements SentinelHost {

    /**
     * The guard classes whose presence we count.
     *
     * <p>Presence is a weaker signal than "was actually called" — a class can be loaded and its
     * mixin cancelled. V3.7 S3 upgrades this to per-guard invocation flags; counting classes is
     * what S1 can honestly do without touching the guards themselves.
     */
    private static final String[] GUARD_CLASSES = {
            "com.undying.core.mixin.MixinLivingEntity",
            "com.undying.core.mixin.MixinEntity",
            "com.undying.core.mixin.MixinServerPlayer",
            "com.undying.core.mixin.MixinSynchedEntityDataHealth",
            "com.undying.core.mixin.MixinCommands",
    };

    private final MinecraftServer server;

    public ModSentinelHost(MinecraftServer server) {
        this.server = server;
    }

    @Override
    public boolean protectionActive() {
        try {
            return ProtectionBaseline.master() && ProtectionBaseline.deathLock();
        } catch (Throwable t) {
            return false;
        }
    }

    @Override
    public int onlinePlayers() {
        try {
            return server == null ? 0 : server.getPlayerList().getPlayers().size();
        } catch (Throwable t) {
            return 0;
        }
    }

    @Override
    public int deathLockPointsPresent() {
        int present = 0;
        for (String name : GUARD_CLASSES) {
            try {
                Class.forName(name, false, ModSentinelHost.class.getClassLoader());
                present++;
            } catch (Throwable ignored) {
                // absent counts as absent
            }
        }
        return present;
    }

    @Override
    public String describe() {
        try {
            ServerPlayer p = server == null || server.getPlayerList().getPlayers().isEmpty()
                    ? null : server.getPlayerList().getPlayers().get(0);
            String where = p == null ? "no player" : (Environment.isAllowed(p) ? "single-player" : "gated");
            return where + ", guards " + deathLockPointsPresent() + "/" + GUARD_CLASSES.length;
        } catch (Throwable t) {
            return "unknown";
        }
    }

    /** Expected number of guard classes, so the sentinel can compare against a constant. */
    public static int expectedGuards() {
        return GUARD_CLASSES.length;
    }
}
