package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Locks the bundled arena data pack, read back from the classpath exactly as the dedicated server
 * reads it out of the Mod JAR's {@code data/} directory.
 *
 * <p>The three files are the frozen datapack's {@code pubb:arena} set with the namespace swapped to
 * {@code rims}. They have to stay consistent with each other: {@code dimension/arena.json} names
 * {@code rims:arena} as its type, {@code dimension_type/arena.json} names {@code rims:arena} as its
 * clock, and {@code world_clock/arena.json} has to exist or the holder reference in the dimension
 * type cannot resolve and the level is never created.</p>
 */
class ArenaDimensionResourceTest {
    private static final String ROOT = "/data/rims/";
    private static final String DIMENSION = ROOT + "dimension/arena.json";
    private static final String DIMENSION_TYPE = ROOT + "dimension_type/arena.json";
    private static final String WORLD_CLOCK = ROOT + "world_clock/arena.json";

    private static String read(String resource) throws IOException {
        try (InputStream in = ArenaDimensionResourceTest.class.getResourceAsStream(resource)) {
            assertTrue(in != null, () -> "missing bundled arena resource " + resource);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** Whitespace-insensitive form, so the assertions do not pin the files' indentation. */
    private static String compact(String json) {
        return json.replaceAll("\\s+", "");
    }

    @Test
    void theDimensionNamesTheRimsArenaTypeAndTheFrozenFlatPreset() throws IOException {
        String json = compact(read(DIMENSION));
        assertTrue(json.startsWith("{\"type\":\"" + RimsArenaPlacement.ARENA_DIMENSION_ID + "\""),
                () -> json);
        assertTrue(json.contains("\"generator\":{\"type\":\"minecraft:flat\",\"settings\":{"),
                () -> json);
        assertTrue(json.contains("\"biome\":\"minecraft:meadow\""), () -> json);
        assertTrue(json.contains("\"features\":false"), () -> json);
        assertTrue(json.contains("\"lakes\":false"), () -> json);
        assertTrue(json.contains("\"layers\":[{\"block\":\"minecraft:bedrock\",\"height\":1},"
                + "{\"block\":\"minecraft:water\",\"height\":128}]"), () -> json);
        assertTrue(json.contains("\"structure_overrides\":[]"), () -> json);
        assertTrue(json.endsWith("}}"), () -> json);
    }

    @Test
    void theDimensionTypeKeepsTheLegacyValuesAndPointsAtTheRimsClock() throws IOException {
        String json = compact(read(DIMENSION_TYPE));
        assertTrue(json.startsWith("{\"ambient_light\":0,"), () -> json);
        for (String pinned : List.of(
                "\"coordinate_scale\":1",
                "\"default_clock\":\"rims:arena\"",
                "\"has_ceiling\":false",
                "\"has_ender_dragon_fight\":false",
                "\"has_fixed_time\":false",
                "\"has_skylight\":true",
                "\"height\":384",
                "\"infiniburn\":\"#minecraft:infiniburn_overworld\"",
                "\"logical_height\":384",
                "\"min_y\":-64",
                "\"monster_spawn_block_light_limit\":15",
                "\"monster_spawn_light_level\":0",
                "\"timelines\":\"#minecraft:in_overworld\"")) {
            assertTrue(json.contains(pinned), () -> pinned + " missing from " + json);
        }
        assertTrue(json.contains("\"minecraft:visual/cloud_height\":192.33"), () -> json);
    }

    @Test
    void theReferencedWorldClockShipsAsTheEmptyUnitDefinition() throws IOException {
        assertEquals("{}", compact(read(WORLD_CLOCK)));
    }

    @Test
    void theThreeArenaResourcesAgreeOnTheRimsNamespaceOnly() throws IOException {
        for (String resource : List.of(DIMENSION, DIMENSION_TYPE, WORLD_CLOCK)) {
            String json = compact(read(resource));
            assertFalse(json.contains("pubb:"), () -> resource + " still references the old namespace");
            assertTrue(json.startsWith("{") && json.endsWith("}"), () -> resource + " is not a JSON object");
        }
        assertTrue(compact(read(DIMENSION)).contains("\"type\":\"rims:arena\""));
        assertTrue(compact(read(DIMENSION_TYPE)).contains("\"default_clock\":\"rims:arena\""));
        assertEquals("arena", RimsArenaPlacement.ARENA_PATH);
    }
}
