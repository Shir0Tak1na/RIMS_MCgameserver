package io.github.shir0tak1na.rims.games.pubb.zone;

import java.util.Objects;
import java.util.Optional;
import java.util.Random;

/**
 * The bombardment of one phase, the legacy {@code pubb:bomb} state machine.
 *
 * <h2>States</h2>
 * <ul>
 *   <li>{@code IDLE}: nothing scheduled;</li>
 *   <li>{@code PLANNING}: a random delay before the first mark;</li>
 *   <li>{@code WARNING}: thirty ticks of warnings, then the attack begins;</li>
 *   <li>{@code ACTIVE}: one drop every {@link #DROP_INTERVAL_TICKS} ticks for {@link #ACTIVE_TICKS}.
 * </ul>
 *
 * <h2>Legacy numbers</h2>
 * <p>A bombardment is only planned while the ring is larger than {@link #MIN_RING_BLOCKS} (the legacy
 * {@code z_s > 24000}); the first-delay is {@code random(0..1000) * (window - 700) / 1000 + 20} ticks,
 * the active phase lasts 300 ticks, drops land within ±12 blocks of the centre, alternate TNT and
 * fireballs, and arrive every 7 ticks.</p>
 *
 * <p>Pure Java: the host asks {@link #pollDrop()} for the drops to spawn.</p>
 */
public final class PubbBombRun {
    /** Where the bombardment is. */
    public enum State {
        /** Nothing scheduled. */
        IDLE,
        /** Waiting for the first mark. */
        PLANNING,
        /** About to start; the warnings are the host's job. */
        WARNING,
        /** Dropping. */
        ACTIVE
    }

    /** What falls. */
    public enum Kind {
        /** A lit TNT block. */
        TNT,
        /** A ghast fireball. */
        FIREBALL
    }

    /** One drop: a block position inside the ±{@link #SPREAD_BLOCKS} box of the centre. */
    public record Drop(int x, int z, Kind kind) {
    }

    /** Rings at or below this size are never bombarded, the legacy {@code z_s <= 24000}. */
    public static final int MIN_RING_BLOCKS = 24;

    /** Ticks of the warning phase, the legacy countdown to {@code bomb/begin}. */
    public static final int WARNING_TICKS = 60;

    /** Ticks of the active phase, the legacy {@code cd = 300} at {@code bomb/begin}. */
    public static final int ACTIVE_TICKS = 300;

    /** Ticks between two drops, the legacy {@code dcd = 7}. */
    public static final int DROP_INTERVAL_TICKS = 7;

    /** Half-size of the drop box around the centre, the legacy {@code random(-12..12)}. */
    public static final int SPREAD_BLOCKS = 12;

    private final Random random;
    private State state = State.IDLE;
    private int countdown;
    private int activeLeft;
    private int dropCooldown;
    private int centerX;
    private int centerZ;
    private boolean alternate;
    private boolean pending;

    private PubbBombRun(long seed) {
        this.random = new Random(seed);
    }

    /**
     * Starts an idle bombardment.
     *
     * @param seed the planning seed
     * @return the state machine, {@link State#IDLE}
     */
    public static PubbBombRun start(long seed) {
        return new PubbBombRun(seed);
    }

    /**
     * Schedules the bombardment of one phase, the legacy {@code bomb/plan}.
     *
     * @param ringBlocks the ring size in blocks; at or below {@link #MIN_RING_BLOCKS} nothing is scheduled
     * @param windowTicks the ticks this phase offers; the legacy margin of 700 is subtracted
     * @param centerX the ring centre x, the mark's anchor
     * @param centerZ the ring centre z
     * @return {@code true} when a bombardment was scheduled
     */
    public boolean plan(int ringBlocks, int windowTicks, int centerX, int centerZ) {
        if (ringBlocks <= MIN_RING_BLOCKS) {
            state = State.IDLE;
            return false;
        }
        int span = Math.max(0, windowTicks - 700);
        countdown = random.nextInt(1001) * span / 1000 + 20;
        this.centerX = centerX;
        this.centerZ = centerZ;
        state = State.PLANNING;
        return true;
    }

    /**
     * Advances one server tick.
     *
     * @return the state after the tick
     */
    public State tick() {
        switch (state) {
            case PLANNING -> {
                if (--countdown <= 0) {
                    state = State.WARNING;
                    countdown = WARNING_TICKS;
                }
            }
            case WARNING -> {
                if (--countdown <= 0) {
                    state = State.ACTIVE;
                    activeLeft = ACTIVE_TICKS;
                    dropCooldown = 0;
                }
            }
            case ACTIVE -> {
                activeLeft--;
                if (activeLeft <= 0) {
                    state = State.IDLE;
                    return state;
                }
                if (--dropCooldown <= 0) {
                    dropCooldown = DROP_INTERVAL_TICKS;
                    pending = true;
                }
            }
            default -> {
            }
        }
        return state;
    }

    /**
     * Takes the drop that is due this tick, if any.
     *
     * @return the drop to spawn, empty when none is due
     */
    public Optional<Drop> pollDrop() {
        if (state != State.ACTIVE || !pending) {
            return Optional.empty();
        }
        pending = false;
        int x = centerX + random.nextInt(SPREAD_BLOCKS * 2 + 1) - SPREAD_BLOCKS;
        int z = centerZ + random.nextInt(SPREAD_BLOCKS * 2 + 1) - SPREAD_BLOCKS;
        alternate = !alternate;
        return Optional.of(new Drop(x, z, alternate ? Kind.TNT : Kind.FIREBALL));
    }

    /** Where the bombardment is. */
    public State state() {
        return state;
    }

    /** Ticks left in the current state, {@code 0} when idle. */
    public int countdown() {
        return countdown;
    }

    /** Drops left in the active phase. */
    public int activeLeft() {
        return activeLeft;
    }
}
