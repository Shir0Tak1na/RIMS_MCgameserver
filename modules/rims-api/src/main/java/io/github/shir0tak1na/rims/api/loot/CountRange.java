package io.github.shir0tak1na.rims.api.loot;

/**
 * Inclusive stack-size range of one loot-table entry.
 *
 * <p>A count is drawn uniformly from the closed interval {@code [min, max]}; an exact count is the
 * degenerate range {@code [n, n]}. The authoring schema spells the same value as the integer {@code n}
 * or the array {@code [min, max]}. Values outside {@code [1, 64]} and reversed ranges are rejected by
 * the canonical constructor, so every instance is already valid.
 *
 * @param min smallest accepted stack size, inclusive
 * @param max largest accepted stack size, inclusive
 */
public record CountRange(int min, int max) {
    /** Smallest accepted stack size, inclusive. */
    public static final int MIN_COUNT = 1;
    /** Largest accepted stack size, inclusive. */
    public static final int MAX_COUNT = 64;

    public CountRange {
        if (min < MIN_COUNT || min > MAX_COUNT) {
            throw new IllegalArgumentException("min count " + min + " outside [" + MIN_COUNT + ", " + MAX_COUNT + "]");
        }
        if (max < MIN_COUNT || max > MAX_COUNT) {
            throw new IllegalArgumentException("max count " + max + " outside [" + MIN_COUNT + ", " + MAX_COUNT + "]");
        }
        if (min > max) {
            throw new IllegalArgumentException("min count " + min + " exceeds max count " + max);
        }
    }

    /** Returns the exact range {@code [count, count]}. */
    public static CountRange exact(int count) {
        return new CountRange(count, count);
    }

    /** True when this range always draws the same stack size. */
    public boolean isExact() {
        return min == max;
    }

    /** Canonical authoring spelling: {@code [min,max]}. */
    @Override
    public String toString() {
        return "[" + min + "," + max + "]";
    }
}
