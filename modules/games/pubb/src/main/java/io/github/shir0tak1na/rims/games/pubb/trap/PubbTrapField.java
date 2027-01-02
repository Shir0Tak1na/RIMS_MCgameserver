package io.github.shir0tak1na.rims.games.pubb.trap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * The placed traps of one round: arming, triggering and owner cleanup.
 *
 * <h2>Triggers</h2>
 * <p>A trap arms after {@link PubbTrapRules#ARM_TICKS} ticks and triggers when a viewer is within its
 * radius on the horizontal plane. A triggered trap is removed and reported once, so a single trap can
 * never fire twice.</p>
 *
 * <p>Pure Java: the host applies the effects the report names.</p>
 */
public final class PubbTrapField {
    /** One placed trap. */
    public record Trap(int id, PubbTrapRules.Type type, int x, int y, int z, String ownerId, int age) {
        /** Whether the trap has finished arming. */
        public boolean armed() {
            return age >= PubbTrapRules.ARM_TICKS;
        }

        /** Whether a position is within the horizontal radius. */
        public boolean inRange(double viewerX, double viewerZ) {
            double dx = viewerX - (x + 0.5D);
            double dz = viewerZ - (z + 0.5D);
            return dx * dx + dz * dz <= (double) type.radius() * type.radius();
        }
    }

    /** A viewer that can trigger a trap. */
    public record Viewer(String id, double x, double z) {
    }

    /** A trap that just fired and at whom. */
    public record Triggered(Trap trap, Viewer viewer) {
    }

    private final Map<Integer, Trap> traps = new HashMap<>();
    private int nextId = 1;

    /**
     * Places one trap.
     *
     * @param type the trap
     * @param x the block x
     * @param y the block y
     * @param z the block z
     * @param ownerId the placer
     * @return the placed trap
     * @throws NullPointerException when an argument is {@code null}
     */
    public Trap place(PubbTrapRules.Type type, int x, int y, int z, String ownerId) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(ownerId, "ownerId");
        Trap trap = new Trap(nextId++, type, x, y, z, ownerId, 0);
        traps.put(trap.id(), trap);
        return trap;
    }

    /**
     * Advances every trap one tick and returns the ones that fired.
     *
     * @param viewers the players that can trigger a trap this tick
     * @return the traps that fired, in placement order
     * @throws NullPointerException when {@code viewers} is {@code null}
     */
    public List<Triggered> tick(List<Viewer> viewers) {
        Objects.requireNonNull(viewers, "viewers");
        List<Triggered> fired = new ArrayList<>();
        List<Integer> remove = new ArrayList<>();
        for (Trap trap : traps.values()) {
            Trap aged = new Trap(trap.id(), trap.type(), trap.x(), trap.y(), trap.z(), trap.ownerId(),
                    trap.age() + 1);
            if (!aged.armed()) {
                traps.put(aged.id(), aged);
                continue;
            }
            Optional<Viewer> hit = viewers.stream().filter(viewer -> aged.inRange(viewer.x(), viewer.z()))
                    .findFirst();
            if (hit.isEmpty()) {
                traps.put(aged.id(), aged);
                continue;
            }
            fired.add(new Triggered(aged, hit.get()));
            remove.add(aged.id());
        }
        remove.forEach(traps::remove);
        return fired;
    }

    /**
     * Removes every trap a player placed, the legacy {@code trap/cleanup/owner}.
     *
     * @param ownerId the placer
     * @return how many traps were removed
     * @throws NullPointerException when {@code ownerId} is {@code null}
     */
    public int removeOwner(String ownerId) {
        Objects.requireNonNull(ownerId, "ownerId");
        int before = traps.size();
        traps.values().removeIf(trap -> trap.ownerId().equals(ownerId));
        return before - traps.size();
    }

    /** How many traps are placed. */
    public int size() {
        return traps.size();
    }

    /** Forgets every trap. */
    public void clear() {
        traps.clear();
    }
}
