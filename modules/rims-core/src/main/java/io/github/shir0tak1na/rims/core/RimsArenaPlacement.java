package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.match.MatchRosterView;
import java.util.Objects;
import java.util.function.Function;

/**
 * Pure half of the single arena dimension: the dimension id, the two teleport targets and the
 * {@code arenaPlayers} count.
 *
 * <h2>Why a separate class</h2>
 * <p>{@link RimsArenaService} owns the Fabric side - resolving the {@code ServerLevel}, moving a
 * {@link net.minecraft.server.level.ServerPlayer} across worlds and switching the game mode - and
 * therefore cannot be exercised without a running server. The numbers and the counting rule are
 * the part a plain JUnit test can pin, so they live here and import no Minecraft type.</p>
 *
 * <h2>Coordinates</h2>
 * <p>The arena level is the frozen datapack's superflat preset: one bedrock layer plus 128 water
 * layers, so the walkable surface sits far below both targets and nobody spawns inside terrain.
 * {@code /pubbgame go} and {@code /pubbgame join} drop a participant at {@link #ARENA_SPAWN}; the
 * elimination path parks a spectator above it at {@link #SPECTATOR_SPAWN}, where they can watch the
 * round without colliding with the players still fighting. Both keep the legacy zero yaw and pitch
 * so every participant faces the same direction.</p>
 *
 * <p>Pure Java: no Minecraft type is imported. Not thread-safe; every caller runs on the server
 * thread.</p>
 */
final class RimsArenaPlacement {
    /** Namespace of the bundled arena data pack resources. */
    static final String ARENA_NAMESPACE = "rims";

    /** Registry path of the arena dimension and of its dimension type: {@code data/rims/dimension/arena.json}. */
    static final String ARENA_PATH = "arena";

    /** The one arena dimension key, {@code rims:arena}; the single-dimension slice never allocates a pool. */
    static final String ARENA_DIMENSION_ID = ARENA_NAMESPACE + ":" + ARENA_PATH;

    /**
     * One teleport target: absolute coordinates plus the rotation applied on arrival.
     *
     * @param x blocks east of the dimension origin
     * @param y feet height; the arena spans {@code -64..319}
     * @param z blocks south of the dimension origin
     * @param yaw horizontal rotation, degrees
     * @param pitch vertical rotation, degrees
     */
    record Spawn(double x, double y, double z, float yaw, float pitch) {
        Spawn {
            if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                    || !Float.isFinite(yaw) || !Float.isFinite(pitch)) {
                throw new IllegalArgumentException("a teleport target must be finite");
            }
        }

        /** {@code 0.0, 100.0, 0.0 yaw=0.0 pitch=0.0}, the shape every arena log line uses. */
        String describe() {
            return x + ", " + y + ", " + z + " yaw=" + yaw + " pitch=" + pitch;
        }
    }

    /** Where {@code /pubbgame join} and {@code /pubbgame go} drop a participant: {@code 0, 100, 0}. */
    static final Spawn ARENA_SPAWN = new Spawn(0.0D, 100.0D, 0.0D, 0.0F, 0.0F);

    /** Where an eliminated participant watches the rest of the round: {@code 0, 140, 0}. */
    static final Spawn SPECTATOR_SPAWN = new Spawn(0.0D, 140.0D, 0.0D, 0.0F, 0.0F);

    private RimsArenaPlacement() {
    }

    /**
     * {@code /pubbgame status} {@code arenaPlayers}: how many registered participants are standing in
     * {@link #ARENA_DIMENSION_ID} right now.
     *
     * <p>The dimension of a participant is injected as a function instead of being read from a
     * {@code ServerPlayer}, so the rule is testable without a server. Every roster member is counted,
     * not only the survivors: an eliminated participant is a spectator inside the same arena and is
     * still somebody the operator wants to see while diagnosing a round. An id with no online player
     * yields {@code null} from the function and is not counted.</p>
     *
     * @param roster the round roster's read-only view, whose participants are counted
     * @param dimensionOf participant id to dimension id, {@code null} when the player is offline
     * @return how many participants are currently in {@code rims:arena}
     * @throws NullPointerException when either argument is {@code null}
     */
    static int arenaPlayers(MatchRosterView roster, Function<String, String> dimensionOf) {
        Objects.requireNonNull(roster, "roster");
        Objects.requireNonNull(dimensionOf, "dimensionOf");
        int inArena = 0;
        for (String id : roster.ids()) {
            if (ARENA_DIMENSION_ID.equals(dimensionOf.apply(id))) {
                inArena++;
            }
        }
        return inArena;
    }
}
