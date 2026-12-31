package io.github.shir0tak1na.rims.spike.rollback;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Bounded inclusive block cuboid; max volume is an explicit spike safety limit. */
public final class RollbackRegion {
    public static final int MAX_VOLUME = 4096;
    private final CellKey min;
    private final int sizeX, sizeY, sizeZ;

    private RollbackRegion(CellKey min, int sizeX, int sizeY, int sizeZ) {
        this.min = Objects.requireNonNull(min, "min");
        if (sizeX <= 0 || sizeY <= 0 || sizeZ <= 0) throw new IllegalArgumentException("REGION_SIZE_INVALID");
        long volume = (long) sizeX * sizeY * sizeZ;
        if (volume > MAX_VOLUME) throw new IllegalArgumentException("REGION_TOO_LARGE");
        if ((long) min.x() + sizeX - 1 > Integer.MAX_VALUE || (long) min.x() + sizeX - 1 < Integer.MIN_VALUE
                || (long) min.y() + sizeY - 1 > Integer.MAX_VALUE || (long) min.y() + sizeY - 1 < Integer.MIN_VALUE
                || (long) min.z() + sizeZ - 1 > Integer.MAX_VALUE || (long) min.z() + sizeZ - 1 < Integer.MIN_VALUE) {
            throw new IllegalArgumentException("REGION_COORDINATE_OVERFLOW");
        }
        this.sizeX = sizeX; this.sizeY = sizeY; this.sizeZ = sizeZ;
    }

    public static RollbackRegion of(CellKey min, int sizeX, int sizeY, int sizeZ) {
        return new RollbackRegion(min, sizeX, sizeY, sizeZ);
    }

    public static RollbackRegion inclusive(CellKey first, CellKey second) {
        Objects.requireNonNull(first, "first"); Objects.requireNonNull(second, "second");
        long sx = (long) second.x() - first.x() + 1;
        long sy = (long) second.y() - first.y() + 1;
        long sz = (long) second.z() - first.z() + 1;
        if (sx <= 0 || sy <= 0 || sz <= 0) throw new IllegalArgumentException("REGION_CORNERS_REVERSED");
        if (sx > MAX_VOLUME || sy > MAX_VOLUME || sz > MAX_VOLUME) throw new IllegalArgumentException("REGION_TOO_LARGE");
        return new RollbackRegion(first, (int) sx, (int) sy, (int) sz);
    }

    public CellKey min() { return min; }
    public int sizeX() { return sizeX; } public int sizeY() { return sizeY; } public int sizeZ() { return sizeZ; }
    public int volume() { return sizeX * sizeY * sizeZ; }
    public int maxX() { return min.x() + sizeX - 1; } public int maxY() { return min.y() + sizeY - 1; } public int maxZ() { return min.z() + sizeZ - 1; }
    public boolean contains(CellKey key) {
        return key.x() >= min.x() && key.x() <= maxX() && key.y() >= min.y() && key.y() <= maxY() && key.z() >= min.z() && key.z() <= maxZ();
    }

    public List<CellKey> positions() {
        List<CellKey> out = new ArrayList<>(volume());
        for (int x = min.x(); x <= maxX(); x++) for (int y = min.y(); y <= maxY(); y++) for (int z = min.z(); z <= maxZ(); z++) out.add(new CellKey(x, y, z));
        return List.copyOf(out);
    }

    @Override public boolean equals(Object o) {
        return o instanceof RollbackRegion r && min.equals(r.min) && sizeX == r.sizeX && sizeY == r.sizeY && sizeZ == r.sizeZ;
    }
    @Override public int hashCode() { return Objects.hash(min, sizeX, sizeY, sizeZ); }
    @Override public String toString() { return "[" + min.x() + "," + min.y() + "," + min.z() + "] size=" + sizeX + "x" + sizeY + "x" + sizeZ; }
}
