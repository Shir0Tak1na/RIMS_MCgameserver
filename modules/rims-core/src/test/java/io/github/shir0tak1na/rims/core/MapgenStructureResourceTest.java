package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Pins the four bundled structure templates, read back from the classpath exactly as the dedicated
 * server reads them out of the Mod JAR's {@code data/} directory.
 *
 * <p>The files are the frozen datapack's {@code _legacy/world_pubb_structure/*.nbt}, copied byte for
 * byte - the expected SHA-256 values below are the hashes of
 * {@code git show legacy-datapack-frozen-26.4.1:_legacy/world_pubb_structure/<color>.nbt}. A
 * re-export, a gzip re-compression or an accidental text round-trip would change the hash and is
 * exactly the regression this test exists for.</p>
 */
class MapgenStructureResourceTest {
    private static final String ROOT = "/data/rims/structure/";

    /** Legacy file name to the SHA-256 of the frozen tag's blob, in placement order. */
    private static final Map<String, String> SHA256 = hashes();

    private static Map<String, String> hashes() {
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("blue", "dd71b8faa0e40970ef951f0aa13c6e1c3cd96c01510f80fe0fb6fcf0fa17a3ea");
        expected.put("green", "96f08aefbecd25a0de3ba43976500e9e1bb5a911dcaca8e8140d787d9a69544b");
        expected.put("red", "798ad06743b512214611bd57b97998bed0250de0eb5a94de48bda4a627b52d95");
        expected.put("yellow", "67e5f661233edbd438c268cb9a9a27717f760d628ecafbff7a921444dcf62a17");
        return Map.copyOf(expected);
    }

    private static byte[] read(String color) throws IOException {
        String resource = ROOT + color + ".nbt";
        try (InputStream in = MapgenStructureResourceTest.class.getResourceAsStream(resource)) {
            assertNotNull(in, () -> "missing bundled structure resource " + resource);
            return in.readAllBytes();
        }
    }

    private static String sha256(byte[] payload) throws NoSuchAlgorithmException {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(payload);
        StringBuilder hex = new StringBuilder(digest.length * 2);
        for (byte value : digest) {
            hex.append(Character.forDigit((value >> 4) & 0xF, 16));
            hex.append(Character.forDigit(value & 0xF, 16));
        }
        return hex.toString();
    }

    @Test
    void everyTemplateIsByteIdenticalToTheFrozenLegacyBlob() throws IOException, NoSuchAlgorithmException {
        for (Map.Entry<String, String> entry : SHA256.entrySet()) {
            assertEquals(entry.getValue(), sha256(read(entry.getKey())),
                    () -> entry.getKey() + ".nbt drifted from legacy-datapack-frozen-26.4.1");
        }
    }

    @Test
    void everyLayoutSlotHasABundledTemplateUnderTheRimsStructureDirectory() throws IOException {
        assertEquals(RimsMapgenLayout.slots().size(), SHA256.size());
        for (RimsMapgenLayout.Slot slot : RimsMapgenLayout.slots()) {
            assertTrue(SHA256.containsKey(slot.color()), slot::templateId);
            assertTrue(read(slot.color()).length > 0, slot::templateId);
        }
    }

    @Test
    void everyTemplateStaysGzipCompressedNbt() throws IOException {
        // A structure template is a gzip stream; the NBT payload itself starts with TAG_Compound (0x0a).
        for (String color : SHA256.keySet()) {
            byte[] payload = read(color);
            assertTrue(payload.length > 2, color + ".nbt is too short to be NBT");
            assertArrayEquals(new byte[] {0x1F, (byte) 0x8B}, new byte[] {payload[0], payload[1]},
                    color + ".nbt is not gzip compressed");
        }
    }
}
