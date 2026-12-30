package io.github.shir0tak1na.rims.spike.recovery;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Delegates to the real durable file store, with deterministic faults at chosen calls. */
final class FaultyStore implements RecoveryStore {
    final FileRecoveryStore delegate;
    int writes;
    int failAtWrite = -1;
    RecoveryPhase failOnPhase;
    int afterWriteOrdinal = -1;
    Runnable afterWrite;

    FaultyStore(FileRecoveryStore delegate) { this.delegate = delegate; }
    @Override public void write(RecoveryRecord record) throws IOException {
        int ordinal = ++writes;
        if (ordinal == failAtWrite) throw new IOException("injected persistence failure at write " + ordinal);
        if (record.phase() == failOnPhase) throw new IOException("injected persistence failure for phase " + record.phase());
        delegate.write(record);
        if (ordinal == afterWriteOrdinal && afterWrite != null) afterWrite.run();
    }
    @Override public Optional<RecoveryRecord> read(UUID recordId) throws IOException { return delegate.read(recordId); }
    @Override public List<RecoveryRecord> list() throws IOException { return delegate.list(); }
}
