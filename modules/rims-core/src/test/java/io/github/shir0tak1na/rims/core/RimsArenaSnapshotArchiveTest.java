package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import net.minecraft.nbt.Tag;

/**
 * Drives the real snapshot archive: the NBT file, the version check, the quarantine path, the strict
 * decoder R-002 added, and the round trip of every slot and every progress flag.
 *
 * <p>The payload codec is the string one, so the test exercises the file format itself without
 * bootstrapping the item registry; a non-string slot is the stand-in for "a non-empty item slot that
 * this build cannot read".</p>
 */
class RimsArenaSnapshotArchiveTest {
    private static String[] image(String prefix) {
        String[] image = RimsArenaSnapshotArchive.StringImageCodec.emptyImage();
        // The codec writes "" for an empty slot, so a compared image has to say the same.
        java.util.Arrays.fill(image, "");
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

    /** Every file in the temp dir whose name contains {@code marker}, for the preservation checks. */
    private static List<Path> siblings(Path dir, String marker) throws IOException {
        try (Stream<Path> stream = Files.list(dir)) {
            return stream.filter(path -> path.getFileName().toString().contains(marker)).toList();
        }
    }

    /** Rewrites one slot of the first record as an int, the shape that must not decode. */
    private static void breakFirstSlot(Path file, int slot) throws IOException {
        CompoundTag root = NbtIo.readCompressed(file, NbtAccounter.uncompressedQuota());
        ListTag entries = root.getListOrEmpty("snapshots");
        CompoundTag entry = (CompoundTag) entries.get(0);
        ListTag items = entry.getListOrEmpty("items");
        items.set(slot, IntTag.valueOf(7));
        NbtIo.writeCompressed(root, file);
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
        assertEquals(0, result.rejected());
        assertFalse(result.quarantined());
        assertEquals(List.of("alice", "bob"), loaded.ids());
        assertEquals("uuid-alice", loaded.uuidOf("alice").orElseThrow());
        RimsArenaSnapshotStore.Snapshot<String[]> alice = loaded.snapshot("alice").orElseThrow();
        assertEquals("minecraft:overworld", alice.dimensionId());
        assertEquals(10.5D, alice.x());
        assertEquals(-3.25D, alice.z());
        assertEquals("SURVIVAL", alice.gameMode());
        assertTrue(alice.positionRestored());
        assertEquals(List.of(image("alice-")), List.of(alice.payload()));
        assertFalse(loaded.snapshot("bob").orElseThrow().itemsIsolated());
    }

    /** The ordinary case R-002 must keep working: empty slots stay empty and come back empty. */
    @Test
    void emptySlotsDecodeAsEmptyNotAsAFailure(@TempDir Path dir) {
        Path file = dir.resolve("arena.nbt");
        RimsArenaSnapshotStore<String[]> saved = new RimsArenaSnapshotStore<>();
        saved.captureIfAbsent("alice", snapshot("alice-"));
        assertTrue(archive(file, saved).save());

        RimsArenaSnapshotStore<String[]> loaded = new RimsArenaSnapshotStore<>();
        RimsArenaSnapshotArchive.LoadResult result = archive(file, loaded).load();

        assertEquals(1, result.loaded());
        String[] image = loaded.snapshot("alice").orElseThrow().payload();
        assertEquals("alice-0", image[0]);
        assertEquals("", image[1], "an empty slot decodes as empty");
        assertEquals(RimsArenaSnapshotStore.TOTAL_SLOTS, image.length);
    }

    @Test
    void anArchiveWithoutRecordsLoadsNothing(@TempDir Path dir) {
        Path file = dir.resolve("arena.nbt");
        RimsArenaSnapshotStore<String[]> empty = new RimsArenaSnapshotStore<>();
        assertTrue(archive(file, empty).save());

        RimsArenaSnapshotStore<String[]> loaded = new RimsArenaSnapshotStore<>();
        assertEquals(0, archive(file, loaded).load().loaded());
        assertEquals(0, loaded.size());
    }

    @Test
    void aMissingArchiveIsTheFirstRun(@TempDir Path dir) {
        RimsArenaSnapshotStore<String[]> loaded = new RimsArenaSnapshotStore<>();
        RimsArenaSnapshotArchive.LoadResult result =
                archive(dir.resolve("nothing-here.nbt"), loaded).load();

        assertEquals(0, result.loaded());
        assertFalse(result.quarantined());
        assertTrue(result.describe().contains("no archive yet"), result.describe());
    }

    /** A version this build does not know is moved aside under a name no earlier run can have used. */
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
        assertEquals(1, siblings(dir, ".corrupt-").size());
    }

    @Test
    void aCorruptFileIsQuarantined(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("arena.nbt");
        Files.write(file, new byte[] {1, 2, 3, 4, 5});

        RimsArenaSnapshotStore<String[]> loaded = new RimsArenaSnapshotStore<>();
        RimsArenaSnapshotArchive.LoadResult result = archive(file, loaded).load();

        assertTrue(result.quarantined());
        assertEquals(0, loaded.size());
        assertEquals(1, siblings(dir, ".corrupt-").size());
    }

