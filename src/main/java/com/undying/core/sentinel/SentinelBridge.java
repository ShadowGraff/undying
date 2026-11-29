package com.undying.core.sentinel;

import com.undying.core.IntegrityGuard;
import com.undying.core.ModConfig;
import com.undying.core.ModLog;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/**
 * Loads the sentinel if the player asked for it, and gets out of the way if anything goes wrong.
 *
 * <h3>The one rule this class is built around</h3>
 * <b>A missing or broken sentinel must never be able to break the mod.</b> Every step here is
 * wrapped, nothing is referenced at compile time except the two interfaces, and the first failure
 * disables the sentinel for the rest of the session. The mod without its watcher behaves exactly
 * like the mod before this feature existed — that is the contract, and it is what makes the loader
 * genuinely optional rather than optional in name only.
 *
 * <h3>Why reflection instead of a direct reference</h3>
 * {@code SentinelImpl} lives in a different class loader. Referencing it directly would make the
 * compiler emit a constant-pool entry that the Forge loader must resolve at verify time — which
 * fails the moment the payload is absent, and fails at class-init time rather than at call time.
 * {@code Class.forName} on a loader we constructed fails only where we catch it.
 */
public final class SentinelBridge {

    private SentinelBridge() {}

    /** The payload class. Loaded by our loader, never named in bytecode as a type. */
    private static final String IMPL_CLASS = "com.undying.sentinel.SentinelImpl";

    /** Sealed payload (AES-GCM), produced by the build's sealSentinel task. */
    private static final String PAYLOAD_RESOURCE = "/undying/sentinel.bin";

    /** Fingerprint of the plaintext, same task. Used by the L1 switch. */
    private static final String HASH_RESOURCE = "/undying/sentinel.sha256";

    public enum State {
        /** Never attempted (all switches off). */
        OFF,
        /** Switches on, but the payload is not in the jar (this build has no sentinel yet). */
        NO_PAYLOAD,
        /** Loaded and running. */
        ACTIVE,
        /** Attempted and failed; disabled until restart. */
        FAILED
    }

    private static volatile State state;
    private static volatile ISentinel impl;
    private static volatile String note = "";
    private static volatile boolean attempted;

    /** Whether the loader is on at all. Any of the five switches counts as "asked for it". */
    private static boolean requested() {
        try {
            return ModConfig.SENTINEL_VERIFY.get() || ModConfig.SENTINEL_DETECT.get()
                    || ModConfig.SENTINEL_REARM.get() || ModConfig.SENTINEL_FORENSICS.get()
                    || ModConfig.SENTINEL_AGENT.get();
        } catch (Throwable t) {
            return false;   // config not loaded yet: behave as off
        }
    }

    /** Called every 40 ticks from the tick task. Cheap when off. */
    public static void tick(SentinelHost host, long serverTick) {
        if (!requested()) {
            state = State.OFF;
            return;
        }
        if (!attempted) load();

        ISentinel local = impl;
        if (local == null) return;

        try {
            local.onTick(host, serverTick);
        } catch (Throwable t) {
            // A broken sentinel is disabled, not retried every 40 ticks.
            disable("onTick threw: " + t.getClass().getSimpleName());
        }
    }

    private static synchronized void load() {
        attempted = true;
        try {
            byte[] sealed = readResource(PAYLOAD_RESOURCE);
            if (sealed == null) {
                state = State.NO_PAYLOAD;
                note = "载荷不在 jar 内（本构建不含哨兵）";
                IntegrityGuard.LOGGER.info("[sentinel] payload absent; disabled");
                return;
            }

            byte[] bytes;
            try {
                bytes = PayloadCrypto.open(sealed);
            } catch (Throwable t) {
                // A payload that will not open is either from another build or was edited.
                // Either way: refuse, do not fall back to anything.
                disable("payload will not decrypt: " + t.getClass().getSimpleName());
                return;
            }

            if (ModConfig.SENTINEL_VERIFY.get()) {
                String expected = readText(HASH_RESOURCE);
                String actual = PayloadCrypto.sha256(bytes);
                if (expected == null || !expected.trim().equalsIgnoreCase(actual)) {
                    disable("payload fingerprint mismatch (expected " + brief(expected)
                            + ", got " + brief(actual) + ")");
                    return;
                }
            }

            Class<?> implClass = new SentinelLoader().define(IMPL_CLASS, bytes);
            Object instance = implClass.getDeclaredConstructor().newInstance();

            if (!(instance instanceof ISentinel sentinel)) {
                disable("payload does not implement ISentinel");
                return;
            }

            impl = sentinel;
            state = State.ACTIVE;
            note = "";
            IntegrityGuard.LOGGER.info("[sentinel] loaded from payload ({} bytes)", bytes.length);
        } catch (Throwable t) {
            disable(t.getClass().getSimpleName() + (t.getMessage() == null ? "" : ": " + t.getMessage()));
        }
    }

