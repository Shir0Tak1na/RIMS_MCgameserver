package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.match.MatchRoster;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The single arena dimension: resolve {@code rims:arena} and move a player into it.
 *
 * <h2>Architecture position</h2>
 * <p>RFM-010's near-term architecture B keeps one dedicated, pre-created dimension per active
 * instance. This slice implements its capacity-1 corner only - one arena dimension, reused by one
 * round at a time - so no dimension pool, lease or reset protocol is introduced here. The dimension
 * itself is data: {@code data/rims/dimension/arena.json} declares the flat preset (bedrock plus 128
 * water layers, meadow biome, no features and no lakes) and {@code data/rims/dimension_type/
 * arena.json} the frozen datapack's dimension type, both cargo-culted from {@code pubb:arena} with
 * the namespace swapped.
 *
 * <h2>Missing dimension</h2>
 * <p>{@link MinecraftServer#getLevel(ResourceKey)} answers {@code null} for a level that was never
 * created - a removed or broken data pack, or a dimension type that failed to load. Teleporting to a
 * {@code null} level would throw inside the server, so {@link #arena(MinecraftServer)} reports the
 * absence, logs it, and every caller then refuses to move the player at all. A command still
 * succeeds and the round still runs; only the teleport is skipped, and {@code /pubbgame status}
 * shows {@code arena=missing} instead of failing the operator's round.
 *
 * <h2>Threading</h2>
 * <p>Every method runs on the server thread: they are called from the {@code /pubbgame} handlers and
 * from the death listener, both of which the server invokes on its own thread.</p>
 */
final class RimsArenaService {
    private static final Logger LOGGER = LoggerFactory.getLogger(RimsCore.MOD_ID);

    /** {@code rims:arena}, the one dimension this slice owns; a pool would add keys, not change this one. */
    static final ResourceKey<Level> ARENA_KEY = ResourceKey.create(Registries.DIMENSION,
            Identifier.fromNamespaceAndPath(RimsArenaPlacement.ARENA_NAMESPACE,
                    RimsArenaPlacement.ARENA_PATH));

    private RimsArenaService() {
    }

    /**
     * Resolves the arena level, logging and returning empty when the server has no such dimension.
     *
     * @param server the running server, may be {@code null} for a player that is already leaving
     * @return the arena level, or empty when it is not loaded
     */
    static Optional<ServerLevel> arena(MinecraftServer server) {
        if (server == null) {
            LOGGER.warn("[RIMS] arena dimension {} is unavailable: the player has no server yet",
                    RimsArenaPlacement.ARENA_DIMENSION_ID);
            return Optional.empty();
        }
        ServerLevel level = server.getLevel(ARENA_KEY);
        if (level == null) {
            LOGGER.warn("[RIMS] arena dimension {} is not loaded; refusing to teleport."
                    + " Check data/rims/dimension/arena.json, data/rims/dimension_type/arena.json"
                    + " and data/rims/world_clock/arena.json in the Mod JAR",
                    RimsArenaPlacement.ARENA_DIMENSION_ID);
            return Optional.empty();
        }
        return Optional.of(level);
    }

    /**
     * Whether the arena level exists right now, without logging: the {@code arena=loaded|missing} half
     * of {@code /pubbgame status}.
     *
     * @param server the running server, may be {@code null}
     * @return {@code true} when {@link #ARENA_KEY} resolves to a loaded level
     */
    static boolean loaded(MinecraftServer server) {
        return server != null && server.getLevel(ARENA_KEY) != null;
    }

    /**
     * Sends one participant to the arena spawn {@code 0, 100, 0} and faces them at yaw 0 / pitch 0.
     *
     * @param player the player to move
     * @return {@code true} when the server moved the player into the arena
     */
    static boolean sendToArena(ServerPlayer player) {
        return teleport(player, RimsArenaPlacement.ARENA_SPAWN, false);
    }

    /**
     * Parks one eliminated participant at the arena spectator spawn {@code 0, 140, 0} and switches
     * them to {@link GameType#SPECTATOR}.
     *
     * <p>The game mode is applied even when the teleport is skipped, so a missing arena never leaves
     * an eliminated participant able to keep fighting in the world they died in.</p>
     *
     * @param player the eliminated player
     * @return {@code true} when the server moved the player into the arena
     */
    static boolean sendToSpectatorSpawn(ServerPlayer player) {
        return teleport(player, RimsArenaPlacement.SPECTATOR_SPAWN, true);
    }

    /**
     * Live {@code arenaPlayers} count for {@code /pubbgame status}: roster members whose player is
     * online in {@code rims:arena}.
     *
     * <p>The mapping player -&gt; dimension id is built here and handed to the pure
     * {@link RimsArenaPlacement#arenaPlayers(MatchRoster, java.util.function.Function)}, so the
     * counting rule itself needs no server.</p>
     *
     * @param server the running server, may be {@code null}
     * @param roster the round roster
     * @return how many registered participants are currently in the arena
     */
    static int arenaPlayers(MinecraftServer server, MatchRoster roster) {
        if (server == null || roster.matchPlayers() == 0) {
            return 0;
        }
        Map<String, String> dimensionOf = new HashMap<>();
        for (ServerPlayer online : server.getPlayerList().getPlayers()) {
            dimensionOf.put(RimsParticipantIds.of(online), dimensionId(online));
        }
        return RimsArenaPlacement.arenaPlayers(roster, dimensionOf::get);
    }

    private static boolean teleport(ServerPlayer player, RimsArenaPlacement.Spawn spawn, boolean spectator) {
        String id = RimsParticipantIds.of(player);
        LOGGER.info("[RIMS] arena teleport requested: player={} from={} at {} -> {} at {}",
                id, dimensionId(player), position(player), RimsArenaPlacement.ARENA_DIMENSION_ID,
                spawn.describe());
        Optional<ServerLevel> target = arena(player.level().getServer());
        boolean moved = false;
        if (target.isPresent()) {
            try {
                moved = player.teleportTo(target.get(), spawn.x(), spawn.y(), spawn.z(), Set.of(),
                        spawn.yaw(), spawn.pitch(), true);
            } catch (RuntimeException failed) {
                // A teleport that throws must not take the round down with it: warn and stay put.
                LOGGER.warn("[RIMS] arena teleport threw for player={} target={}: {}",
                        id, RimsArenaPlacement.ARENA_DIMENSION_ID, failed.toString());
                moved = false;
            }
        }
        if (spectator) {
            player.setGameMode(GameType.SPECTATOR);
        }
        if (moved) {
            LOGGER.info("[RIMS] arena teleport done: player={} now={} at {}",
                    id, dimensionId(player), position(player));
        } else if (target.isPresent()) {
            LOGGER.warn("[RIMS] arena teleport refused: player={} target={} at {}; player stays at {} {}",
                    id, RimsArenaPlacement.ARENA_DIMENSION_ID, spawn.describe(), dimensionId(player),
                    position(player));
        }
        return moved;
    }

    /** The dimension id of one player, for the arena log lines and the arena player count. */
    private static String dimensionId(ServerPlayer player) {
        return player.level().dimension().identifier().toString();
    }

    /** {@code x, y, z} of one player, so the before and after log lines can be compared. */
    private static String position(ServerPlayer player) {
        return player.getX() + ", " + player.getY() + ", " + player.getZ();
    }
}
