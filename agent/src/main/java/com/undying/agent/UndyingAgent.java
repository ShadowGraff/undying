package com.undying.agent;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.security.MessageDigest;
import java.security.ProtectionDomain;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The experimental agent: it looks, and it writes down what it saw.
 *
 * <h3>What it deliberately does not do</h3>
 * It never returns modified bytes. A {@code ClassFileTransformer} that rewrites our own classes
 * would be a second thing transforming the same classes the Mixin pipeline already transforms, and
 * the ordering between them is not something a game mod should be betting on — the failure mode is
 * a mystifying {@code ClassFormatError} in someone else's game, not a clear message.
 *
 * <p>So the transformer returns {@code null} unconditionally. Everything it does happens on the
 * side: hash the bytes it was handed, count them, and note when a class it has already seen comes
 * through a second time (which is what a retransform looks like from in here).
 *
 * <h3>Failure policy</h3>
 * {@code premain} may not throw. If anything goes wrong the agent sets a property saying so and
 * gets out of the way — an agent that stops the game from launching is worse than no agent, because
 * the player will simply uninstall the mod.
 */
public final class UndyingAgent {

    /** Read by the mod through System.getProperty; presence is the whole handshake. */
    public static final String PROP_PRESENT = "undying.agent";
    public static final String PROP_SEEN = "undying.agent.seen";
    public static final String PROP_RETRANSFORMED = "undying.agent.retransformed";
    public static final String PROP_ERROR = "undying.agent.error";

    private static final AtomicInteger SEEN = new AtomicInteger();
    private static final AtomicInteger RETRANSFORMED = new AtomicInteger();

    private UndyingAgent() {}

    public static void premain(String args, Instrumentation inst) {
        try {
            System.setProperty(PROP_PRESENT, "1");

            boolean canRetransform = inst != null && inst.isRetransformClassesSupported();
            inst.addTransformer(new Observer(), canRetransform);

            // Publish counters as properties so the mod can read them without a shared class -
            // the agent lives in the system loader and the mod in Forge's, so any shared type would
            // have to be duplicated. Strings cannot skew.
            Thread publisher = new Thread(() -> {
                while (true) {
                    try {
                        System.setProperty(PROP_SEEN, Integer.toString(SEEN.get()));
                        System.setProperty(PROP_RETRANSFORMED, Integer.toString(RETRANSFORMED.get()));
                        Thread.sleep(2000L);
                    } catch (InterruptedException e) {
                        return;
                    } catch (Throwable t) {
                        return;   // publishing is best effort; never spin on a broken property store
                    }
                }
            }, "undying-agent-publisher");
            publisher.setDaemon(true);
            publisher.start();

            System.out.println("[undying-agent] attached; retransform supported=" + canRetransform);
        } catch (Throwable t) {
            try {
                System.setProperty(PROP_ERROR, t.getClass().getSimpleName());
            } catch (Throwable ignored) {
                // nothing left to do: staying silent is correct here
            }
            System.err.println("[undying-agent] disabled itself: " + t);
        }
    }

    /** Hashes, counts, and hands the bytes back untouched. */
    private static final class Observer implements ClassFileTransformer {

        @Override
        public byte[] transform(ClassLoader loader, String className, Class<?> classBeingRedefined,
                                ProtectionDomain domain, byte[] classfileBuffer) {
            try {
                if (className == null || classfileBuffer == null) return null;
                // Only our own namespaces interest us; everything else is passed straight through
                // without even a hash, so the cost on unrelated classes is one string comparison.
                boolean ours = className.startsWith("com/undying/core/")
                        || className.startsWith("com/undying/sentinel");
                if (!ours) return null;

                SEEN.incrementAndGet();
                if (classBeingRedefined != null) {
                    RETRANSFORMED.incrementAndGet();
                    System.err.println("[undying-agent] retransform detected: " + className
                            + " sha=" + sha(classfileBuffer).substring(0, 12));
                }
            } catch (Throwable t) {
                // A transformer that throws is removed by the JVM. Swallow, keep observing others.
            }
            return null;   // never modify
        }

        private static String sha(byte[] data) {
            try {
                byte[] d = MessageDigest.getInstance("SHA-256").digest(data);
                StringBuilder sb = new StringBuilder(64);
                for (byte b : d) sb.append(String.format("%02x", b));
                return sb.toString();
            } catch (Exception e) {
                return "000000000000";
            }
        }
    }
}
