package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.match.MatchRoster;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

/**
 * Locks the pure half of the arena slice: the two teleport targets and the {@code arenaPlayers}
 * count. No Minecraft class is touched, so the numbers are pinned without a running server.
 */
class RimsArenaPlacementTest {
    @Test
    void arenaSpawnIsThePinnedZeroHundredZero() {
        RimsArenaPlacement.Spawn spawn = RimsArenaPlacement.ARENA_SPAWN;
        assertEquals(0.0D, spawn.x());
        assertEquals(100.0D, spawn.y());
        assertEquals(0.0D, spawn.z());
        assertEquals(0.0F, spawn.yaw());
        assertEquals(0.0F, spawn.pitch());
        assertEquals("0.0, 100.0, 0.0 yaw=0.0 pitch=0.0", spawn.describe());
    }

    @Test
    void spectatorSpawnSitsAboveTheArenaSpawn() {
        RimsArenaPlacement.Spawn spectator = RimsArenaPlacement.SPECTATOR_SPAWN;
        assertEquals(0.0D, spectator.x());
        assertEquals(140.0D, spectator.y());
        assertEquals(0.0D, spectator.z());
        assertEquals(0.0F, spectator.yaw());
        assertEquals(0.0F, spectator.pitch());
        assertEquals("0.0, 140.0, 0.0 yaw=0.0 pitch=0.0", spectator.describe());
        assertTrue(spectator.y() > RimsArenaPlacement.ARENA_SPAWN.y(),
                "the spectator must float above the fighting floor");
    }

    @Test
    void theDimensionIdIsTheBundledDataPackNamespace() {
        assertEquals("rims", RimsArenaPlacement.ARENA_NAMESPACE);
        assertEquals("arena", RimsArenaPlacement.ARENA_PATH);
        assertEquals("rims:arena", RimsArenaPlacement.ARENA_DIMENSION_ID);
    }

    @Test
    void aSpawnRejectsNonFiniteCoordinatesSoATeleportCanNeverBeNaNAware() {
        assertThrows(IllegalArgumentException.class,
                () -> new RimsArenaPlacement.Spawn(Double.NaN, 100.0D, 0.0D, 0.0F, 0.0F));
        assertThrows(IllegalArgumentException.class,
                () -> new RimsArenaPlacement.Spawn(0.0D, 100.0D, 0.0D, Float.POSITIVE_INFINITY, 0.0F));
    }

    @Test
    void arenaPlayersCountsOnlyRosterMembersStandingInTheArena() {
        MatchRoster roster = new MatchRoster();
        roster.join("alice");
        roster.join("bob");
        roster.join("offline");
        roster.join("elsewhere");

        assertEquals(2, RimsArenaPlacement.arenaPlayers(roster, dimensions(
                "alice", "rims:arena",
                "bob", "rims:arena",
                "elsewhere", "minecraft:overworld")));
        assertEquals(0, RimsArenaPlacement.arenaPlayers(roster, dimensions(
                "alice", "minecraft:overworld",
                "bob", "minecraft:overworld",
                "elsewhere", "minecraft:overworld")));
    }

    @Test
    void anEliminatedParticipantStillCountsBecauseTheySpectateInsideTheArena() {
        MatchRoster roster = new MatchRoster();
        roster.join("alice");
        roster.join("bob");
        assertTrue(roster.eliminate("bob"));
        assertEquals(1, roster.aliveCount());

        assertEquals(2, RimsArenaPlacement.arenaPlayers(roster, dimensions(
                "alice", "rims:arena",
                "bob", "rims:arena")));
    }

    @Test
    void aParticipantWhoLeftTheRosterIsNoLongerCounted() {
        MatchRoster roster = new MatchRoster();
        roster.join("alice");
        roster.join("bob");
        assertTrue(roster.leave("bob"));

        assertEquals(1, RimsArenaPlacement.arenaPlayers(roster, dimensions(
                "alice", "rims:arena",
                "bob", "rims:arena")));
    }

    @Test
    void anOfflinePlayerAndAnEmptyRosterCountAsZero() {
        MatchRoster empty = new MatchRoster();
        assertEquals(0, RimsArenaPlacement.arenaPlayers(empty, id -> "rims:arena"));

        MatchRoster roster = new MatchRoster();
        roster.join("nobody-online");
        assertEquals(0, RimsArenaPlacement.arenaPlayers(roster, id -> null));
    }

    @Test
    void onlyTheExactArenaDimensionIdMatches() {
        MatchRoster roster = new MatchRoster();
        roster.join("alice");
        roster.join("bob");
        roster.join("carol");

        assertEquals(1, RimsArenaPlacement.arenaPlayers(roster, dimensions(
                "alice", "rims:arena",
                "bob", "rims:arena_copy",
                "carol", "RIMS:ARENA")));
        assertNotEquals("rims:arena", "RIMS:ARENA");
    }

    @Test
    void theCounterRejectsNullArguments() {
        MatchRoster roster = new MatchRoster();
        assertThrows(NullPointerException.class, () -> RimsArenaPlacement.arenaPlayers(null, id -> null));
        assertThrows(NullPointerException.class, () -> RimsArenaPlacement.arenaPlayers(roster, null));
    }

    /** The injectable player to dimension id lookup the Fabric side builds from online players. */
    private static Function<String, String> dimensions(String... pairs) {
        Map<String, String> byId = new HashMap<>();
        for (int index = 0; index + 1 < pairs.length; index += 2) {
            byId.put(pairs[index], pairs[index + 1]);
        }
        return byId::get;
    }
}
