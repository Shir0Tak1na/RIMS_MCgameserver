package io.github.shir0tak1na.rims.spike.lifecycle;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.UUID;
import java.util.zip.CRC32;
import io.github.shir0tak1na.rims.spike.lifecycle.DimensionLeaseProtocol.LeaseRecord;
import io.github.shir0tak1na.rims.spike.lifecycle.DimensionLeaseProtocol.State;

/** Framing/integrity helper only: detects torn/corrupt single records. Does not write or fsync files. */
public final class LeaseJournalCodec {
    private static final int MAGIC = 0x52464A31; private static final int VERSION = 1; private static final int PAYLOAD_MAX = 4096;
    private LeaseJournalCodec() {}
    public static byte[] encode(LeaseRecord r) {
        try { ByteArrayOutputStream payloadBytes = new ByteArrayOutputStream(); DataOutputStream p = new DataOutputStream(payloadBytes);
            p.writeInt(r.formatVersion()); p.writeUTF(r.dimensionKey()); p.writeUTF(r.state().name()); p.writeBoolean(r.instanceId() != null); if (r.instanceId() != null) p.writeUTF(r.instanceId()); p.writeBoolean(r.leaseId() != null); if (r.leaseId() != null) { p.writeLong(r.leaseId().getMostSignificantBits()); p.writeLong(r.leaseId().getLeastSignificantBits()); } p.writeLong(r.generation()); p.writeLong(r.createdAt()); p.writeLong(r.lastHeartbeat()); p.writeLong(r.lastTaskActivity()); p.writeUTF(r.recoveryPhase()); p.writeBoolean(r.cleanupVerified()); p.writeInt(r.activeTasks()); p.flush(); byte[] payload = payloadBytes.toByteArray(); CRC32 crc = new CRC32(); crc.update(payload);
            ByteArrayOutputStream frameBytes = new ByteArrayOutputStream(); DataOutputStream out = new DataOutputStream(frameBytes); out.writeInt(MAGIC); out.writeInt(VERSION); out.writeInt(payload.length); out.write(payload); out.writeLong(crc.getValue()); out.flush(); return frameBytes.toByteArray();
        } catch (IOException e) { throw new IllegalStateException(e); }
    }
    public static LeaseRecord decode(byte[] frame) {
        if (frame == null || frame.length < 20) throw new DimensionLeaseProtocol.ProtocolException("JOURNAL_FRAME_TRUNCATED", "");
        try { DataInputStream in = new DataInputStream(new ByteArrayInputStream(frame));
            if (in.readInt() != MAGIC) throw new DimensionLeaseProtocol.ProtocolException("JOURNAL_FRAME_MAGIC_INVALID", ""); int version = in.readInt(); if (version != VERSION) throw new DimensionLeaseProtocol.ProtocolException("JOURNAL_FRAME_VERSION_UNSUPPORTED", Integer.toString(version)); int len = in.readInt(); if (len < 0 || len > PAYLOAD_MAX || len != frame.length - 20) throw new DimensionLeaseProtocol.ProtocolException("JOURNAL_FRAME_LENGTH_INVALID", "length=" + len); byte[] payload = in.readNBytes(len); long storedCrc = in.readLong(); CRC32 crc = new CRC32(); crc.update(payload); if (crc.getValue() != storedCrc) throw new DimensionLeaseProtocol.ProtocolException("JOURNAL_FRAME_CRC_MISMATCH", "");
            DataInputStream p = new DataInputStream(new ByteArrayInputStream(payload)); int format = p.readInt(); String key = p.readUTF(); State state = State.valueOf(p.readUTF()); String instance = p.readBoolean() ? p.readUTF() : null; UUID lease = p.readBoolean() ? new UUID(p.readLong(), p.readLong()) : null; long gen = p.readLong(), created = p.readLong(), hb = p.readLong(), task = p.readLong(); String phase = p.readUTF(); boolean verified = p.readBoolean(); int tasks = p.readInt(); if (p.read() != -1) throw new DimensionLeaseProtocol.ProtocolException("JOURNAL_FRAME_TRAILING_BYTES", ""); return new LeaseRecord(format, key, state, instance, lease, gen, created, hb, task, phase, verified, tasks);
        } catch (DimensionLeaseProtocol.ProtocolException e) { throw e; } catch (IOException | RuntimeException e) { throw new DimensionLeaseProtocol.ProtocolException("JOURNAL_FRAME_CORRUPT", e.toString()); }
    }
}
