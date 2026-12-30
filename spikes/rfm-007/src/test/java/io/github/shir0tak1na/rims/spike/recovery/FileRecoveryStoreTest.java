package io.github.shir0tak1na.rims.spike.recovery;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileRecoveryStoreTest {
    @TempDir Path temp;
    private static final UUID PLAYER = UUID.fromString("1334961f-2909-4ef9-ae72-260213eccb23");

    private RecoveryRecord record(int id, RecoveryPhase phase) {
        return RecoveryRecord.capture(new UUID(0, id), PLAYER, "rims:bridge/probe", 100L + id, ("payload-" + id).getBytes(StandardCharsets.UTF_8)).withPhase(phase);
    }

    @Test void missingDirectoryIsReadOnlyAndReportsEmpty() throws Exception {
        Path dir = temp.resolve("not-created");
        FileRecoveryStore store = new FileRecoveryStore(dir);
        assertTrue(store.list().isEmpty());
        assertTrue(store.read(new UUID(0, 1)).isEmpty());
        assertFalse(Files.exists(dir));
    }

    @Test void writesReadsListsSortedAndOverwritesAtomically() throws Exception {
        Path dir = temp.resolve("records");
        FileRecoveryStore writer = new FileRecoveryStore(dir);
        writer.write(record(3, RecoveryPhase.ARMED));
        writer.write(record(1, RecoveryPhase.PERSISTED));
        writer.write(record(2, RecoveryPhase.RESTORING));
        FileRecoveryStore freshReader = new FileRecoveryStore(dir);
        List<RecoveryRecord> all = freshReader.list();
        assertEquals(List.of(new UUID(0, 1), new UUID(0, 2), new UUID(0, 3)), all.stream().map(RecoveryRecord::recordId).toList());
        for (RecoveryRecord expected : all) {
            RecoveryRecord decoded = freshReader.read(expected.recordId()).orElseThrow();
            assertEquals(expected.phase(), decoded.phase());
            assertArrayEquals(expected.payload(), decoded.payload());
            assertEquals(expected.payloadSha256(), decoded.payloadSha256());
        }
        RecoveryRecord updated = record(2, RecoveryPhase.ARMED).beginRestoreAttempt().withPhase(RecoveryPhase.RESTORED);
        writer.write(updated);
        RecoveryRecord reread = writer.read(updated.recordId()).orElseThrow();
        assertEquals(RecoveryPhase.RESTORED, reread.phase());
        assertEquals(1, reread.restoreAttempts());
        try (var files = Files.list(dir)) {
            assertEquals(3, files.count());
        }
        assertFalse(Files.exists(dir.resolve(updated.recordId() + FileRecoveryStore.EXTENSION + ".tmp")));
        assertEquals(3, writer.list().size());
    }

    @Test void detectsTruncatedTamperedAndMissingRecordFiles() throws Exception {
        Path dir = temp.resolve("corrupt");
        FileRecoveryStore store = new FileRecoveryStore(dir);
        RecoveryRecord first = record(10, RecoveryPhase.ARMED);
        store.write(first);
        Path file = store.pathFor(first.recordId());
        byte[] valid = Files.readAllBytes(file);
        Files.write(file, java.util.Arrays.copyOf(valid, valid.length - 3));
        assertThrows(RecoveryFormatException.class, () -> store.read(first.recordId()));
        byte[] flipped = valid.clone(); flipped[flipped.length - 8] ^= 1;
        Files.write(file, flipped);
        assertThrows(RecoveryFormatException.class, () -> store.read(first.recordId()));
        Files.delete(file);
        assertTrue(store.read(first.recordId()).isEmpty());
        assertTrue(store.list().isEmpty());
    }
}
