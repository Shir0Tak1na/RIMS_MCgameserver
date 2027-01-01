package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.match.EliminationRules;
import io.github.shir0tak1na.rims.api.match.MatchState;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Death-to-elimination wiring: the Fabric half of the legacy {@code pubb:game/check.mcfunction}
 * {@code rims_death} branch plus {@code pubb:game/eliminate}.
 *
 * <h2>What the legacy datapack did every tick</h2>
 * <p>{@code check.mcfunction} selected players that still had the {@code alive} tag and whose
 * {@code rims_death} objective was at least {@code 1}, then ran {@code pubb:game/eliminate} for each
 * of them. That function removed the {@code alive} tag, wrote the elimination marker, switched the
 * player to spectator, announced the elimination through {@code tellraw} and recounted the
 * survivors. {@code check.mcfunction} then ran the win / draw decision on the same tick, which in
 * the mod is the {@code pubb:game/flow} chain body inside the tick host.</p>
 *
 * <p>This class replaces the polling with two Fabric API events, so nothing runs on a tick that
 * observed no death, and the round decision stays exactly where it was: eliminating only touches
 * the roster, and the already-mounted one-shot decision in {@link RimsMatchOffice#tick()} reports
 * the outcome on the following tick. The phase gate lives in {@link EliminationRules} and is pure
 * Java; this class owns only the server-side effects - the spectator switch, the broadcast and the
 * log line.</p>
 *
 * <h2>Events used</h2>
 * <ul>
 *   <li>{@code ServerLivingEntityEvents.AFTER_DEATH} -
 *       {@code void afterDeath(LivingEntity entity, DamageSource damageSource)}. Fired once per
 *       entity death on the server, for every living entity, so the handler filters
 *       {@link ServerPlayer}; {@code AFTER_DAMAGE} is not usable here because it is documented as
 *       <em>not</em> fired for fatal damage.</li>
 *   <li>{@code ServerPlayerEvents.AFTER_RESPAWN} -
 *       {@code void afterRespawn(ServerPlayer oldPlayer, ServerPlayer newPlayer, boolean alive)}.
 *       Re-applies the spectator game mode after the respawn screen, which is the mod-side
 *       replacement for the legacy every-tick already-eliminated correction. The event runs after
 *       the new player exists and is added, so the game mode cannot be overwritten by the respawn
 *       bookkeeping that follows {@code COPY_FROM}.</li>
 * </ul>
 * <p>Both signatures were verified against the pinned Fabric API
 * {@code fabric-entity-events-v1 6.0.12+d014d2f6ed} shipped with {@code fabric-api 0.170.1+26.4.1}
 * (sources jar of the pinned Gradle cache entry), and against the Loom {@code minecraft-merged}
 * 26.4.1 classes for {@code ServerPlayer#setGameMode(GameType)},
 * {@code PlayerList#broadcastSystemMessage(Component, boolean)} and {@code Level#getServer()}.</p>
 *
 * <h2>Threading</h2>
 * <p>Both events and every command run on the server thread, so the roster and the flow are always
 * read and written on the thread that {@code MatchFlow} and {@code RimsMatchOffice} require.</p>
 */
final class RimsEliminationService {
    private static final Logger LOGGER = LoggerFactory.getLogger(RimsCore.MOD_ID);

    private RimsEliminationService() {
    }

    /**
     * Mounts the two listeners; called once from {@link RimsCore#onInitialize()}.
     *
     * @param host the tick host that owns the round's {@link RimsMatchOffice}
     */
    static void install(RimsTickHost host) {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (entity instanceof ServerPlayer player) {
                onPlayerDeath(host, player, damageSource);
            }
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
                reapplySpectator(host, newPlayer));
    }

    /**
     * One player death: the legacy {@code rims_death >= 1 && alive} test, then {@code eliminate}.
     *
     * <p>Does nothing unless {@link EliminationRules#shouldEliminate(MatchState, boolean, boolean)}
     * accepts the death - a lobby, build or drop death leaves the player alone - and unless the
     * roster still counted them alive. On success the roster drops the participant, the player is
     * moved to the arena spectator spawn and switched to spectator, the elimination is broadcast and
     * logged; the round outcome is left to the already-mounted decision.</p>
     *
     * @param host the tick host that owns the round
     * @param player the player that died
     * @param source the fatal damage source, for the log line
     */
    private static void onPlayerDeath(RimsTickHost host, ServerPlayer player, DamageSource source) {
        RimsMatchOffice office = host.matchOffice();
        String id = RimsParticipantIds.of(player);
        MatchState state = office.flow().state();
        if (!EliminationRules.shouldEliminate(state, office.roster(), id)) {
            return;
        }
        if (!office.eliminate(id)) {
            // The roster disagreed with its own alive set; never announce a second elimination.
            return;
        }
        // The spectator is parked at the arena spectator spawn, not left where they died.
        RimsArenaService.sendToSpectatorSpawn(player);
        String line = RimsMatchFormat.eliminationBroadcast(id);
        MinecraftServer server = player.level().getServer();
        if (server != null) {
            server.getPlayerList().broadcastSystemMessage(Component.literal(line), false);
        }
        LOGGER.info("[RIMS] {} eliminated {}: state={} alive={} cause={}",
                RimsCore.MOD_ID, id, RimsFlowFormat.stateLabel(state), office.roster().aliveCount(),
                source.getMsgId());
    }

    /**
     * Respawn fallback: an eliminated participant stays a spectator.
     *
     * @param host the tick host that owns the round
     * @param player the player that just respawned
     */
    private static void reapplySpectator(RimsTickHost host, ServerPlayer player) {
        RimsMatchOffice office = host.matchOffice();
        String id = RimsParticipantIds.of(player);
        if (!office.isEliminated(id)) {
            return;
        }
        if (player.gameMode() != GameType.SPECTATOR) {
            player.setGameMode(GameType.SPECTATOR);
            LOGGER.info("[RIMS] {} re-applied SPECTATOR to eliminated participant {} after respawn",
                    RimsCore.MOD_ID, id);
        }
    }
}
