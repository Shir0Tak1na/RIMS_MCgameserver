package io.github.shir0tak1na.rims.spike.recovery;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** One file per record: force temp data, atomic rename, then best-effort directory force. */
public final class FileRecoveryStore implements RecoveryStore {
    public static final String EXTENSION = ".rimsrec";
    private final Path directory;

    public FileRecoveryStore(Path directory) {
        this.directory = Objects.requireNonNull(directory, "directory").toAbsolutePath().normalize();
    }

    public Path directory() { return directory; }
    public Path pathFor(UUID recordId) { return directory.resolve(recordId + EXTENSION); }

    @Override public void write(RecoveryRecord record) throws IOException {
        Objects.requireNonNull(record, "record");
        byte[] encoded = RecoveryCodec.encode(record);
        Files.createDirectories(directory);
        Path target = pathFor(record.recordId());
        Path temp = directory.resolve(record.recordId() + EXTENSION + ".tmp");
        boolean moved = false;
        try {
            try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
                ByteBuffer buffer = ByteBuffer.wrap(encoded);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                throw new IOException("RFM-007 store requires same-filesystem atomic rename", unsupported);
            }
            moved = true;
            forceDirectoryBestEffort();
        } finally {
            if (!moved) {
                try { Files.deleteIfExists(temp); } catch (IOException ignored) { }
            }
        }
    }

    @Override public Optional<RecoveryRecord> read(UUID recordId) throws IOException {
        Objects.requireNonNull(recordId, "recordId");
        Path file = pathFor(recordId);
        try {
            long size = Files.size(file);
            if (size > RecoveryRecord.MAX_PAYLOAD_BYTES + 65_536L) throw new RecoveryFormatException("record file too large");
            return Optional.of(RecoveryCodec.decode(Files.readAllBytes(file)));
        } catch (NoSuchFileException absent) {
            return Optional.empty();
        }
    }

    @Override public List<RecoveryRecord> list() throws IOException {
        if (!Files.exists(directory)) return List.of();
        List<RecoveryRecord> records = new ArrayList<>();
        try (DirectoryStream<Path> entries = Files.newDirectoryStream(directory, "*" + EXTENSION)) {
            for (Path entry : entries) {
                if (Files.isRegularFile(entry)) records.add(RecoveryCodec.decode(Files.readAllBytes(entry)));
            }
        }
        records.sort(Comparator.comparing(record -> record.recordId().toString()));
        return List.copyOf(records);
    }

    private void forceDirectoryBestEffort() {
        try (FileChannel channel = FileChannel.open(directory, StandardOpenOption.READ)) {
            channel.force(true);
        } catch (IOException | UnsupportedOperationException unavailable) {
            // Windows does not expose directory fsync through FileChannel; file force + atomic rename still ran.
        }
    }
}
