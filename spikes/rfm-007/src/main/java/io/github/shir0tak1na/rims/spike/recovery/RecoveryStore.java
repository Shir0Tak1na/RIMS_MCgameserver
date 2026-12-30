package io.github.shir0tak1na.rims.spike.recovery;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Durable record boundary; implementations must make each record update atomic and durable before returning. */
public interface RecoveryStore {
    void write(RecoveryRecord record) throws IOException;
    Optional<RecoveryRecord> read(UUID recordId) throws IOException;
    List<RecoveryRecord> list() throws IOException;
}