    private static byte[] readResource(String path) {
        try (InputStream in = SentinelBridge.class.getResourceAsStream(path)) {
            if (in == null) return null;
            ByteArrayOutputStream out = new ByteArrayOutputStream(8192);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toByteArray();
        } catch (Throwable t) {
            ModLog.swallowed("SentinelBridge.readResource", t);
            return null;
        }
    }

    private static String readText(String path) {
        byte[] raw = readResource(path);
        return raw == null ? null : new String(raw, java.nio.charset.StandardCharsets.UTF_8);
    }

    private static String brief(String hash) {
        return hash == null ? "none" : hash.substring(0, Math.min(12, hash.length()));
    }

    private static void disable(String why) {
        impl = null;
        state = State.FAILED;
        note = why;
        IntegrityGuard.LOGGER.warn("[sentinel] disabled: {}", why);
    }

    // ── For the UI and the self-check report ──

    public static State state() {
        return state == null ? State.OFF : state;
    }

    public static String note() {
        return note;
    }

    /** The agent can only be present if it was attached at launch; it sets this property. */
    public static boolean agentPresent() {
        try {
            return "1".equals(System.getProperty("undying.agent"));
        } catch (Throwable t) {
            return false;
        }
    }

    /** How many of our classes the agent has seen. Zero when it is not attached. */
    public static int agentSeen() {
        return intProperty("undying.agent.seen");
    }

    /** How many times a class of ours came through again - what a retransform looks like inside. */
    public static int agentRetransformed() {
        return intProperty("undying.agent.retransformed");
    }

    private static int intProperty(String key) {
        try {
            return Integer.parseInt(System.getProperty(key, "0"));
        } catch (Throwable t) {
            return 0;
        }
    }

    /** One line for SelfGuard / the sentinel screen. Never throws. */
    public static String statusLine() {
        try {
            State s = state();
            return switch (s) {
                case OFF -> "哨兵：关";
                case NO_PAYLOAD -> "哨兵：未包含在本次构建中";
                case ACTIVE -> "哨兵：运行中";
                case FAILED -> "哨兵：已禁用（" + note + "）";
            };
        } catch (Throwable t) {
            return "哨兵：状态未知";
        }
    }

    /**
     * A loader that does exactly one thing: turn bytes into a class.
     *
     * <p>No URLs, no parent search, no resource delegation. The parent is the platform loader so
     * that {@code java.*} still resolves; nothing from the mod is visible to it, which is the whole
     * point — a class in here cannot be transformed by the Mixin pipeline.
     */
    private static final class SentinelLoader extends ClassLoader {
        /**
         * Parent is the mod's own loader, not the platform one.
         *
         * <p>The payload implements {@code ISentinel}, so that type has to resolve somewhere;
         * with the platform loader as parent it would not, and the cast would fail with a
         * {@code LinkageError}. Parenting to the mod loader does not weaken the isolation that
         * matters: the payload's classes are still defined by <i>this</i> loader, so the Mixin
         * pipeline never sees them, and no mixin can target them.
         */
        SentinelLoader() {
            super(SentinelBridge.class.getClassLoader());
        }

        Class<?> define(String name, byte[] bytes) {
            return defineClass(name, bytes, 0, bytes.length);
        }
    }
}
