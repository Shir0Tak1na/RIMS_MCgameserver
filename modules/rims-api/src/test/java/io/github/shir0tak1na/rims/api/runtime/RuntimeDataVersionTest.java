package io.github.shir0tak1na.rims.api.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RuntimeDataVersionTest {
    private static final String A = "0123456789abcdef".repeat(4);
    private static final String B = "fedcba9876543210".repeat(4);
    private static final String C = "0".repeat(64);
    private static final String D = "f".repeat(64);
    private static final String[] NAMES = {"configHash", "lootCatalogHash", "itemCatalogHash", "mapCatalogHash"};

    private static RuntimeDataVersion withSlot(int slot, String value) {
        return switch (slot) {
            case 0 -> new RuntimeDataVersion(value, B, C, D);
            case 1 -> new RuntimeDataVersion(A, value, C, D);
            case 2 -> new RuntimeDataVersion(A, B, value, D);
            case 3 -> new RuntimeDataVersion(A, B, C, value);
            default -> throw new IllegalArgumentException("slot");
        };
    }

    @Test
    void acceptsFourIndependentLowercaseSha256Slots() {
        RuntimeDataVersion version = new RuntimeDataVersion(A, B, C, D);
        assertEquals(A, version.configHash());
        assertEquals(B, version.lootCatalogHash());
        assertEquals(C, version.itemCatalogHash());
        assertEquals(D, version.mapCatalogHash());
        assertEquals(new RuntimeDataVersion(A, B, C, D), version);
        assertNotEquals(new RuntimeDataVersion(B, A, C, D), version);
        String hexAlphabet = "0123456789abcdef";
        assertEquals(64, hexAlphabet.repeat(4).length());
        // C uses every hexadecimal digit; replacing either one of four slots keeps the other three intact.
        for (int slot = 0; slot < NAMES.length; slot++) {
            RuntimeDataVersion varied = withSlot(slot, C);
            assertEquals(slot == 0 ? C : A, varied.configHash());
            assertEquals(slot == 1 ? C : B, varied.lootCatalogHash());
            assertEquals(slot == 2 ? C : C, varied.itemCatalogHash());
            assertEquals(slot == 3 ? C : D, varied.mapCatalogHash());
        }
        assertEquals(C, new RuntimeDataVersion(C, C, C, C).configHash());
        assertEquals(D, new RuntimeDataVersion(D, D, D, D).mapCatalogHash());
    }

    @Test
    void rejectsMalformedHashesInEveryNamedSlot() {
        List<String> malformed = List.of(
                "", "0".repeat(63), "0".repeat(65), A.toUpperCase(), "a".repeat(63) + "G",
                "g".repeat(64), " " + A, A + " ", A.substring(0, 63) + "/", A.substring(0, 63) + "é",
                "0x" + "0".repeat(62));
        for (int slot = 0; slot < NAMES.length; slot++) {
            final int currentSlot = slot;
            final String name = NAMES[slot];
            for (String value : malformed) {
                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> withSlot(currentSlot, value));
                assertEquals(name + " must be 64 lower-case hexadecimal characters", ex.getMessage());
            }
            NullPointerException missing = assertThrows(NullPointerException.class, () -> withSlot(currentSlot, null));
            assertEquals(name, missing.getMessage());
        }
    }

    @Test
    void partialBundleIsNotReportedAsACompleteRuntimeVersion() {
        ConfigSnapshot config = ConfigSnapshot.compile(Map.of("tick", new ConfigValue.IntValue(1)));
        LootCatalog loot = LootCatalog.compile(List.of(
                new LootPool("rims:root", List.of(new LootEntry.ItemEntry("rims:coin", 1)))));
        DefinitionBundle bundle = DefinitionBundle.compose(config, loot);
        assertSame(config, bundle.config());
        assertSame(loot, bundle.loot());
        assertEquals(64, bundle.definitionHash().length());
        // Only the two future slots cannot be derived yet; the type carries four
        // validated values and the bundle deliberately exposes no conversion.
        assertThrows(NullPointerException.class, () -> DefinitionBundle.compose(null, loot));
        assertThrows(NullPointerException.class, () -> DefinitionBundle.compose(config, null));
        assertThrows(NullPointerException.class, () -> DefinitionBundle.compose(null, null));
    }
}
