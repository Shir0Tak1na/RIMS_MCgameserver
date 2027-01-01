package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Drives the real snapshot archive: the NBT file, the version check, the quarantine path and the
 * round trip of every slot and every progress flag.
 *
 * <p>The payload codec is the string one, so the test exercises the file format itself without
 * bootstrapping the item registry; the item codec is the same shape over {@code ItemStack}.</p>
 */
class RimsArenaSnapshotArchiveTest {
    private static String[] image(String prefix) {
        String[] image = new String[RimsArenaSnapshotStore.TOTAL_SLOTS];
        Arrays.fill(image, "");
        for (int slot = 0; slot < image.length; slot += 7) {
            image[slot] = prefix + slot;
        }
        return image;
    }

    private static RimsArenaSnapshotStore.Snapshot<String[]> snapshot(String prefix) {
        return new RimsArenaSnapshotStore.Snapshot<>("minecraft:overworld", 10.5D, 64.0D, -3.25D,
                90.0F, 12.0F, "SURVIVAL", image(prefix));
    }

    private static RimsArenaSnapshotArchive<String[]> archive(Path file,
            RimsArenaSnapshotStore<String[]> store) {
        return new RimsArenaSnapshotArchive<>(file, new RimsArenaSnapshotArchive.StringImageCodec(),
                store);
    }

    @Test
    void aSavedArchiveComesBackWithEverySlotAndProgressFlag(@TempDir Path dir) {
        Path file = dir.resolve("arena.nbt");
        RimsArenaSnapshotStore<String[]> saved = new RimsArenaSnapshotStore<>();
        saved.captureIfAbsent("alice", "uuid-alice", snapshot("alice-").withPositionRestored(true));
        saved.captureIfAbsent("bob", "uuid-bob", snapshot("bob-").withItemsIsolated(false));
        assertTrue(archive(file, saved).save());

        RimsArenaSnapshotStore<String[]> loaded = new RimsArenaSnapshotStore<>();
        RimsArenaSnapshotArchive.LoadResult result = archive(file, loaded).load();

        assertEquals(2, result.loaded());
        assertEquals(0, result.skipped());
        assertFalse(result.quarantined());
        assertEquals(java.util.List.of("alice", "bob"), loaded.ids());
        assertEquals("uuid-alice", loaded.uuidOf("alice").orElseThrow());
        RimsArenaSnapshotStore.Snapshot<String[]> alice = loaded.snapshot("alice").orElseThrow();
        assertEquals("minecraft:overworld", alice.dimensionId());
        assertEquals(10.5D, alice.x());
        assertEquals(64.0D, alice.y());
        assertEquals(-3.25D, alice.z());
        assertEquals(90.0F, alice.yaw());
        assertEquals(12.0F, alice.pitch());
        assertEquals("SURVIVAL", alice.gameMode());
        assertTrue(alice.positionRestored());
        assertFalse(alice.gameModeRestored());
        assertNotEquals(RimsArenaSnapshotStore.Phase.ISOLATED, alice.phase());
        assertEquals(Arrays.asList(image("alice-")), java.util.List.of(alice.payload()));
        RimsArenaSnapshotStore.Snapshot<String[]> bob = loaded.snapshot("bob").orElseThrow();
        assertFalse(bob.itemsIsolated());
        assertEquals(RimsArenaSnapshotStore.Phase.CAPTURED, bob.phase());
    }

    @Test
    void anArchiveWithoutRecordsLoadsNothing(@TempDir Path dir) {
        Path file = dir.resolve("arena.nbt");
        RimsArenaSnapshotStore<String[]> empty = new RimsArenaSnapshotStore<>();
        assertTrue(archive(file, empty).save());

        RimsArenaSnapshotStore<String[]> loaded = new RimsArenaSnapshotStore<>();
        RimsArenaSnapshotArchive.LoadResult result = archive(file, loaded).load();

        assertEquals(0, result.loaded());
        assertEquals(0, loaded.size());
    }

    /** A missing file is the first run, not an error: nothing is quarantined and nothing is logged as lost. */
    @Test
    void aMissingArchiveIsTheFirstRun(@TempDir Path dir) {
        RimsArenaSnapshotStore<String[]> loaded = new RimsArenaSnapshotStore<>();
        RimsArenaSnapshotArchive.LoadResult result =
                archive(dir.resolve("nothing-here.nbt"), loaded).load();

        assertEquals(0, result.loaded());
        assertFalse(result.quarantined());
        assertTrue(result.describe().contains("no archive yet"), result.describe());
    }

