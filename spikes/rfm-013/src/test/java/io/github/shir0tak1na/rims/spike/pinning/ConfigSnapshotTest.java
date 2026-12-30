package io.github.shir0tak1na.rims.spike.pinning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ConfigSnapshotTest {
    private static ConfigSnapshot config(Object... keyValues) {
        Map<String, ConfigValue> draft = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            Object value = keyValues[i + 1];
            draft.put((String) keyValues[i], switch (value) {
                case Long number -> new ConfigValue.IntValue(number);
                case Boolean flag -> new ConfigValue.BoolValue(flag);
                case String text -> new ConfigValue.StringValue(text);
                default -> throw new IllegalArgumentException("unsupported test value");
            });
        }
        return ConfigSnapshot.compile(draft);
    }

    @Test
    void hashIsOrderIndependentTypedAndSensitiveToAnyValue() {
        ConfigSnapshot first = config("round.ticks", 600L, "enabled", true, "mode", "arena");
        ConfigSnapshot reordered = config("mode", "arena", "enabled", true, "round.ticks", 600L);
        assertEquals(first.contentHash(), reordered.contentHash());
        assertTrue(first.contentHash().matches("[0-9a-f]{64}"));
        assertEquals(3, first.size());
        assertNotEquals(first.contentHash(), config("round.ticks", 601L, "enabled", true, "mode", "arena").contentHash());
        assertNotEquals(first.contentHash(), config("round.ticks", 600L, "enabled", false, "mode", "arena").contentHash());
        assertNotEquals(first.contentHash(), config("round.ticks", 600L, "enabled", true, "mode", "Arena").contentHash());
        assertNotEquals(config("v", 10L).contentHash(), config("v", "10").contentHash());
        assertNotEquals(config("v", 1L).contentHash(), config("v", true).contentHash());
    }

    @Test
    void snapshotIsImmutableAfterCompilation() {
        Map<String, ConfigValue> draft = new HashMap<>();
        draft.put("ticks", new ConfigValue.IntValue(40));
        ConfigSnapshot snapshot = ConfigSnapshot.compile(draft);
        String hash = snapshot.contentHash();
        draft.put("ticks", new ConfigValue.IntValue(999));
        assertEquals(new ConfigValue.IntValue(40), snapshot.value("ticks"));
        assertEquals(hash, snapshot.contentHash());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.values().clear());
    }

    @Test
    void rejectsInvalidKeysNullsAndOversizeInputs() {
        assertCode("INVALID_CONFIG_KEY", () -> ConfigSnapshot.compile(Map.of("Bad Key", new ConfigValue.IntValue(1))));
        assertCode("INVALID_CONFIG_KEY", () -> ConfigSnapshot.compile(Map.of("a".repeat(ConfigSnapshot.MAX_KEY_LENGTH + 1), new ConfigValue.IntValue(1))));
        Map<String, ConfigValue> withNull = new HashMap<>();
        withNull.put("valid", null);
        assertCode("NULL_CONFIG_VALUE", () -> ConfigSnapshot.compile(withNull));
        assertCode("CONFIG_STRING_TOO_LONG", () -> ConfigSnapshot.compile(Map.of("text", new ConfigValue.StringValue("x".repeat(ConfigSnapshot.MAX_STRING_VALUE_LENGTH + 1)))));
        Map<String, ConfigValue> tooMany = new HashMap<>();
        for (int i = 0; i <= ConfigSnapshot.MAX_ENTRIES; i++) {
            tooMany.put("key" + i, new ConfigValue.IntValue(i));
        }
        assertCode("TOO_MANY_CONFIG_ENTRIES", () -> ConfigSnapshot.compile(tooMany));
    }

    private static void assertCode(String expected, Runnable action) {
        CatalogValidationException error = assertThrows(CatalogValidationException.class, action::run);
        assertEquals(expected, error.code(), error.getMessage());
    }
}
