package io.github.shir0tak1na.rims.spike.arena;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ArenaOwnershipIndexTest {
    private static final DimensionKey OVERWORLD = DimensionKey.parse("minecraft:overworld");
    private static final DimensionKey NETHER = DimensionKey.parse("minecraft:the_nether");
    private static ArenaId id(String path) { return new ArenaId("rims-test", path); }
    private static ArenaBounds box(long x0, long y0, long z0, long x1, long y1, long z1) { return ArenaBounds.ofInclusive(OVERWORLD, x0, y0, z0, x1, y1, z1); }

    @Test void inclusiveFactoryProducesHalfOpenBoundsAndRejectsBadOrOverflow() {
        ArenaBounds b = ArenaBounds.ofInclusive(OVERWORLD, 0, 0, 0, 15, 15, 15);
        assertEquals(16, b.maxExclusiveX());
        assertTrue(b.containsBlock(0, 0, 0)); assertTrue(b.containsBlock(15, 15, 15)); assertFalse(b.containsBlock(16, 0, 0));
        assertEquals(new ChunkCoordinate(0,0), b.minChunk()); assertEquals(new ChunkCoordinate(0,0), b.maxChunk());
        assertThrows(IllegalArgumentException.class, () -> box(1,0,0,0,0,0));
        assertThrows(ArithmeticException.class, () -> ArenaBounds.ofInclusive(OVERWORLD,0,0,0,Long.MAX_VALUE,0,0));
        assertThrows(NullPointerException.class, () -> new ArenaBounds(null,0,0,0,1,1,1));
        assertThrows(IllegalArgumentException.class, () -> DimensionKey.parse("NoNamespace"));
        assertThrows(IllegalArgumentException.class, () -> new ArenaId("rims test","bad space"));
    }

    @Test void negativeChunkMappingUsesFloorDivision() {
        assertEquals(new ChunkCoordinate(-1,-1), ChunkCoordinate.fromBlock(-1,-1));
        assertEquals(new ChunkCoordinate(-1,-1), ChunkCoordinate.fromBlock(-16,-16));
        assertEquals(new ChunkCoordinate(-2,-2), ChunkCoordinate.fromBlock(-17,-17));
        assertEquals(new ChunkCoordinate(0,0), ChunkCoordinate.fromBlock(0,0));
        assertEquals(new ChunkCoordinate(1,1), ChunkCoordinate.fromBlock(16,16));
        ArenaBounds negative = ArenaBounds.ofInclusive(OVERWORLD,-17,-20,-1,-1,-1,-1);
        assertTrue(negative.containsBlock(-17,-20,-1)); assertTrue(negative.containsBlock(-1,-1,-1));
        assertFalse(negative.containsBlock(0,-1,-1)); assertEquals(new ChunkCoordinate(-2,-1), negative.minChunk());
    }

    @Test void exactOverlapIsHalfOpenAndDimensionScoped() {
        ArenaBounds a = box(0,0,0,15,15,15);
        assertFalse(a.overlaps(box(16,0,0,31,15,15)), "touching face is not overlap");
        assertFalse(a.overlaps(box(0,16,0,15,31,15)), "touching y face is not overlap");
        assertTrue(a.overlaps(box(15,15,15,30,30,30)), "shared corner block overlaps");
        assertTrue(a.overlaps(box(-1,0,0,0,15,15)), "one block penetration");
        assertFalse(a.overlaps(ArenaBounds.ofInclusive(NETHER,0,0,0,15,15,15)), "different dimension is isolated");
        assertFalse(a.overlaps(box(0,-10,0,15,-1,15)), "different y slab no overlap");
    }

    @Test void registersAndResolvesInsideBoundaryOutsideAndUnloaded() {
        ArenaOwnershipIndex index = new ArenaOwnershipIndex();
        ArenaClaim claim = index.register(id("a"), "instance-alpha", box(0,64,0,15,79,15));
        assertEquals("instance-alpha", claim.ownerInstanceId());
        assertEquals(claim, index.ownerAt(OVERWORLD, 0.0,64.0,0.0).orElseThrow());
        assertEquals(claim, index.ownerAt(OVERWORLD,15.999,79.999,15.999).orElseThrow());
        assertTrue(index.ownerAt(OVERWORLD,16.0,70,0).isEmpty(), "half-open max boundary outside");
        assertTrue(index.ownerAt(OVERWORLD,0,63.999,0).isEmpty());
        assertTrue(index.ownerAt(NETHER,5,70,5).isEmpty(), "same coordinates other dimension unowned");
        assertTrue(index.ownerAt(OVERWORLD,Double.NaN,70,0).isEmpty());
        assertEquals(1,index.size());
    }

    @Test void negativeWorldQueryAndBoundaryOwnership() {
        ArenaOwnershipIndex index = new ArenaOwnershipIndex();
        ArenaClaim claim = index.register(id("negative"), "instance-neg", ArenaBounds.ofInclusive(OVERWORLD,-33,-64,-17,-17,-40,-1));
        assertEquals(claim,index.ownerAt(OVERWORLD,-17.0,-40.0,-1.0).orElseThrow());
        assertTrue(index.ownerAt(OVERWORLD,-16.0,-40,-1).isEmpty(),"max inclusive -17 becomes exclusive boundary -16");
        assertTrue(index.ownerAt(OVERWORLD,-17.0,-39.0,-1).isEmpty(),"max inclusive -40 becomes exclusive boundary -39");
        assertEquals(claim,index.ownerAt(OVERWORLD,-17.1,-39.9,-1.1).orElseThrow(),"floor puts -17.1 block -18 inside");
        assertEquals(claim,index.ownerAt(OVERWORLD,-33.0,-64.0,-17.0).orElseThrow());
    }

    @Test void rejectsExactOverlapsAcrossChunkBoundariesAndLeavesIndexUnchanged() {
        ArenaOwnershipIndex index = new ArenaOwnershipIndex();
        ArenaClaim existing = index.register(id("a"), "alpha", box(0,0,0,31,31,31));
        ArenaConflictException conflict = assertThrows(ArenaConflictException.class, () -> index.register(id("b"), "beta", box(31,15,15,47,40,40)));
        assertEquals("ARENA_OVERLAP", conflict.code()); assertEquals(id("b"), conflict.requested()); assertEquals(Optional.of(id("a")), conflict.existing());
        assertTrue(index.get(id("b")).isEmpty()); assertEquals(List.of(existing), index.claims());
        assertEquals(Optional.empty(), index.ownerAt(OVERWORLD,47,15,15));
    }

    @Test void adjacentArenasCoexistAndOwnershipSwitchesExactlyAtBoundary() {
        ArenaOwnershipIndex index = new ArenaOwnershipIndex();
        ArenaClaim a = index.register(id("a"), "alpha", box(0,0,0,15,31,15));
        ArenaClaim b = index.register(id("b"), "beta", box(16,0,0,31,31,15));
        assertEquals(a,index.ownerAt(OVERWORLD,15.99,10,10).orElseThrow());
        assertEquals(b,index.ownerAt(OVERWORLD,16.0,10,10).orElseThrow());
        assertTrue(index.ownerAt(OVERWORLD,32,10,10).isEmpty());
        assertEquals(List.of(a),index.overlapping(box(-10,0,0,0,31,15)));
        assertTrue(index.overlapping(box(16,32,0,20,40,10)).isEmpty(),"chunk overlap but y space disjoint");
    }

    @Test void differentDimensionsDoNotConflictEvenWithSameBoundsAndIdNames() {
        ArenaOwnershipIndex index = new ArenaOwnershipIndex();
        ArenaClaim over = index.register(id("over"), "instance-a", box(0,0,0,15,15,15));
        ArenaClaim nether = index.register(id("nether"), "instance-b", ArenaBounds.ofInclusive(NETHER,0,0,0,15,15,15));
        assertEquals(over,index.ownerAt(OVERWORLD,5,5,5).orElseThrow()); assertEquals(nether,index.ownerAt(NETHER,5,5,5).orElseThrow());
        assertEquals(List.of(over),index.overlapping(box(0,0,0,15,15,15)));
        assertEquals(2,index.size());
    }

    @Test void duplicateIdRejectedEvenIfFootprintDisjoint() {
        ArenaOwnershipIndex index = new ArenaOwnershipIndex();
        index.register(id("same"), "alpha", box(0,0,0,15,15,15));
        ArenaConflictException conflict = assertThrows(ArenaConflictException.class, () -> index.register(id("same"), "beta", box(100,0,0,115,15,15)));
        assertEquals("DUPLICATE_ARENA_ID", conflict.code()); assertEquals(1,index.size());
        assertEquals("alpha",index.get(id("same")).orElseThrow().ownerInstanceId());
    }

    @Test void spatialQueryFindsOnlyExactIntersectorsInStableOrder() {
        ArenaOwnershipIndex index = new ArenaOwnershipIndex();
        index.register(id("z"), "inst-z", box(-40,0,-40,-25,10,-25));
        index.register(id("a"), "inst-a", box(-24,0,-24,-9,10,-9));
        index.register(id("m"), "inst-m", box(-100,0,20,-80,10,40));
        List<ArenaClaim> found = index.overlapping(box(-30,-5,-30,-5,20,-5));
        assertEquals(List.of("rims-test:a","rims-test:z"),found.stream().map(c->c.id().toString()).toList());
        assertTrue(index.overlapping(box(0,0,0,5,5,5)).isEmpty());
    }

    @Test void releaseIsIdempotentFreesFootprintAndLeavesUnrelatedClaims() {
        ArenaOwnershipIndex index = new ArenaOwnershipIndex();
        index.register(id("a"), "alpha", box(0,0,0,15,15,15));
        index.register(id("b"), "beta", box(16,0,0,31,15,15));
        assertTrue(index.release(id("a"))); assertFalse(index.release(id("a")));
        assertTrue(index.ownerAt(OVERWORLD,5,5,5).isEmpty()); assertEquals(id("b"),index.ownerAt(OVERWORLD,20,5,5).orElseThrow().id());
        assertEquals(1,index.size());
        assertTrue(index.overlapping(box(0,0,0,15,15,15)).isEmpty());
        assertEquals("replacement",index.register(id("a"),"replacement",box(0,0,0,15,15,15)).ownerInstanceId());
        assertThrows(ArenaConflictException.class, () -> index.register(id("c"),"gamma",box(0,0,0,15,15,15)));
        index.release(id("b")); index.release(id("a")); assertEquals(0,index.size()); assertTrue(index.claims().isEmpty());
    }

    @Test void boundsFootprintCapRejectsHugeSpatialRegistration() {
        ArenaOwnershipIndex index = new ArenaOwnershipIndex();
        ArenaConflictException tooBig = assertThrows(ArenaConflictException.class, () -> index.register(id("huge"),"alpha",box(0,0,0,65535,10,65535)));
        assertEquals("ARENA_TOO_LARGE",tooBig.code()); assertEquals(0,index.size());
        assertThrows(IllegalArgumentException.class, () -> index.register(id("badOwner"),"bad\nowner",box(0,0,0,1,1,1)));
        assertThrows(NullPointerException.class, () -> index.register(null,"alpha",box(0,0,0,1,1,1)));
        assertThrows(NullPointerException.class, () -> index.register(id("x"),"alpha",null));
    }
}
