package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class RimsCoreTest {
    @Test
    void exposesAllInitialModuleMarkersWithoutDuplicates() {
        List<String> ids = RimsCore.moduleIds();
        assertEquals(4, ids.size());
        assertEquals(ids.size(), ids.stream().distinct().count());
        assertTrue(ids.containsAll(List.of("rims-api", "rims-services", "rims-persistence", "rims-data")));
        assertEquals("rims", RimsCore.MOD_ID);
    }
}