    /**
     * R-002: a non-empty slot that does not decode rejects the whole record. It must not be turned
     * into an empty slot, must not enter the store, and its raw data must be preserved for diagnosis.
     */
    @Test
    void aNonEmptySlotThatDoesNotDecodeRejectsTheRecord(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("arena.nbt");
        RimsArenaSnapshotStore<String[]> saved = new RimsArenaSnapshotStore<>();
        saved.captureIfAbsent("alice", "uuid-alice", snapshot("alice-"));
        assertTrue(archive(file, saved).save());
        breakFirstSlot(file, 3);

        RimsArenaSnapshotStore<String[]> loaded = new RimsArenaSnapshotStore<>();
        RimsArenaSnapshotArchive.LoadResult result = archive(file, loaded).load();

        assertEquals(1, result.rejected());
        assertEquals(0, result.loaded());
        assertFalse(result.quarantined(), "one bad record is not a broken archive");
        assertEquals(0, loaded.size(), "a refused record must not be restored as an empty backpack");
        List<Path> preserved = siblings(dir, ".rejected-");
        assertEquals(1, preserved.size());
        CompoundTag kept = NbtIo.readCompressed(preserved.get(0), NbtAccounter.uncompressedQuota());
        ListTag entries = kept.getListOrEmpty("snapshots");
        assertEquals(1, entries.size());
        assertEquals("alice", ((CompoundTag) entries.get(0)).getStringOr("player", ""));
        ListTag reasons = kept.getListOrEmpty("reasons");
        assertEquals(1, reasons.size());
        assertTrue(((StringTag) reasons.get(0)).value().contains("slot 3"),
                ((StringTag) reasons.get(0)).value());
    }

    /** One refused record never takes the healthy ones with it. */
    @Test
    void aRejectedRecordDoesNotHideTheOthers(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("arena.nbt");
        RimsArenaSnapshotStore<String[]> saved = new RimsArenaSnapshotStore<>();
        saved.captureIfAbsent("alice", snapshot("alice-"));
        saved.captureIfAbsent("bob", snapshot("bob-"));
        assertTrue(archive(file, saved).save());
        breakFirstSlot(file, 5);

        RimsArenaSnapshotStore<String[]> loaded = new RimsArenaSnapshotStore<>();
        RimsArenaSnapshotArchive.LoadResult result = archive(file, loaded).load();

        assertEquals(1, result.loaded());
        assertEquals(1, result.rejected());
        assertEquals(List.of("bob"), loaded.ids());
    }

    /** A repeated start preserves a second copy instead of overwriting the first one. */
    @Test
    void aRepeatedLoadDoesNotOverwriteThePreservedCopy(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("arena.nbt");
        RimsArenaSnapshotStore<String[]> saved = new RimsArenaSnapshotStore<>();
        saved.captureIfAbsent("alice", snapshot("alice-"));
        assertTrue(archive(file, saved).save());
        breakFirstSlot(file, 3);

        assertEquals(1, archive(file, new RimsArenaSnapshotStore<>()).load().rejected());
        assertEquals(1, archive(file, new RimsArenaSnapshotStore<>()).load().rejected());

        assertEquals(2, siblings(dir, ".rejected-").size(),
                "a second run must not destroy the copy the first run preserved");
    }

    /** An entry that is not shaped like a record at all is skipped, and it is not a rejection. */
    @Test
    void anEntryThatIsNotARecordIsSkipped(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("arena.nbt");
        RimsArenaSnapshotStore<String[]> saved = new RimsArenaSnapshotStore<>();
        saved.captureIfAbsent("alice", snapshot("alice-"));
        assertTrue(archive(file, saved).save());

        CompoundTag root = NbtIo.readCompressed(file, NbtAccounter.uncompressedQuota());
        ListTag entries = root.getListOrEmpty("snapshots");
        CompoundTag shapeless = new CompoundTag();
        shapeless.putString("player", "broken");
        entries.add(shapeless);
        NbtIo.writeCompressed(root, file);

        RimsArenaSnapshotStore<String[]> loaded = new RimsArenaSnapshotStore<>();
        RimsArenaSnapshotArchive.LoadResult result = archive(file, loaded).load();

        assertEquals(1, result.loaded());
        assertEquals(1, result.skipped());
        assertEquals(0, result.rejected());
        assertEquals(List.of("alice"), loaded.ids());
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
        assertEquals(0, archive(file, afterRemove).load().loaded(),
                "a completed restore leaves no record");
    }

    /** A decoded image is either complete or refused; there is no third state. */
    @Test
    void aDecodeIsEitherAnImageOrAReason() {
        RimsArenaSnapshotArchive.Decoded<String[]> ok =
                RimsArenaSnapshotArchive.Decoded.ok(new String[] {"a"});
        RimsArenaSnapshotArchive.Decoded<String[]> refused =
                RimsArenaSnapshotArchive.Decoded.rejected("nope");

        assertTrue(ok.ok());
        assertNotNull(ok.image());
        assertFalse(refused.ok());
        assertTrue(refused.problem().contains("nope"));
    }
}
