package io.github.shir0tak1na.rims.api.runtime;

import java.util.SplittableRandom;

/**
 * Mutable random state owned by exactly one game instance.
 *
 * <p>There is no static or shared generator: advancing this sequence requires
 * this object. Distinct instances are independent of each other's draw order.
 * This class is deliberately not thread-safe; the owning instance confines it
 * to its permitted execution context. Seeding, seed provenance and production
 * log policy belong to the future instance lifecycle, not to this contract.
 */
public final class InstanceRandom {
    private final SplittableRandom random;

    /** Creates an independent sequence from an explicit seed. */
    public InstanceRandom(long seed) {
        this.random = new SplittableRandom(seed);
    }

    /**
     * Returns a uniformly distributed int in {@code [0, bound)}.
     *
     * @throws IllegalArgumentException if {@code bound} is not positive
     */
    public int nextInt(int bound) {
        return random.nextInt(bound);
    }

    /** Returns the next pseudorandom long. */
    public long nextLong() {
        return random.nextLong();
    }
}
