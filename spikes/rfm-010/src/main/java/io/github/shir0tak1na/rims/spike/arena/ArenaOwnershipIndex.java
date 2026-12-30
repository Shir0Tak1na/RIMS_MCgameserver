package io.github.shir0tak1na.rims.spike.arena;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** Synchronized in-memory spatial allocation index; it is not a durable lease or a chunk-ticket manager. */
public final class ArenaOwnershipIndex {
    public static final long MAX_SPATIAL_CHUNKS = 4096L;
    private final Map<ArenaId, ArenaClaim> claims = new HashMap<>();
    private final Map<DimensionKey, Map<ChunkCoordinate, Set<ArenaId>>> buckets = new HashMap<>();

    public synchronized ArenaClaim register(ArenaId id, String ownerInstanceId, ArenaBounds bounds) {
        Objects.requireNonNull(id, "id"); Objects.requireNonNull(bounds, "bounds");
        ArenaClaim candidate = new ArenaClaim(id, ownerInstanceId, bounds);
        if (claims.containsKey(id)) throw new ArenaConflictException("DUPLICATE_ARENA_ID", id, id, "arena id already allocated: " + id);
        ChunkCoordinate first = bounds.minChunk(), last = bounds.maxChunk();
        long width = (long) last.x() - first.x() + 1L, depth = (long) last.z() - first.z() + 1L;
        if (width <= 0 || depth <= 0 || width > MAX_SPATIAL_CHUNKS || depth > MAX_SPATIAL_CHUNKS || width * depth > MAX_SPATIAL_CHUNKS) throw new ArenaConflictException("ARENA_TOO_LARGE", id, null, "spatial footprint exceeds " + MAX_SPATIAL_CHUNKS + " chunk columns");
        Map<ChunkCoordinate, Set<ArenaId>> grid = buckets.computeIfAbsent(bounds.dimension(), ignored -> new HashMap<>());
        for (long cx = first.x(); cx <= last.x(); cx++) for (long cz = first.z(); cz <= last.z(); cz++) {
            Set<ArenaId> occupants = grid.get(new ChunkCoordinate((int) cx, (int) cz));
            if (occupants == null) continue;
            for (ArenaId otherId : occupants) {
                ArenaClaim other = claims.get(otherId);
                if (other != null && other.bounds().overlaps(bounds)) throw new ArenaConflictException("ARENA_OVERLAP", id, otherId, "arena " + id + " overlaps existing " + otherId + " in " + bounds.dimension());
            }
        }
        claims.put(id, candidate);
        for (long cx = first.x(); cx <= last.x(); cx++) for (long cz = first.z(); cz <= last.z(); cz++) grid.computeIfAbsent(new ChunkCoordinate((int) cx, (int) cz), ignored -> new HashSet<>()).add(id);
        return candidate;
    }

    /** Idempotent release: false when already absent. Later spatial index queries cannot observe a removed claim. */
    public synchronized boolean release(ArenaId id) {
        Objects.requireNonNull(id, "id"); ArenaClaim removed = claims.remove(id); if (removed == null) return false;
        ArenaBounds b = removed.bounds(); ChunkCoordinate first = b.minChunk(), last = b.maxChunk();
        Map<ChunkCoordinate, Set<ArenaId>> grid = buckets.get(b.dimension());
        for (long cx = first.x(); cx <= last.x(); cx++) for (long cz = first.z(); cz <= last.z(); cz++) {
            ChunkCoordinate key = new ChunkCoordinate((int) cx, (int) cz); Set<ArenaId> occupants = grid.get(key); if (occupants == null) continue;
            occupants.remove(id); if (occupants.isEmpty()) grid.remove(key);
        }
        if (grid.isEmpty()) buckets.remove(b.dimension());
        return true;
    }

    /** Returns the unique claim whose bounds contain the entity point, or empty for unowned world space. */
    public synchronized Optional<ArenaClaim> ownerAt(DimensionKey dimension, double x, double y, double z) {
        Objects.requireNonNull(dimension, "dimension"); if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) return Optional.empty();
        long bx = (long) Math.floor(x), bz = (long) Math.floor(z);
        Map<ChunkCoordinate, Set<ArenaId>> grid = buckets.get(dimension); if (grid == null) return Optional.empty();
        Set<ArenaId> occupants = grid.get(ChunkCoordinate.fromBlock(bx, bz)); if (occupants == null) return Optional.empty();
        ArenaClaim found = null;
        for (ArenaId id : occupants) { ArenaClaim claim = claims.get(id); if (claim != null && claim.bounds().containsPoint(x, y, z)) { if (found != null) throw new IllegalStateException("ownership overlap invariant violated"); found = claim; } }
        return Optional.ofNullable(found);
    }

    public synchronized List<ArenaClaim> overlapping(ArenaBounds region) {
        Objects.requireNonNull(region, "region"); Map<ChunkCoordinate, Set<ArenaId>> grid = buckets.get(region.dimension()); if (grid == null) return List.of();
        ChunkCoordinate first = region.minChunk(), last = region.maxChunk(); Set<ArenaId> candidates = new HashSet<>();
        for (long cx = first.x(); cx <= last.x(); cx++) for (long cz = first.z(); cz <= last.z(); cz++) { Set<ArenaId> occupants = grid.get(new ChunkCoordinate((int) cx, (int) cz)); if (occupants != null) candidates.addAll(occupants); }
        List<ArenaClaim> result = new ArrayList<>();
        for (ArenaId id : candidates) { ArenaClaim claim = claims.get(id); if (claim != null && claim.bounds().overlaps(region)) result.add(claim); }
        result.sort(Comparator.comparing(claim -> claim.id().toString())); return List.copyOf(result);
    }

    public synchronized Optional<ArenaClaim> get(ArenaId id) { Objects.requireNonNull(id, "id"); return Optional.ofNullable(claims.get(id)); }
    public synchronized List<ArenaClaim> claims() { return claims.values().stream().sorted(Comparator.comparing(c -> c.id().toString())).toList(); }
    public synchronized int size() { return claims.size(); }
}
