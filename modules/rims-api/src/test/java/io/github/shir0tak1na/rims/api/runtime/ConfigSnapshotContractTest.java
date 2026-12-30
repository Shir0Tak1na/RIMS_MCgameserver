package io.github.shir0tak1na.rims.api.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ConfigSnapshotContractTest {
    private static DataValidationException reject(Map<String, ConfigValue> draft, DataValidationError error, String path) {
        DataValidationException ex = assertThrows(DataValidationException.class, () -> ConfigSnapshot.compile(draft));
        assertInstanceOf(IllegalArgumentException.class, ex);
        assertSame(error, ex.error());
        assertEquals(error.name(), ex.code());
        assertEquals(path, ex.path());
        assertTrue(ex.getMessage().startsWith(error.name() + " at " + path + ": "), ex.getMessage());
        return ex;
    }

    @Test
    void acceptsScalarBoundariesAndMaximumEntryCount() {
        Map<String, ConfigValue> draft = new LinkedHashMap<>();
        draft.put("maxint", new ConfigValue.IntValue(Long.MAX_VALUE));
        draft.put("minint", new ConfigValue.IntValue(Long.MIN_VALUE));
        draft.put("yes", new ConfigValue.BoolValue(true));
        draft.put("no", new ConfigValue.BoolValue(false));
        draft.put("empty", new ConfigValue.StringValue(""));
        String withNul = "line" + (char) 0 + "?";
        draft.put("a0_.-", new ConfigValue.StringValue(withNul));
        ConfigSnapshot small = ConfigSnapshot.compile(draft);
        assertEquals(6, small.size());
        assertEquals(withNul, ((ConfigValue.StringValue) small.value("a0_.-").orElseThrow()).value());
        draft.clear();
        for (int i = 0; i < 1024; i++) {
            draft.put("k" + i, new ConfigValue.IntValue(i));
        }
        ConfigSnapshot full = ConfigSnapshot.compile(draft);
        assertEquals(1024, full.size());
        assertEquals(new ConfigValue.IntValue(1023), full.value("k1023").orElseThrow());
    }

    @Test
    void acceptsMaximumKeyAndStringLengthsCountingUtf16Units() {
        String key = "a" + "b".repeat(127);
        ConfigSnapshot keys = ConfigSnapshot.compile(Map.of(key, new ConfigValue.BoolValue(true)));
        assertEquals(1, keys.size());
        assertTrue(keys.value(key).isPresent());

        String ascii = "x".repeat(4096);
        String emoji = "🌊".repeat(2048); // 4096 UTF-16 units, 8192 UTF-8 bytes.
        assertEquals(4096, ascii.length());
        assertEquals(4096, emoji.length());
        ConfigSnapshot strings = ConfigSnapshot.compile(new LinkedHashMap<>(Map.of(
                "ascii", new ConfigValue.StringValue(ascii), "emoji", new ConfigValue.StringValue(emoji))));
        assertEquals(new ConfigValue.StringValue(ascii), strings.value("ascii").orElseThrow());
        assertEquals(new ConfigValue.StringValue(emoji), strings.value("emoji").orElseThrow());
    }

    @Test
    void rejectsMissingMapAndMalformedKeys() {
        assertThrows(NullPointerException.class, () -> ConfigSnapshot.compile(null));
        List<String> invalid = new ArrayList<>(List.of(
                "", "A", "0a", "_a", "-a", ".a", "a b", "a/b", "a:b", "é", "a".repeat(129)));
        invalid.add(null);
        for (String key : invalid) {
            Map<String, ConfigValue> draft = new HashMap<>();
            draft.put(key, new ConfigValue.IntValue(1));
            reject(draft, DataValidationError.INVALID_CONFIG_KEY, "config");
        }
    }

    @Test
    void rejectsNullValuesWithExactPath() {
        Map<String, ConfigValue> draft = new LinkedHashMap<>();
        draft.put("ok", new ConfigValue.IntValue(1));
        draft.put("missing", null);
        reject(draft, DataValidationError.NULL_CONFIG_VALUE, "config.missing");
    }

    @Test
    void rejectsMalformedUtf16BeforeLengthCheck() {
        String loneHigh = new String(new char[] {0xD800});
        String loneLow = new String(new char[] {0xDC00});
        String reversedPair = new String(new char[] {0xDE00, 0xD83C});
        String tooLongMalformed = new String(new char[] {0xD800}) + "a".repeat(4096);
        for (String text : List.of(loneHigh, loneLow, reversedPair, tooLongMalformed, "x" + loneHigh + "y")) {
            reject(Map.of("text", new ConfigValue.StringValue(text)), DataValidationError.INVALID_CONFIG_STRING, "config.text");
        }
        ConfigSnapshot accepted = ConfigSnapshot.compile(Map.of("pair", new ConfigValue.StringValue("🌊")));
        assertEquals(new ConfigValue.StringValue("🌊"), accepted.value("pair").orElseThrow());
    }

    @Test
    void rejectsOversizedStringsAtUtf16LimitNotUtf8ByteLimit() {
        String asciiOver = "x".repeat(4097);
        String emojiOver = "🌊".repeat(2049); // 4098 UTF-16 units.
        assertEquals(4098, emojiOver.length());
        reject(Map.of("ascii", new ConfigValue.StringValue(asciiOver)), DataValidationError.CONFIG_STRING_TOO_LONG, "config.ascii");
        reject(Map.of("emoji", new ConfigValue.StringValue(emojiOver)), DataValidationError.CONFIG_STRING_TOO_LONG, "config.emoji");
    }

    @Test
    void rejectsEntryCountAboveLimitBeforeValidatingEntries() {
        Map<String, ConfigValue> draft = new LinkedHashMap<>();
        for (int i = 0; i < 1025; i++) {
            draft.put("k" + i, new ConfigValue.IntValue(i));
        }
        reject(draft, DataValidationError.TOO_MANY_CONFIG_ENTRIES, "config");

        Map<String, ConfigValue> oversizedAndInvalid = new LinkedHashMap<>();
        oversizedAndInvalid.put("NOT_A_KEY", null);
        for (int i = 1; i < 1025; i++) {
            oversizedAndInvalid.put("k" + i, new ConfigValue.IntValue(i));
        }
        reject(oversizedAndInvalid, DataValidationError.TOO_MANY_CONFIG_ENTRIES, "config");
    }

    @Test
    void snapshotIsDefensivelyImmutableAndLookupDoesNotConflateAbsence() {
        Map<String, ConfigValue> draft = new LinkedHashMap<>();
        draft.put("one", new ConfigValue.IntValue(1));
        ConfigSnapshot snapshot = ConfigSnapshot.compile(draft);
        String hash = snapshot.contentHash();
        draft.clear();
        draft.put("one", new ConfigValue.IntValue(999));
        assertEquals(1, snapshot.size());
        assertEquals(new ConfigValue.IntValue(1), snapshot.value("one").orElseThrow());
        assertTrue(snapshot.value("absent").isEmpty());
        assertThrows(NullPointerException.class, () -> snapshot.value(null));
        assertEquals(hash, snapshot.contentHash());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.values().put("two", new ConfigValue.IntValue(2)));
        assertThrows(UnsupportedOperationException.class, () -> snapshot.values().clear());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.values().entrySet().iterator().remove());
        assertEquals(List.of("one"), new ArrayList<>(snapshot.values().keySet()));
    }
}
