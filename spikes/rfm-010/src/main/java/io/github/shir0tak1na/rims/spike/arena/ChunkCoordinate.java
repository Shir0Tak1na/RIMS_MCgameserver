package io.github.shir0tak1na.rims.spike.arena;
/** Chunk column coordinate using floor division: block -1 belongs to chunk -1, block -16 to -1, block -17 to -2. */
public record ChunkCoordinate(int x, int z) {
    public static ChunkCoordinate fromBlock(long blockX, long blockZ) {
        return new ChunkCoordinate(Math.toIntExact(Math.floorDiv(blockX, 16L)), Math.toIntExact(Math.floorDiv(blockZ, 16L)));
    }
}
