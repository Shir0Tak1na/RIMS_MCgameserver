package io.github.shir0tak1na.rims.spike.recovery;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Versioned binary record format; unknown versions, truncation and trailing bytes are rejected. */
public final class RecoveryCodec {
    private static final int MAGIC = 0x52494D53; // RIMS
    private static final int VERSION = 1;
    private static final int MAX_ENCODED_BYTES = RecoveryRecord.MAX_PAYLOAD_BYTES + 65_536;
    private static final byte[] MAGIC_BYTES = new byte[] {'R', 'I', 'M', 'S'};

    private RecoveryCodec() {}

    public static byte[] encode(RecoveryRecord record) {
        if (record == null) throw new NullPointerException("record");
        try {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream(256 + record.payload().length);
            try (DataOutputStream out = new DataOutputStream(buffer)) {
                out.writeInt(MAGIC);
                out.writeInt(VERSION);
                out.writeUTF(record.recordId().toString());
                out.writeUTF(record.playerId().toString());
                out.writeUTF(record.instanceId());
                out.writeLong(record.createdAtEpochMillis());
                out.writeUTF(record.phase().name());
                out.writeInt(record.restoreAttempts());
                out.writeUTF(record.lastError());
                byte[] payload = record.payload();
                out.writeInt(payload.length);
                out.write(payload);
                out.writeUTF(record.payloadSha256());
            }
            return buffer.toByteArray();
        } catch (IOException impossible) {
            throw new IllegalStateException("in-memory record encoding failed", impossible);
        }
    }

    public static RecoveryRecord decode(byte[] bytes) throws RecoveryFormatException {
        if (bytes == null) throw new RecoveryFormatException("missing record bytes");
        if (bytes.length < 12 || bytes.length > MAX_ENCODED_BYTES) throw new RecoveryFormatException("record length out of range");
        for (int i = 0; i < MAGIC_BYTES.length; i++) {
            if (bytes[i] != MAGIC_BYTES[i]) throw new RecoveryFormatException("bad record magic");
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes))) {
            if (in.readInt() != MAGIC) throw new RecoveryFormatException("bad record magic");
            int version = in.readInt();
            if (version != VERSION) throw new RecoveryFormatException("unsupported record version: " + version);
            UUID recordId = uuid(in.readUTF(), "recordId");
            UUID playerId = uuid(in.readUTF(), "playerId");
            String instanceId = in.readUTF();
            long createdAt = in.readLong();
            RecoveryPhase phase;
            try { phase = RecoveryPhase.valueOf(in.readUTF()); } catch (IllegalArgumentException invalid) { throw new RecoveryFormatException("unknown phase", invalid); }
            int attempts = in.readInt();
            String lastError = in.readUTF();
            int payloadLength = in.readInt();
            if (payloadLength < 0 || payloadLength > RecoveryRecord.MAX_PAYLOAD_BYTES) throw new RecoveryFormatException("payload length out of range");
            byte[] payload = new byte[payloadLength];
            in.readFully(payload);
            String expectedHash = in.readUTF();
            if (in.available() != 0) throw new RecoveryFormatException("trailing bytes after record");
            return RecoveryRecord.fromPersisted(recordId, playerId, instanceId, createdAt, phase, attempts, lastError, payload, expectedHash);
        } catch (RecoveryFormatException invalid) {
            throw invalid;
        } catch (EOFException truncated) {
            throw new RecoveryFormatException("truncated record", truncated);
        } catch (IOException | RuntimeException invalid) {
            throw new RecoveryFormatException("malformed record: " + invalid.getMessage(), invalid);
        }
    }

    private static UUID uuid(String text, String field) throws RecoveryFormatException {
        try {
            UUID value = UUID.fromString(text);
            if (!value.toString().equals(text)) throw new RecoveryFormatException(field + " is not canonical lowercase UUID");
            return value;
        } catch (IllegalArgumentException invalid) {
            throw new RecoveryFormatException("invalid " + field, invalid);
        }
    }
}
