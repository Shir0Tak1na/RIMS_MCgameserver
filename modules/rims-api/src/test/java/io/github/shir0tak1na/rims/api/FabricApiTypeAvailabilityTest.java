package io.github.shir0tak1na.rims.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import org.junit.jupiter.api.Test;

/** RFM-004: proves Fabric API public types are visible to a Loom-backed sibling module. */
class FabricApiTypeAvailabilityTest {
    @Test
    void fabricApiPublicTypesAreOnTheSubprojectClasspath() {
        assertNotNull(Event.class);
        assertEquals("net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents", ServerLifecycleEvents.class.getName());
    }
}
