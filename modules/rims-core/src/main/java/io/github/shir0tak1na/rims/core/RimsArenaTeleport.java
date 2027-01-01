package io.github.shir0tak1na.rims.core;

import java.util.Objects;

/**
 * Pure half of one arena teleport: the requested place, the place read back afterwards and the exact
 * sentence the service logs about it.
 *
 * <h2>Why the read-back is not the same thing as the request</h2>
 * <p>A live server run showed the two fight: {@code requested: ... -> rims:arena at 0, 140, 0} was
 * followed by {@code done: now=rims:arena at -319.5, 69, 103.5} - the dimension had changed while the
 * coordinates were still the ones the player came from, because a player teleport is applied in
 * stages (level first, position with the client acknowledgement). Logging the spawn again would hide
 * that; logging only the destination would lie about it. This class therefore keeps both, and
 * {@link Outcome#doneLine()} always renders the <em>measured</em> place, adding the target as context
 * only when the two differ.</p>
 *
 * <h2>Success is the return value</h2>
 * <p>{@code ServerPlayer#teleportTo} already answers whether the server accepted the move, so
 * {@link Mover#moveTo} returns exactly that verdict and is never assumed to have succeeded. A
 * {@code RuntimeException} out of the server is treated as the same refusal: warn and stay put, never
 * take the round down with a teleport.</p>
 *
 * <p>Pure Java: no Minecraft type is imported. Server thread only, like {@link RimsArenaService}.</p>
 */
final class RimsArenaTeleport {
    /** Two places closer than this are the same spot; a teleport is exact, a client echo need not be. */
    static final double SETTLED_EPSILON = 1.0E-4;

    /**
     * One dimension plus one position: what a player teleport needs and what it leaves behind.
     *
     * @param dimensionId fully qualified dimension id, e.g. {@code rims:arena}
     * @param x blocks east of the dimension origin
     * @param y feet height
     * @param z blocks south of the dimension origin
     */
    record Place(String dimensionId, double x, double y, double z) {
        Place {
            Objects.requireNonNull(dimensionId, "dimensionId");
            if (dimensionId.isBlank()) {
                throw new IllegalArgumentException("dimensionId must not be blank");
            }
            if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) {
                throw new IllegalArgumentException("a place must be finite");
            }
        }

        /** {@code rims:arena at 0.0, 140.0, 0.0}, the shape every teleport log line uses. */
        String describe() {
            return dimensionId + " at " + x + ", " + y + ", " + z;
        }
    }

    /**
     * The server side of one teleport, so the verdict and its log line need no live player.
     *
     * <p>Two calls, in this order: attempt the move, then read the place. The second call is the only
     * source of the coordinates in the {@code done} line, which is what makes an incomplete teleport
     * visible instead of invisible.</p>
     */
    interface Mover {
        /**
         * Asks the server to move the player and reports its verdict unchanged.
         *
         * @param target where the player should end up
         * @param yaw horizontal rotation to apply on arrival, degrees
         * @param pitch vertical rotation to apply on arrival, degrees
         * @return {@code true} when the server accepted the move
         */
        boolean moveTo(Place target, float yaw, float pitch);

        /** The dimension and position read after the attempt, never {@code null}. */
        Place where();
    }

    /**
     * What one teleport attempt did.
     *
     * @param participantId the participant the attempt was for
     * @param requested where the player was supposed to go
     * @param actual where the player was measured afterwards, {@code null} when unreadable
     * @param moved whether the server accepted the move
     * @param failure why it was refused, {@code null} for an accepted move
     */
    record Outcome(String participantId, Place requested, Place actual, boolean moved,
            String failure) {
        Outcome {
            Objects.requireNonNull(participantId, "participantId");
            Objects.requireNonNull(requested, "requested");
            if (participantId.isBlank()) {
                throw new IllegalArgumentException("participantId must not be blank");
            }
            if (moved && failure != null) {
                throw new IllegalArgumentException("an accepted teleport has no failure reason");
            }
            if (!moved && failure == null) {
                throw new IllegalArgumentException("a refused teleport needs a reason");
            }
        }

        /** Whether the player is measurably standing on the requested spot already. */
        boolean positionSettled() {
            return moved && actual != null && samePlace(requested, actual);
        }

        /**
         * The {@code done} line: always the measured place, plus the target when the two disagree.
         *
         * @return one sentence, without the {@code [RIMS]} prefix or the log level
         */
        String doneLine() {
            if (actual == null) {
                return "player=" + participantId + " now=unreadable (target "
                        + requested.describe() + ")";
            }
            String line = "player=" + participantId + " now=" + actual.describe();
            if (!positionSettled()) {
                line = line + " (target " + requested.describe()
                        + "; the coordinates arrive with the client acknowledgement)";
            }
            return line;
        }

        /**
         * The {@code refused} line: the target, the reason and where the player still is.
         *
         * @return one sentence, without the {@code [RIMS]} prefix or the log level
         */
        String refusedLine() {
            String now = actual == null ? "unreadable" : actual.describe();
            return "player=" + participantId + " target=" + requested.describe() + "; " + failure
                    + "; the player stays at " + now;
        }
    }

    private RimsArenaTeleport() {
    }

    /**
     * Compares two places by dimension and by position within {@link #SETTLED_EPSILON}.
     *
     * @param left one place, never {@code null}
     * @param right the other place, never {@code null}
     * @return {@code true} when both describe the same spot
     */
    static boolean samePlace(Place left, Place right) {
        Objects.requireNonNull(left, "left");
        Objects.requireNonNull(right, "right");
        return left.dimensionId().equals(right.dimensionId())
                && Math.abs(left.x() - right.x()) <= SETTLED_EPSILON
                && Math.abs(left.y() - right.y()) <= SETTLED_EPSILON
                && Math.abs(left.z() - right.z()) <= SETTLED_EPSILON;
    }

    /**
     * Runs one attempt: ask, then measure. Never throws for a refused or broken teleport.
     *
     * @param participantId the participant the attempt is for
     * @param requested where the player should go
     * @param yaw rotation to apply on arrival, degrees
     * @param pitch rotation to apply on arrival, degrees
     * @param mover the server side of the move
     * @return what happened, never {@code null}
     * @throws NullPointerException when any argument is {@code null}
     */
    static Outcome attempt(String participantId, Place requested, float yaw, float pitch,
            Mover mover) {
        Objects.requireNonNull(participantId, "participantId");
        Objects.requireNonNull(requested, "requested");
        Objects.requireNonNull(mover, "mover");
        boolean moved;
        String failure = null;
        try {
            moved = mover.moveTo(requested, yaw, pitch);
        } catch (RuntimeException thrown) {
            moved = false;
            failure = "the teleport threw " + thrown;
        }
        Place actual = null;
        try {
            actual = mover.where();
        } catch (RuntimeException unreadable) {
            actual = null;
        }
        if (!moved && failure == null) {
            failure = "the server refused the teleport";
        }
        return new Outcome(participantId, requested, actual, moved, moved ? null : failure);
    }

    /**
     * The outcome of a teleport that was never attempted, e.g. an arena dimension that is not loaded.
     *
     * @param participantId the participant the attempt was for
     * @param requested where the player should have gone
     * @param actual where the player still is, {@code null} when unknown
     * @param reason why nothing was attempted
     * @return a refused outcome carrying that reason
     * @throws NullPointerException when any argument but {@code actual} is {@code null}
     */
    static Outcome notAttempted(String participantId, Place requested, Place actual, String reason) {
        Objects.requireNonNull(reason, "reason");
        return new Outcome(participantId, requested, actual, false, reason);
    }
}
