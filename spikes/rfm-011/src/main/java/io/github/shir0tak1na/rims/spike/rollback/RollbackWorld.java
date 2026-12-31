package io.github.shir0tak1na.rims.spike.rollback;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

/** Real-world adapter. Operations must run on the server thread for one overworld. */
final class RollbackWorld {
    private static final int RESET_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;

    private RollbackWorld() {}

    static RollbackSnapshot arm(ServerLevel level, RollbackRegion region, String label) {
        return RollbackSnapshot.capture(label, region, capture(level, region));
    }

    static Map<CellKey, CapturedBlock> capture(ServerLevel level, RollbackRegion region) {
        requireOverworld(level);
        TreeMap<CellKey, CapturedBlock> cells = new TreeMap<>();
        for (CellKey key : region.positions()) {
            if (level.getChunkSource().getChunkNow(key.x() >> 4, key.z() >> 4) == null) throw new IllegalStateException("REGION_CHUNK_NOT_LOADED " + key);
            BlockPos pos = new BlockPos(key.x(), key.y(), key.z());
            BlockState state = level.getBlockState(pos);
            BlockEntity blockEntity = level.getBlockEntity(pos);
            CompoundTag tag = blockEntity == null ? null : blockEntity.saveWithFullMetadata(level.registryAccess());
            cells.put(key, new CapturedBlock(state, tag));
        }
        return cells;
    }

    static List<CellKey> diff(RollbackSnapshot snapshot, ServerLevel level) {
        Map<CellKey, CapturedBlock> current = capture(level, snapshot.region());
        return snapshot.changedCells(fingerprints(current));
    }

    private static Map<CellKey, String> fingerprints(Map<CellKey, CapturedBlock> cells) {
        TreeMap<CellKey, String> result = new TreeMap<>();
        for (Map.Entry<CellKey, CapturedBlock> e : cells.entrySet()) result.put(e.getKey(), e.getValue().fingerprint());
        return result;
    }

    static ResetReport reset(RollbackSnapshot snapshot, ServerLevel level) {
        List<CellKey> before = diff(snapshot, level);
        int attempted = 0;
        for (CellKey key : before) {
            CapturedBlock target = snapshot.cell(key);
            BlockPos pos = new BlockPos(key.x(), key.y(), key.z());
            // Clear first so a same-state block with changed block-entity data is recreated without drops or side effects.
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), RESET_FLAGS);
            if (!level.getBlockState(pos).isAir()) throw new IllegalStateException("ROLLBACK_CLEAR_FAILED " + key);
            attempted++;
            if (!target.state().isAir()) {
                level.setBlock(pos, target.state(), RESET_FLAGS);
                if (!level.getBlockState(pos).equals(target.state())) throw new IllegalStateException("ROLLBACK_STATE_FAILED " + key);
                CompoundTag tag = target.blockEntity();
                if (tag != null) {
                    BlockEntity blockEntity = level.getBlockEntity(pos);
                    if (blockEntity == null) throw new IllegalStateException("ROLLBACK_BLOCK_ENTITY_MISSING " + key);
                    blockEntity.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
                    blockEntity.setChanged();
                    level.sendBlockUpdated(pos, target.state(), target.state(), Block.UPDATE_CLIENTS);
                }
            }
        }
        List<CellKey> remaining = diff(snapshot, level);
        if (!remaining.isEmpty()) throw new IllegalStateException("ROLLBACK_INCOMPLETE remaining=" + remaining.size() + " first=" + remaining.get(0));
        return new ResetReport(before.size(), attempted, remaining);
    }

    private static void requireOverworld(ServerLevel level) {
        if (level.getServer().overworld() != level) throw new IllegalArgumentException("ONLY_OVERWORLD_SUPPORTED");
    }

    record ResetReport(int changedBefore, int attempted, List<CellKey> remaining) {
        ResetReport { remaining = List.copyOf(remaining); }
    }
}
