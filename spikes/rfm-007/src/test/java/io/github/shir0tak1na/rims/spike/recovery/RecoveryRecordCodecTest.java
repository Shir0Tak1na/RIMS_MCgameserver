package io.github.shir0tak1na.rims.spike.recovery;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RecoveryRecordCodecTest {
    private static final UUID RECORD = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final UUID PLAYER = UUID.fromString("1334961f-2909-4ef9-ae72-260213eccb23");

    @Test void roundTripsEveryPhaseAndBinaryPayload() throws Exception {
        byte[] payload = new byte[] {0, 1, 2, -1, 65, 66, 67};
        for (RecoveryPhase phase : RecoveryPhase.values()) {
            RecoveryRecord record = RecoveryRecord.capture(RECORD, PLAYER, "rims:bridge/probe", 123456789L, payload)
                    .beginRestoreAttempt().withPhase(phase).withError("中文诊断");
            RecoveryRecord decoded = RecoveryCodec.decode(RecoveryCodec.encode(record));
            assertEquals(RECORD, decoded.recordId());
            assertEquals(PLAYER, decoded.playerId());
            assertEquals("rims:bridge/probe", decoded.instanceId());
            assertEquals(123456789L, decoded.createdAtEpochMillis());
            assertEquals(phase, decoded.phase());
            assertEquals(1, decoded.restoreAttempts());
            assertEquals("中文诊断", decoded.lastError());
            assertArrayEquals(payload, decoded.payload());
            assertEquals(record.payloadSha256(), decoded.payloadSha256());
        }
    }

    @Test void payloadIsDefensivelyCopiedAndHashCoversEveryByte() {
        byte[] input = "ORIGINAL".getBytes(StandardCharsets.UTF_8);
        RecoveryRecord record = RecoveryRecord.capture(RECORD, PLAYER, "instance", 7L, input);
        input[0] = 'X';
        assertEquals("ORIGINAL", new String(record.payload(), StandardCharsets.UTF_8));
        byte[] output = record.payload(); output[0] = 'Y';
        assertEquals("ORIGINAL", new String(record.payload(), StandardCharsets.UTF_8));
        RecoveryRecord changed = RecoveryRecord.capture(RECORD, PLAYER, "instance", 7L, "ORIGINAO".getBytes(StandardCharsets.UTF_8));
        assertNotEquals(record.payloadSha256(), changed.payloadSha256());
        assertEquals(64, record.payloadSha256().length());
        assertEquals(record.payloadSha256(), record.withPhase(RecoveryPhase.ARMED).payloadSha256());
        assertEquals("", RecoveryRecord.capture(RECORD, PLAYER, "instance", 0L, new byte[0]).lastError());
        assertEquals(RecoveryPhase.CAPTURED, record.phase());
        assertEquals(RecoveryPhase.ARMED, record.withPhase(RecoveryPhase.ARMED).phase());
        assertEquals(0, record.restoreAttempts());
    }

    @Test void validatesRecordBoundsAndTruncatesDiagnostics() {
        byte[] ok = new byte[] {1};
        assertThrows(NullPointerException.class, () -> RecoveryRecord.capture(null, PLAYER, "i", 1, ok));
        assertThrows(NullPointerException.class, () -> RecoveryRecord.capture(RECORD, null, "i", 1, ok));
        assertThrows(NullPointerException.class, () -> RecoveryRecord.capture(RECORD, PLAYER, "i", 1, null));
        for (String bad : new String[] {"", "   ", "a\nb", "x".repeat(129)}) assertThrows(IllegalArgumentException.class, () -> RecoveryRecord.capture(RECORD, PLAYER, bad, 1, ok));
        assertThrows(IllegalArgumentException.class, () -> RecoveryRecord.capture(RECORD, PLAYER, "i", -1, ok));
        assertThrows(IllegalArgumentException.class, () -> RecoveryRecord.capture(RECORD, PLAYER, "i", 1, new byte[RecoveryRecord.MAX_PAYLOAD_BYTES + 1]));
        assertEquals(512, RecoveryRecord.capture(RECORD, PLAYER, "i", 1, ok).withFailure("e".repeat(900)).lastError().length());
        assertEquals(RecoveryPhase.RECOVERY_REQUIRED, RecoveryRecord.capture(RECORD, PLAYER, "i", 1, ok).withFailure("boom").phase());
        assertEquals("boom", RecoveryRecord.capture(RECORD, PLAYER, "i", 1, ok).withFailure("boom").lastError());
        assertEquals(512, RecoveryRecord.capture(RECORD, PLAYER, "i", 1, ok).withError("e".repeat(513)).lastError().length());
    }

    @Test void markerIsStrictAndRoundTripsCanonicalUuid() {
        String marker = RecoveryMarker.encode(RECORD);
        assertEquals(Optional.of(RECORD), RecoveryMarker.parse(marker));
        for (String bad : new String[] {null, "", marker + "x", marker.toUpperCase(), marker + "\n", "rims-recovery/v1:not-a-uuid",
                "RIMS-recovery/v1:" + RECORD, "rims-recovery/v1:00000000000040008000000000000001"}) {
            assertEquals(Optional.empty(), RecoveryMarker.parse(bad), String.valueOf(bad));
        }
        assertThrows(NullPointerException.class, () -> RecoveryMarker.encode(null));
    }

    @Test void codecRejectsWrongMagicVersionTrailingBytesAndTruncation() throws Exception {
        RecoveryRecord record = RecoveryRecord.capture(RECORD, PLAYER, "instance", 7L, "payload".getBytes(StandardCharsets.UTF_8));
        byte[] encoded = RecoveryCodec.encode(record);
        byte[] magic = encoded.clone(); magic[0] ^= 1; assertFormat(() -> RecoveryCodec.decode(magic), "magic");
        byte[] version = encoded.clone(); version[7] = 2; assertFormat(() -> RecoveryCodec.decode(version), "version");
        byte[] trailing = new byte[encoded.length + 1]; System.arraycopy(encoded, 0, trailing, 0, encoded.length); assertFormat(() -> RecoveryCodec.decode(trailing), "trailing");
        for (int length : new int[] {0, 3, 12, encoded.length - 1, encoded.length - 20}) {
            byte[] truncated = java.util.Arrays.copyOf(encoded, length);
            assertThrows(RecoveryFormatException.class, () -> RecoveryCodec.decode(truncated), "length " + length);
        }
        assertThrows(RecoveryFormatException.class, () -> RecoveryCodec.decode(null));
    }

    @Test void codecRejectsPayloadTamperingAndStoredHashTampering() throws Exception {
        RecoveryRecord record = RecoveryRecord.capture(RECORD, PLAYER, "instance", 7L, "UNIQUE-PAYLOAD".getBytes(StandardCharsets.UTF_8));
        byte[] encoded = RecoveryCodec.encode(record);
        byte[] needle = "UNIQUE-PAYLOAD".getBytes(StandardCharsets.UTF_8);
        int offset = indexOf(encoded, needle); assertTrue(offset > 0);
        encoded[offset] ^= 1;
        assertFormat(() -> RecoveryCodec.decode(encoded), "SHA-256 mismatch");
        RecoveryRecord strict = RecoveryRecord.capture(RECORD, PLAYER, "instance", 7L, "payload".getBytes(StandardCharsets.UTF_8));
        assertThrows(RecoveryFormatException.class, () -> RecoveryRecord.fromPersisted(RECORD, PLAYER, "instance", 7L, RecoveryPhase.ARMED, 0, "", strict.payload(), "00".repeat(32)));
    }

    private static int indexOf(byte[] haystack, byte[] needle) {
        for (int i = 0; i <= haystack.length - needle.length; i++) {
            boolean equal = true;
            for (int j = 0; j < needle.length; j++) if (haystack[i + j] != needle[j]) { equal = false; break; }
            if (equal) return i;
        }
        return -1;
    }
    private static void assertFormat(ThrowingCall call, String expectedFragment) {
        RecoveryFormatException failure = assertThrows(RecoveryFormatException.class, call::run);
        assertTrue(failure.getMessage().contains(expectedFragment), failure.getMessage());
    }
    @FunctionalInterface interface ThrowingCall { void run() throws Exception; }
}