    /** A version this build does not know is moved aside, never guessed at. */
    @Test
    void aForeignVersionIsQuarantined(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("arena.nbt");
        CompoundTag root = new CompoundTag();
        root.putInt("version", RimsArenaSnapshotArchive.FORMAT_VERSION + 1);
        root.put("snapshots", new ListTag());
        NbtIo.writeCompressed(root, file);

        RimsArenaSnapshotStore<String[]> loaded = new RimsArenaSnapshotStore<>();
        RimsArenaSnapshotArchive.LoadResult result = archive(file, loaded).load();

        assertTrue(result.quarantined());
        assertEquals(0, result.loaded());
        assertFalse(Files.exists(file));
        assertTrue(Files.exists(dir.resolve(RimsArenaSnapshotArchive.FILE_NAME + ".corrupt"))
                || Files.exists(dir.resolve("arena.nbt.corrupt")));
    }

    /** Garbage on disk is quarantined too, so the next run starts clean instead of failing again. */
    @Test
    void aCorruptFileIsQuarantined(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("arena.nbt");
        Files.write(file, new byte[] {1, 2, 3, 4, 5});

        RimsArenaSnapshotStore<String[]> loaded = new RimsArenaSnapshotStore<>();
        RimsArenaSnapshotArchive.LoadResult result = archive(file, loaded).load();

        assertTrue(result.quarantined());
        assertEquals(0, loaded.size());
    }

    /** One entry whose image is not 41 slots is skipped; the other records still load. */
    @Test
    void anEntryWithTheWrongSlotCountIsSkipped(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("arena.nbt");
        RimsArenaSnapshotStore<String[]> saved = new RimsArenaSnapshotStore<>();
        saved.captureIfAbsent("alice", snapshot("alice-"));
        assertTrue(archive(file, saved).save());

        CompoundTag root = NbtIo.readCompressed(file, net.minecraft.nbt.NbtAccounter.uncompressedQuota());
        ListTag entries = root.getListOrEmpty("snapshots");
        CompoundTag broken = new CompoundTag();
        broken.putString("player", "broken");
        broken.putString("dimension", "minecraft:overworld");
        broken.putString("gameMode", "SURVIVAL");
        ListTag shortImage = new ListTag();
        shortImage.add(StringTag.valueOf("only-one"));
        broken.put("items", shortImage);
        entries.add(broken);
        NbtIo.writeCompressed(root, file);

        RimsArenaSnapshotStore<String[]> loaded = new RimsArenaSnapshotStore<>();
        RimsArenaSnapshotArchive.LoadResult result = archive(file, loaded).load();

        assertEquals(1, result.loaded());
        assertEquals(1, result.skipped());
        assertFalse(result.quarantined());
        assertEquals(java.util.List.of("alice"), loaded.ids());
    }

    /** Every store change is persisted, which is what makes an interrupted restore resumable. */
    @Test
    void theStoreListenerWritesEveryChange(@TempDir Path dir) {
        Path file = dir.resolve("arena.nbt");
        RimsArenaSnapshotStore<String[]> store = new RimsArenaSnapshotStore<>();
        RimsArenaSnapshotArchive<String[]> archive = archive(file, store);
        store.onChanged(archive::save);

        store.captureIfAbsent("alice", snapshot("alice-"));
        assertTrue(Files.exists(file), "a capture must reach the disk");
        RimsArenaSnapshotStore<String[]> afterCapture = new RimsArenaSnapshotStore<>();
        assertEquals(1, archive(file, afterCapture).load().loaded());

        store.markPositionRestored("alice");
        RimsArenaSnapshotStore<String[]> afterMark = new RimsArenaSnapshotStore<>();
        archive(file, afterMark).load();
        assertTrue(afterMark.snapshot("alice").orElseThrow().positionRestored(),
                "a progress mark must reach the disk");

        store.remove("alice");
        RimsArenaSnapshotStore<String[]> afterRemove = new RimsArenaSnapshotStore<>();
        assertEquals(0, archive(file, afterRemove).load().loaded(), "a completed restore leaves no record");
    }
}
