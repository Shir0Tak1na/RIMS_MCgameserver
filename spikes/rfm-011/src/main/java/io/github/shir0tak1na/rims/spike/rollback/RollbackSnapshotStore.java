package io.github.shir0tak1na.rims.spike.rollback;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

/** Experimental single-baseline file: forced temp write, read-back check, atomic replace. No journal. */
final class RollbackSnapshotStore {
    static final int VERSION = 1;
    static final String FILE_NAME = "rims-rfm011-baseline.nbt";
    private static final long MAX_FILE_BYTES = 16L * 1024 * 1024;

    private RollbackSnapshotStore() {}

    static Path path(MinecraftServer server) { return server.getWorldPath(LevelResource.ROOT).resolve(FILE_NAME); }

    static void write(MinecraftServer server, RollbackSnapshot snapshot) {
        Path target = path(server);
        Path temp = target.resolveSibling(FILE_NAME + ".tmp");
        try {
            CompoundTag root = new CompoundTag();
            root.putInt("version", VERSION);
            root.putString("label", snapshot.label());
            root.putIntArray("min", new int[] {snapshot.region().min().x(), snapshot.region().min().y(), snapshot.region().min().z()});
            root.putIntArray("size", new int[] {snapshot.region().sizeX(), snapshot.region().sizeY(), snapshot.region().sizeZ()});
            root.putString("digest", snapshot.digest());
            ListTag list = new ListTag();
            for (Map.Entry<CellKey, CapturedBlock> e : snapshot.cells().entrySet()) {
                CapturedBlock cell = e.getValue();
                CompoundTag encoded = new CompoundTag();
                encoded.putIntArray("pos", new int[] {e.getKey().x(), e.getKey().y(), e.getKey().z()});
                encoded.putString("state", BlockStateCodec.encodeState(cell.state()));
                if (cell.blockEntity() != null) encoded.put("be", cell.blockEntity());
                list.add(encoded);
            }
            root.put("cells", list);
            NbtIo.writeCompressed(root, temp);
            try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.WRITE)) { channel.force(true); }
            CompoundTag readBack = NbtIo.readCompressed(temp, NbtAccounter.create(MAX_FILE_BYTES));
            if (!readBack.equals(root)) throw new IOException("ROLLBACK_TEMP_READBACK_MISMATCH");
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                throw new IOException("ROLLBACK_ATOMIC_MOVE_UNSUPPORTED", e);
            }
        } catch (IOException e) {
            throw new IllegalStateException("ROLLBACK_PERSIST_FAILED " + e.getMessage(), e);
        }
    }

    static Optional<RollbackSnapshot> read(MinecraftServer server) {
        Path path = path(server);
        if (!Files.isRegularFile(path)) return Optional.empty();
        try {
            if (Files.size(path) > MAX_FILE_BYTES) throw new IllegalArgumentException("ROLLBACK_FILE_TOO_LARGE");
            CompoundTag root = NbtIo.readCompressed(path, NbtAccounter.create(MAX_FILE_BYTES));
            int version = root.getIntOr("version", -1);
            if (version != VERSION) throw new IllegalArgumentException("ROLLBACK_FILE_VERSION_UNSUPPORTED " + version);
            String label = root.getStringOr("label", "");
            int[] min = root.getIntArray("min").orElseThrow(() -> new IllegalArgumentException("ROLLBACK_FILE_MIN_MISSING"));
            int[] size = root.getIntArray("size").orElseThrow(() -> new IllegalArgumentException("ROLLBACK_FILE_SIZE_MISSING"));
            if (min.length != 3 || size.length != 3) throw new IllegalArgumentException("ROLLBACK_FILE_REGION_INVALID");
            RollbackRegion region = RollbackRegion.of(new CellKey(min[0], min[1], min[2]), size[0], size[1], size[2]);
            String digest = root.getStringOr("digest", "");
            ListTag list = root.getListOrEmpty("cells");
            if (list.size() != region.volume()) throw new IllegalArgumentException("ROLLBACK_FILE_CELL_COUNT_INVALID expected=" + region.volume() + " actual=" + list.size());
            TreeMap<CellKey, CapturedBlock> cells = new TreeMap<>();
            for (int i = 0; i < list.size(); i++) {
                Optional<CompoundTag> encodedMaybe = list.getCompound(i);
                if (encodedMaybe.isEmpty()) throw new IllegalArgumentException("ROLLBACK_FILE_CELL_INVALID index=" + i);
                CompoundTag encoded = encodedMaybe.get();
                Optional<int[]> posMaybe = encoded.getIntArray("pos");
                if (posMaybe.isEmpty()) throw new IllegalArgumentException("ROLLBACK_FILE_POS_INVALID index=" + i);
                int[] pos = posMaybe.get();
                if (pos.length != 3) throw new IllegalArgumentException("ROLLBACK_FILE_POS_INVALID index=" + i);
                CellKey key = new CellKey(pos[0], pos[1], pos[2]);
                BlockState state = BlockStateCodec.decodeState(encoded.getStringOr("state", ""));
                CompoundTag be = encoded.contains("be") ? encoded.getCompound("be").orElseThrow(() -> new IllegalArgumentException("ROLLBACK_FILE_BLOCK_ENTITY_INVALID " + key)) : null;
                if (cells.putIfAbsent(key, new CapturedBlock(state, be)) != null) throw new IllegalArgumentException("ROLLBACK_FILE_DUPLICATE_CELL " + key);
            }
            return Optional.of(RollbackSnapshot.fromPersisted(label, region, cells, digest));
        } catch (IOException e) {
            throw new IllegalStateException("ROLLBACK_STORE_READ_FAILED " + e.getMessage(), e);
        }
    }
}
