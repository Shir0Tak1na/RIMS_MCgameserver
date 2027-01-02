package io.github.shir0tak1na.rims.games.pubb.trap;

import java.util.Locale;

/**
 * The four traps' rules, transcribed from the legacy {@code trap/*}.
 *
 * <table>
 *   <caption>traps</caption>
 *   <tr><th>trap</th><th>type</th><th>radius</th><th>effect</th></tr>
 *   <tr><td>mine</td><td>1</td><td>2</td><td>end crystal detonation</td></tr>
 *   <tr><td>pitfall</td><td>2</td><td>3</td><td>7x7 pit five blocks down</td></tr>
 *   <tr><td>dread</td><td>3</td><td>3</td><td>darkness/blindness/mining fatigue/nausea 42</td></tr>
 *   <tr><td>reveal</td><td>4</td><td>14</td><td>glowing/slowness 40</td></tr>
 * </table>
 *
 * <p>Every trap arms after {@link #ARM_TICKS} ticks. Pure Java.</p>
 */
public final class PubbTrapRules {
    /** Ticks before a placed trap can trigger. */
    public static final int ARM_TICKS = 20;

    /** The four traps with their legacy type numbers and radii. */
    public enum Type {
        /** Type 1: an end crystal explosion within two blocks. */
        MINE(1, 2),
        /** Type 2: a pit within three blocks. */
        PITFALL(2, 3),
        /** Type 3: heavy debuffs within three blocks. */
        DREAD(3, 3),
        /** Type 4: reveals and slows within fourteen blocks. */
        REVEAL(4, 14);

        private final int legacyType;
        private final int radius;

        Type(int legacyType, int radius) {
            this.legacyType = legacyType;
            this.radius = radius;
        }

        /** The legacy {@code rx_trap_type} number. */
        public int legacyType() {
            return legacyType;
        }

        /** The trigger radius in blocks. */
        public int radius() {
            return radius;
        }

        /** The item-ish id of the trap, {@code rims:trap_<name>}. */
        public String itemId() {
            return "rims:trap_" + name().toLowerCase(Locale.ROOT);
        }
    }

    private PubbTrapRules() {
    }

    /**
     * The trap an item id names.
     *
     * @param itemId the id, for example {@code rims:trap_dread}
     * @return the trap, empty when unknown
     */
    public static java.util.Optional<Type> fromItemId(String itemId) {
        java.util.Objects.requireNonNull(itemId, "itemId");
        for (Type type : Type.values()) {
            if (type.itemId().equals(itemId)) {
                return java.util.Optional.of(type);
            }
        }
        return java.util.Optional.empty();
    }
}
