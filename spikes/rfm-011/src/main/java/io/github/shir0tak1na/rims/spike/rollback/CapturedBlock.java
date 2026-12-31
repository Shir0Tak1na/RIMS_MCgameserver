package io.github.shir0tak1na.rims.spike.rollback;

import java.util.Objects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

final class CapturedBlock {
    private final BlockState state;
    private final CompoundTag blockEntity;
    private final String fingerprint;

    CapturedBlock(BlockState state, CompoundTag blockEntity) {
        this.state = Objects.requireNonNull(state, "state");
        this.blockEntity = blockEntity == null ? null : blockEntity.copy();
        this.fingerprint = BlockStateCodec.fingerprint(this.state, this.blockEntity);
    }

    BlockState state() { return state; }
    CompoundTag blockEntity() { return blockEntity == null ? null : blockEntity.copy(); }
    String fingerprint() { return fingerprint; }
}
