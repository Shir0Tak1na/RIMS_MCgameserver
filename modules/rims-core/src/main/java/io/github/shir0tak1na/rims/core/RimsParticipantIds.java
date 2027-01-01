package io.github.shir0tak1na.rims.core;

import net.minecraft.server.level.ServerPlayer;

/**
 * The one place that maps a {@link ServerPlayer} to the roster's participant id.
 *
 * <p>{@code MatchRoster} accepts any stable {@code String} and never parses it. The composition
 * root chose the vanilla player name, because the legacy datapack addressed players by name in
 * {@code pubb:game/eliminate} and in the scoreboards it replaced, and every caller has to agree on
 * that choice: {@code /pubbgame join|leave|eliminate}, {@code /pubbgame status} and the death
 * listener. Switching to {@code getUUID()} later changes this method only; the roster, the office
 * and their pure tests never see a Minecraft type.</p>
 */
final class RimsParticipantIds {
    private RimsParticipantIds() {
    }

    /**
     * Participant id of one player: the vanilla player name.
     *
     * @param player the player, never {@code null}
     * @return the id the roster knows the player by
     */
    static String of(ServerPlayer player) {
        return player.getName().getString();
    }
}
