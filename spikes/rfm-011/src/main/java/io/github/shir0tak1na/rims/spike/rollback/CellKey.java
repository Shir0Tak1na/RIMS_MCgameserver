package io.github.shir0tak1na.rims.spike.rollback;

/** Immutable block coordinate in one dimension, ordered deterministically X/Y/Z. */
public record CellKey(int x, int y, int z) implements Comparable<CellKey> {
    public CellKey offset(int dx, int dy, int dz) {
        return new CellKey(Math.addExact(x, dx), Math.addExact(y, dy), Math.addExact(z, dz));
    }

    @Override public int compareTo(CellKey other) {
        int c = Integer.compare(x, other.x);
        if (c != 0) return c;
        c = Integer.compare(y, other.y);
        if (c != 0) return c;
        return Integer.compare(z, other.z);
    }
}
