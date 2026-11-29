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

    /** At most one re-arm per minute: repairs are expensive and repeated alarms add no signal. */
    private static final RearmGate REARM_GATE = new RearmGate(1200);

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

    /**
     * Whether our mixin configuration is still registered with Mixin.
     *
     * <h3>Why not {@code Class.forName} on the mixin classes</h3>
     * The first version did exactly that and reported {@code 0/5} on every check — because mixin
     * classes are deliberately not loadable through the normal class loader. The sentinel then
     * concluded "all guards are gone" and re-armed every two seconds, which re-captured the
     * baseline each time and quietly undid the whole point of freezing it. A detector that is
     * wrong in the "attack!" direction is worse than no detector.
     *
     * <p>Asking the Mixin environment whether it still has our config loaded is weaker evidence,
     * but it is evidence: it turns true when the config is dropped, and it cannot flip for a
     * harmless reason. That trade is deliberate — a false alarm here has real cost.
     */
    /**
     * Where the count comes from. Replaceable only for tests — the production value asks Mixin.
     *
     * <p>This seam exists because the interesting failure of this method (a wrong count leading to a
     * false alarm) was the bug that shipped this morning, and it is otherwise unreachable without a
     * running game.
     */
    static volatile java.util.function.IntSupplier guardProbe = ModSentinelHost::probeMixinEnvironment;

    static void setGuardProbeForTest(java.util.function.IntSupplier probe) {
        guardProbe = probe == null ? ModSentinelHost::probeMixinEnvironment : probe;
    }

    @Override
    public int deathLockPointsPresent() {
        try {
            return guardProbe.getAsInt();
        } catch (Throwable t) {
            return GUARD_CLASSES.length;   // unknown is not an attack
        }
    }

    private static int probeMixinEnvironment() {
        try {
            var env = org.spongepowered.asm.mixin.MixinEnvironment.getCurrentEnvironment();
            if (env == null) return GUARD_CLASSES.length;   // no environment: say nothing is wrong
            for (String cfg : env.getMixinConfigs()) {
                if (cfg != null && cfg.contains("undying.mixins")) return GUARD_CLASSES.length;
            }
            return 0;
        } catch (Throwable t) {
            // Unknown must not read as "attack": see the class comment.
            return GUARD_CLASSES.length;
        }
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

    @Override
    public int expectedDeathLockPoints() {
        return GUARD_CLASSES.length;
    }

    @Override
    public boolean rearmEnabled() {
        try {
            return com.undying.core.ModConfig.SENTINEL_REARM.get();
        } catch (Throwable t) {
            return false;
        }
    }

    @Override
    public boolean forensicsEnabled() {
        try {
            return com.undying.core.ModConfig.SENTINEL_FORENSICS.get();
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Rebuild what a missing guard would have stopped maintaining.
     *
     * <p>Re-arming cannot put a cancelled mixin back - the class is already transformed. What it
     * can do is make sure the state the guards were protecting is re-established: hidden slots
     * re-created, config snapshot refreshed, baseline re-captured. That is the difference between
     * "the guard is gone" and "the guard is gone and nothing noticed".
     */
    @Override
    public void requestRearm(String reason) {
        try {
            if (server == null) return;
            var players = server.getPlayerList().getPlayers();
            com.undying.core.IntegrityGuard.LOGGER.warn("[sentinel] re-arming: {}", reason);

            // Rate limited: an alarm that repeats every two seconds is not more informative than
            // one that fires once a minute, and re-arming is not free - it rebuilds slots.
            long now = server.getTickCount();
            if (!REARM_GATE.tryAcquire(now)) return;

            for (var p : players) {
                try {
                    com.undying.core.HiddenSlots.init(p);
                    com.undying.core.IntegrityGuard.onPlayerToggled(p);
                } catch (Throwable t) {
                    com.undying.core.ModLog.swallowed("ModSentinelHost.rearm", t);
                }
            }
            // Deliberately NOT ProtectionBaseline.capture().
            //
            // Re-capturing here would freeze whatever the config happens to say at the moment of
            // the alarm - which is exactly the move an attacker wants: break a guard, let the
            // sentinel "re-arm", and the weakened configuration becomes the new baseline. Re-arming
            // rebuilds state; it never redefines what "protected" means.
            appendForensics("rearm at tick " + server.getTickCount() + ": " + reason);
        } catch (Throwable t) {
            com.undying.core.ModLog.swallowed("ModSentinelHost.requestRearm", t);
        }
    }

    private static volatile String lastHash = "0000000000000000";

    /**
     * Append one line to the hash chain.
     *
     * <p>Each line carries the hash of the previous one, so deleting or editing a middle line
     * breaks every line after it - which is the point: the log is evidence, and evidence that can
     * be quietly rewritten is not evidence.
     */
    @Override
    public void appendForensics(String line) {
        try {
            if (server == null) return;
            java.nio.file.Path dir = com.undying.core.backup.BackupStore.root(
                    server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT));
            java.nio.file.Files.createDirectories(dir);
            java.nio.file.Path log = dir.resolve("sentinel-forensics.log");

            String payload = line.replace('\n', ' ');
            String next = com.undying.core.sentinel.PayloadCrypto.sha256(
                    (lastHash + "|" + payload).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            lastHash = next.length() >= 16 ? next.substring(0, 16) : next;

            java.nio.file.Files.writeString(log,
                    System.currentTimeMillis() + " " + lastHash + " " + payload + System.lineSeparator(),
                    java.nio.charset.StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        } catch (Throwable t) {
            com.undying.core.ModLog.swallowed("ModSentinelHost.appendForensics", t);
        }
    }
}
