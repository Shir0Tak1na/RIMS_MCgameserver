package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.games.pubb.zone.PubbZonePlan;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * The particle ring, tuned to the legacy {@code pubb:zone/display} look.
 *
 * <h2>The legacy look</h2>
 * <ul>
 *   <li>current ring: {@code dust(0.20, 0.70, 1.00)} at scale 3.20, drawn within sixteen blocks of
 *       the player;</li>
 *   <li>target ring: {@code dust(0.80, 0.25, 1.00)} at scale 1.80, within eight blocks;</li>
 *   <li>ring centre: {@code dust(1.00, 0.30, 0.85)} at scale 3.50 plus an {@code end_rod} glint, every
 *       five ticks;</li>
 *   <li>height: {@code ~0.48} above the <b>player</b>, not above the terrain - the wall follows the eye
 *       line, which is why it reads as a wall on any ground;</li>
 *   <li>step: {@code 0.125} blocks between particles, so the line is continuous at range.</li>
 * </ul>
 *
 * <p>Vanilla clients render these without any client mod, and nothing collides - the maintainer chose
 * this over the world border, whose texture cannot be separated from its collision on a vanilla
 * client.</p>
 */
final class PubbZoneVisual {
    /** Blocks between two particles, the legacy {@code #d_pos += 125} milli-blocks. */
    static final double STEP_BLOCKS = 0.125D;

    /** How far the current ring is drawn from the player, the legacy style A range. */
    static final int CURRENT_RANGE = 16;

    /** How far the target ring is drawn, the legacy style B range. */
    static final int TARGET_RANGE = 8;

    /** Height above the player's feet, the legacy {@code ~0.48}. */
    static final double EYE_OFFSET = 0.48D;

    /** Light blue, the current ring. */
    private static final DustParticleOptions CURRENT_DUST =
            new DustParticleOptions(0x33B3FF, 3.20F);

    /** Purple, the ring being planned. */
    private static final DustParticleOptions TARGET_DUST =
            new DustParticleOptions(0xCC40FF, 1.80F);

    /** Magenta, the ring centre. */
    private static final DustParticleOptions CENTRE_DUST =
            new DustParticleOptions(0xFF4DD9, 3.50F);

    /** Which of the two rings is being drawn. */
    enum Style {
        /** The current ring, light blue within sixteen blocks. */
        CURRENT(CURRENT_DUST, CURRENT_RANGE),
        /** The planned ring, purple within eight blocks. */
        TARGET(TARGET_DUST, TARGET_RANGE);

        private final DustParticleOptions dust;
        private final int range;

        Style(DustParticleOptions dust, int range) {
            this.dust = dust;
            this.range = range;
        }
    }

    private PubbZoneVisual() {
    }

    /**
     * Draws one ring for every player inside it or close to it.
     *
     * @param arena the loaded arena level
     * @param ring the ring to draw
     * @param style which ring, current or target
     * @return how many particles were sent
     * @throws NullPointerException when an argument is {@code null}
     */
    static int draw(ServerLevel arena, PubbZonePlan.Ring ring, Style style) {
        java.util.Objects.requireNonNull(arena, "arena");
        java.util.Objects.requireNonNull(ring, "ring");
        java.util.Objects.requireNonNull(style, "style");
        int sent = 0;
        for (ServerPlayer player : arena.players()) {
            sent += drawFor(player, ring, style);
        }
        return sent;
    }

    /**
     * Draws one ring for one player, clipped to the style's range around them.
     *
     * @param player the receiving player, whose height anchors the wall
     * @param ring the ring
     * @param style which ring, current or target
     * @return how many particles were sent to that player
     */
    static int drawFor(ServerPlayer player, PubbZonePlan.Ring ring, Style style) {
        double range = style.range;
        double y = player.getY() + EYE_OFFSET;
        double minX = PubbZonePlan.MILLI == 0 ? 0.0D : (ring.centerXMilli() - ring.sizeMilli() / 2) / (double) PubbZonePlan.MILLI;
        double maxX = (ring.centerXMilli() + ring.sizeMilli() / 2) / (double) PubbZonePlan.MILLI;
        double minZ = (ring.centerZMilli() - ring.sizeMilli() / 2) / (double) PubbZonePlan.MILLI;
        double maxZ = (ring.centerZMilli() + ring.sizeMilli() / 2) / (double) PubbZonePlan.MILLI;
        double px = player.getX();
        double pz = player.getZ();
        int sent = 0;
        sent += lineX(player, style.dust, y, clamp(px - range, minX, maxX), clamp(px + range, minX, maxX), minZ);
        sent += lineX(player, style.dust, y, clamp(px - range, minX, maxX), clamp(px + range, minX, maxX), maxZ);
        sent += lineZ(player, style.dust, y, clamp(pz - range, minZ, maxZ), clamp(pz + range, minZ, maxZ), minX);
        sent += lineZ(player, style.dust, y, clamp(pz - range, minZ, maxZ), clamp(pz + range, minZ, maxZ), maxX);
        return sent;
    }

    /**
     * Draws the centre marker: magenta dust plus an end-rod glint, the legacy {@code pillar_point}.
     *
     * @param player the receiving player
     * @param ring the ring whose centre is marked
     * @return how many particles were sent
     */
    static int drawCentre(ServerPlayer player, PubbZonePlan.Ring ring) {
        double y = player.getY() + EYE_OFFSET;
        double x = ring.centerXMilli() / (double) PubbZonePlan.MILLI;
        double z = ring.centerZMilli() / (double) PubbZonePlan.MILLI;
        send(player, CENTRE_DUST, x, y, z, 0.16F, 0.06F, 0.16F, 0.0F);
        send(player, ParticleTypes.END_ROD, x, y, z, 0.08F, 0.08F, 0.08F, 0.02F);
        return 2;
    }

    private static int lineX(ServerPlayer player, DustParticleOptions dust, double y, double from,
            double to, double z) {
        int sent = 0;
        for (double x = from; x <= to; x += STEP_BLOCKS) {
            send(player, dust, x, y, z, 0.0F, 0.3F, 0.0F, 0.0F);
            sent++;
        }
        return sent;
    }

    private static int lineZ(ServerPlayer player, DustParticleOptions dust, double y, double from,
            double to, double x) {
        int sent = 0;
        for (double z = from; z <= to; z += STEP_BLOCKS) {
            send(player, dust, x, y, z, 0.0F, 0.3F, 0.0F, 0.0F);
            sent++;
        }
        return sent;
    }

    /** One particle packet to one player, the legacy {@code particle ... force @s}. */
    private static void send(ServerPlayer player, net.minecraft.core.particles.ParticleOptions particle,
            double x, double y, double z, float spreadX, float spreadY, float spreadZ, float speed) {
        player.connection.send(new ClientboundLevelParticlesPacket(particle, false, false, x, y, z,
                spreadX, spreadY, spreadZ, speed, 1));
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
