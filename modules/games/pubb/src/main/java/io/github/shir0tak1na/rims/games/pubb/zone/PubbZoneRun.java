package io.github.shir0tak1na.rims.games.pubb.zone;

import java.util.Objects;

/**
 * The ring timeline of one round: prepare, shrink, next tier, all the way to the deathmatch.
 *
 * <h2>Shape</h2>
 * <p>Each tier is a prepare phase followed by a shrink. The prepare phase is the legacy countdown
 * before a ring starts moving ({@code zone/phase0..4}); the shrink interpolates the four edges over
 * {@link PubbZonePlan#shrinkTicks(int)} ticks; when it ends, the next tier plans its target around the
 * anchor. Tier 6 is the deathmatch and shrinks to zero.</p>
 *
 * <p>Pure Java: the Minecraft side only asks for {@link #ring()} and applies damage; the timeline
 * itself is a plain unit test.</p>
 */
public final class PubbZoneRun {
    /** Where the run is. */
    public enum Phase {
        /** Counting down before the shrink starts. */
        PREPARE,
        /** The ring is moving. */
        SHRINK,
        /** The deathmatch ring finished. */
        FINISHED
    }

    /** Ticks of the prepare phase before a shrink, the legacy pre-shrink countdown. */
    public static final int PREPARE_TICKS = 200;

    private final int anchorX;
    private final int anchorZ;
    private final long seed;
    private PubbZonePlan.Ring current;
    private PubbZonePlan.Ring from;
    private PubbZonePlan.Ring to;
    private PubbZonePlan.Ring pending;
    private Phase phase = Phase.PREPARE;
    private int tier = 1;
    private int ticksInPhase;

    private PubbZoneRun(int anchorX, int anchorZ, long seed) {
        this.anchorX = anchorX;
        this.anchorZ = anchorZ;
        this.seed = seed;
        this.current = PubbZonePlan.initial(anchorX, anchorZ);
        this.pending = PubbZonePlan.plan(anchorX, anchorZ, current.sizeMilli(), tier, seed);
    }

    /**
     * Starts a run at the opening ring.
     *
     * @param anchorX the opening anchor block x, {@code -120..119}
     * @param anchorZ the opening anchor block z
     * @param seed the planning seed; the same seed always yields the same ring sequence
     * @return the run, in its first prepare phase
     */
    public static PubbZoneRun start(int anchorX, int anchorZ, long seed) {
        return new PubbZoneRun(anchorX, anchorZ, seed);
    }

    /**
     * Advances one server tick.
     *
     * <p>A prepare phase ends into the shrink of its tier; a shrink interpolates the ring and, once
     * complete, moves to the next tier's prepare or to {@link Phase#FINISHED} after the deathmatch.</p>
     */
    public void tick() {
        if (phase == Phase.FINISHED) {
            return;
        }
        ticksInPhase++;
        if (phase == Phase.PREPARE) {
            if (ticksInPhase >= PREPARE_TICKS) {
                from = current;
                to = pending;
                phase = Phase.SHRINK;
                ticksInPhase = 0;
            }
            return;
        }
        int total = PubbZonePlan.shrinkTicks(tier);
        if (ticksInPhase >= total) {
            current = to;
            ticksInPhase = 0;
            tier++;
            if (tier > PubbZonePlan.DEATHMATCH_TIER) {
                phase = Phase.FINISHED;
                return;
            }
            phase = Phase.PREPARE;
            pending = PubbZonePlan.plan(anchorX, anchorZ, current.sizeMilli(), tier, seed + tier);
            return;
        }
        current = from.interpolateTo(to, ticksInPhase, total);
    }

    /** The ring as of this tick. */
    public PubbZonePlan.Ring ring() {
        return current;
    }

    /** The ring this tier is moving to; equal to {@link #ring()} once the shrink is done. */
    public PubbZonePlan.Ring target() {
        return phase == Phase.SHRINK ? to : pending;
    }

    /** The current tier, 1..6; 6 is the deathmatch. */
    public int tier() {
        return Math.min(tier, PubbZonePlan.DEATHMATCH_TIER);
    }

    /** Where the run is. */
    public Phase phase() {
        return phase;
    }

    /** Ticks left in the current phase. */
    public int ticksLeft() {
        int total = phase == Phase.PREPARE ? PREPARE_TICKS : PubbZonePlan.shrinkTicks(tier());
        return Math.max(0, total - ticksInPhase);
    }

    /** Whether the deathmatch ring has closed. */
    public boolean finished() {
        return phase == Phase.FINISHED;
    }

    @Override
    public String toString() {
        return "PubbZoneRun[tier=" + tier() + " phase=" + phase + " left=" + ticksLeft()
                + " size=" + ring().sizeBlocks() + "]";
    }
}
