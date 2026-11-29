package com.undying.core.sentinel;

/**
 * The only type the main mod and the sentinel share.
 *
 * <h3>Kept deliberately tiny</h3>
 * Three methods, no state, no generics, no lambdas. Every one of those would be another thing that
 * has to exist identically on both sides of two class loaders, and the failure mode of a mismatch
 * is a {@code LinkageError} at startup — which is exactly the kind of crash this feature must never
 * cause. A plain interface with plain arguments cannot skew between builds.
 *
 * <h3>What the sentinel is allowed to do</h3>
 * Look, and report. It cannot cancel damage, block a removal, or stop a death: it has no hooks,
 * because it lives outside the class loader the Mixin pipeline transforms. Anything stronger would
 * require either moving the guards into its loader (rejected: every hit would cross loaders) or an
 * agent that rewrites bytecode (rejected: too much risk for a game mod).
 */
public interface ISentinel {

    /**
     * Called every 40 ticks on the server thread.
     *
     * @param host read-only view of the mod's state
     * @param serverTick monotonic server tick, so the sentinel needs no clock of its own
     */
    void onTick(SentinelHost host, long serverTick);

    /** One line for the self-check report. Must never throw. */
    String report();

    /**
     * Whether this sentinel believes the protections are intact.
     *
     * <p>False is not a verdict, it is a question: the caller decides whether to re-arm, warn, or
     * ignore. Keeping the decision out here means the sentinel needs no policy and no config.
     */
    boolean healthy();
}
