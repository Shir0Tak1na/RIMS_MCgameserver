package io.github.shir0tak1na.rims.spike.arena;
import java.util.Objects;
/** Immutable axis-aligned block box using half-open [min,max) coordinates, including negative world coordinates. */
public record ArenaBounds(DimensionKey dimension, long minX, long minY, long minZ, long maxExclusiveX, long maxExclusiveY, long maxExclusiveZ) {
    public ArenaBounds {
        Objects.requireNonNull(dimension, "dimension");
        if (minX >= maxExclusiveX || minY >= maxExclusiveY || minZ >= maxExclusiveZ) throw new IllegalArgumentException("bounds must be non-empty half-open intervals");
    }
    /** Minecraft selections often name inclusive max corners; add one without silent overflow. */
    public static ArenaBounds ofInclusive(DimensionKey dimension, long minX, long minY, long minZ, long maxInclusiveX, long maxInclusiveY, long maxInclusiveZ) {
        return new ArenaBounds(dimension, minX, minY, minZ, Math.addExact(maxInclusiveX, 1L), Math.addExact(maxInclusiveY, 1L), Math.addExact(maxInclusiveZ, 1L));
    }
    public boolean containsBlock(long x, long y, long z) { return x >= minX && x < maxExclusiveX && y >= minY && y < maxExclusiveY && z >= minZ && z < maxExclusiveZ; }
    /** Converts world-space doubles to their containing block with floor semantics, then checks the half-open boundary. */
    public boolean containsPoint(double x, double y, double z) {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) return false;
        return containsBlock((long) Math.floor(x), (long) Math.floor(y), (long) Math.floor(z));
    }
    /** Exact overlap test; touching boundaries are allowed and different dimensions never overlap. */
    public boolean overlaps(ArenaBounds other) {
        Objects.requireNonNull(other, "other");
        return dimension.equals(other.dimension) && minX < other.maxExclusiveX && other.minX < maxExclusiveX && minY < other.maxExclusiveY && other.minY < maxExclusiveY && minZ < other.maxExclusiveZ && other.minZ < maxExclusiveZ;
    }
    public ChunkCoordinate minChunk() { return ChunkCoordinate.fromBlock(minX, minZ); }
    public ChunkCoordinate maxChunk() { return ChunkCoordinate.fromBlock(maxExclusiveX - 1L, maxExclusiveZ - 1L); }
}
