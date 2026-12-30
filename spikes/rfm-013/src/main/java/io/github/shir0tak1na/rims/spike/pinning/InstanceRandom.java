package io.github.shir0tak1na.rims.spike.pinning;

import java.util.SplittableRandom;

/** Per-instance RNG state; possession of an instance is required to advance it. */
public final class InstanceRandom {
    private final SplittableRandom random;

    public InstanceRandom(long seed) {
        this.random = new SplittableRandom(seed);
    }

    public int nextInt(int bound) {
        return random.nextInt(bound);
    }

    public long nextLong() {
        return random.nextLong();
    }
}
