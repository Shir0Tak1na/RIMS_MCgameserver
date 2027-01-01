package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.match.EliminationRules;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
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
 * Java; the side effects live in {@link RimsEliminationChain}, which both this listener and
 * {@code /pubbgame eliminate} call, so a manual elimination can never run half of the chain.</p>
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
 *       Repeats the elimination's two player-visible effects after the respawn screen: the
 *       spectator game mode and the arena spectator spawn. Re-applying the game mode alone was not
 *       enough - the live server put the respawned player back at the overworld spawn - so the
 *       correction now also calls the same {@code sendToSpectatorSpawn} the elimination path uses.
 *       The event runs after the new player exists and is added, so neither effect can be
 *       overwritten by the respawn bookkeeping that follows {@code COPY_FROM}.</li>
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
                reapplyAfterRespawn(host, newPlayer));
    }

    /**
     * The one elimination entry every caller shares: a death, {@code /pubbgame eliminate} and an
     * in-round {@code /pubbgame leave} all end up in {@link RimsEliminationChain}.
     *
     * <p>Takes the server instead of a player, because the participant is named by roster id: the
     * chain resolves the online player itself, which is also what lets an offline participant be
     * eliminated with the roster change alone.</p>
     *
     * @param office the tick host's round
     * @param id participant id
     * @param server the running server, {@code null} only while it is shutting down
     * @return what the elimination did, with the survivor count
     * @throws NullPointerException when {@code office} or {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    static EliminationOutcome eliminate(RimsMatchOffice office, String id, MinecraftServer server) {
        return RimsEliminationChain.eliminate(office, id, effects(server));
    }

    /**
     * One participant leaving the server during a live round: the D-03 rule, event driven.
     *
     * <p>Only a still-alive participant of a round that is being fought is eliminated; a lobby
     * disconnect, a spectator and an operator walking out of {@code IDLE} change nothing. The effects
     * resolve the participant on the call, and the player is already on their way out, so this is the
     * {@code ELIMINATED_OFFLINE} path in practice: the roster changes, the announcement is skipped and
     * there is nobody to switch to spectator.</p>
     *
     * @param office the round the participant belongs to
     * @param player the player that disconnected
     * @param server the running server, {@code null} only while it is shutting down
     * @return the elimination, or empty when this disconnect must not eliminate anybody
     * @throws NullPointerException when {@code office} or {@code player} is {@code null}
     */
    static java.util.Optional<EliminationOutcome> disconnected(RimsMatchOffice office,
            ServerPlayer player, MinecraftServer server) {
        java.util.Objects.requireNonNull(office, "office");
        if (player == null) {
            return java.util.Optional.empty();
        }
        String id = RimsParticipantIds.of(player);
        if (!EliminationRules.shouldEliminate(office.flow().state(), office.roster(), id)) {
            return java.util.Optional.empty();
        }
        EliminationOutcome outcome = eliminate(office, id, server);
        if (outcome.eliminated()) {
            LOGGER.info("[RIMS] {} disconnected during {} and was eliminated: alive={}",
                    RimsCore.MOD_ID, id, office.flow().state(), outcome.alive());
        }
        return java.util.Optional.of(outcome);
    }

    /**
     * The server-side half of an elimination, for the chain and for
     * {@link RimsMatchOffice#leave(String, RimsEliminationEffects)}.
     *
     * <p>Resolves the participant's player by name on every call, so a participant who left the
     * server between the roster check and the effect is reported offline instead of throwing.</p>
     *
     * @param server the running server, {@code null} while none is attached
     * @return a port that looks players up on that server
     */
    static RimsEliminationEffects effects(MinecraftServer server) {
        return new ServerEffects(server);
    }

    /**
     * One player death: the legacy {@code rims_death >= 1 && alive} test, then the shared chain.
     *
     * <p>Does nothing unless {@link EliminationRules#shouldEliminate}
     * accepts the death, so a lobby, build or drop death leaves the player alone. On success the
     * roster drops the participant, the player is moved to the arena spectator spawn and switched to
     * spectator, the elimination is broadcast and logged, and the round outcome is left to the
     * already-mounted decision.</p>
     *
     * @param host the tick host that owns the round
     * @param player the player that died
     * @param source the fatal damage source, for the log line
     */
    private static void onPlayerDeath(RimsTickHost host, ServerPlayer player, DamageSource source) {
        RimsMatchOffice office = host.matchOffice();
        String id = RimsParticipantIds.of(player);
        if (!EliminationRules.shouldEliminate(office.flow().state(), office.roster(), id)) {
            return;
        }
        EliminationOutcome outcome = eliminate(office, id, player.level().getServer());
        if (outcome.eliminated()) {
            LOGGER.info("[RIMS] {} death-eliminated {}: cause={} alive={}",
                    RimsCore.MOD_ID, id, source.getMsgId(), outcome.alive());
        }
    }

    /**
     * Respawn correction: an eliminated participant stays a spectator <em>and</em> is sent back to
     * the arena spectator spawn, exactly like the elimination that made them one.
     *
     * <p>The decision lives in {@link RimsRespawnRecovery}, which is pure Java and tested without a
     * server; this method only adapts the player to its port.</p>
     *
     * @param host the tick host that owns the round
     * @param player the player that just respawned
     */
    private static void reapplyAfterRespawn(RimsTickHost host, ServerPlayer player) {
        RimsMatchOffice office = host.matchOffice();
        String id = RimsParticipantIds.of(player);
        RimsRespawnRecovery.recover(office, id, new PlayerRespawnEffects(player));
    }

    /**
     * {@link RimsEliminationEffects} over one {@link MinecraftServer}.
     *
     * <p>Every method looks the player up by roster id, so the three effects always describe the
     * same, current player even when the participant reconnected in between. A {@code null} server
     * (shutdown) reports nobody online, which turns an elimination into the roster-only path instead
     * of a crash.</p>
     */
    private static final class ServerEffects implements RimsEliminationEffects {
        private final MinecraftServer server;

        ServerEffects(MinecraftServer server) {
            this.server = server;
        }

        @Override
        public boolean isOnline(String id) {
            return player(id) != null;
        }

        @Override
        public boolean toSpectator(String id) {
            ServerPlayer player = player(id);
            // The service switches the game mode even when the arena is missing; the return value
            // only reports whether the teleport itself happened.
            return player != null && RimsArenaService.sendToSpectatorSpawn(player);
        }

        @Override
        public void announceElimination(String line) {
            if (server != null) {
                // PlayerList#broadcastSystemMessage(Component, boolean) hands the very component it
                // was given to every player's sendSystemMessage (the identity lambda in the pinned
                // 26.4.1 classes), so the colour survives the broadcast; the bare literal it used to
                // send rendered white, which is what the live server showed.
                server.getPlayerList().broadcastSystemMessage(
                        RimsFeedback.eliminationAnnouncement(line), false);
            }
        }

        private ServerPlayer player(String id) {
            return server == null ? null : server.getPlayerList().getPlayerByName(id);
        }
    }

    /**
     * {@link RimsRespawnEffects} over the player that just respawned.
     *
     * <p>Both methods are the same calls the elimination path makes: the game mode through
     * {@link ServerPlayer#setGameMode(GameType)} and the teleport through
     * {@link RimsArenaService#sendToSpectatorSpawn(ServerPlayer)}, which itself re-applies
     * {@code SPECTATOR} so a refused teleport never leaves the player able to keep fighting.</p>
     */
    private static final class PlayerRespawnEffects implements RimsRespawnEffects {
        private final ServerPlayer player;

        PlayerRespawnEffects(ServerPlayer player) {
            this.player = player;
        }

        @Override
        public void toSpectator(String id) {
            if (player.gameMode() != GameType.SPECTATOR) {
                player.setGameMode(GameType.SPECTATOR);
            }
        }

        @Override
        public boolean sendToSpectatorSpawn(String id) {
            return RimsArenaService.sendToSpectatorSpawn(player);
        }
    }
}
