package io.github.shir0tak1na.rims.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class RimsIdentityTest {
    @Test
    void buildsNamespacedIdentifiers() {
        assertEquals("rims:pubb/emt_launcher", RimsIdentity.id("pubb/emt_launcher"));
        assertEquals("rims:pubb/emt_launcher", RimsIdentity.identifier("pubb/emt_launcher").toString());
        assertEquals("rims", RimsIdentity.identifier("pubb/emt_launcher").getNamespace());
    }

    @Test
    void rejectsEmptyOrUpperCasePaths() {
        assertThrows(IllegalArgumentException.class, () -> RimsIdentity.id(""));
        assertThrows(IllegalArgumentException.class, () -> RimsIdentity.id("PUBB/emt"));
        assertThrows(NullPointerException.class, () -> RimsIdentity.id(null));
    }
}
