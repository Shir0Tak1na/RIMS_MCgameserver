package io.github.shir0tak1na.rims.games.pubb.rocket;

import java.util.Optional;

/**
 * The seven rockets' impact rules, transcribed from the legacy {@code projectile/impact/*}.
 *
 * <table>
 *   <caption>impacts</caption>
 *   <tr><th>rocket</th><th>radius</th><th>damage</th></tr>
 *   <tr><td>emt</td><td>7</td><td>-</td></tr>
 *   <tr><td>shockwave</td><td>5</td><td>6.0</td></tr>
 *   <tr><td>purifier</td><td>6</td><td>-</td></tr>
 *   <tr><td>impact</td><td>6 (damage) / 8 (knockback)</td><td>12.0</td></tr>
 *   <tr><td>cluster</td><td>-</td><td>-</td></tr>
 *   <tr><td>warp</td><td>-</td><td>-</td></tr>
 *   <tr><td>cobweb</td><td>NEEDS SPEC</td><td>-</td></tr>
 * </table>
 *
 * <p>Pure Java: the host applies the rule to the world.</p>
 */
public final class PubbRocketRules {
    /** The seven rockets, matching the legacy {@code rx_type} numbers 1..7. */
    public enum Type {
        /** 1: drops inventories and throws entities within seven blocks. */
        EMT(1),
        /** 2: explosion damage plus slowness, blindness and darkness within five. */
        SHOCKWAVE(2),
        /** 3: clears every status effect within six. */
        PURIFIER(3),
        /** 4: spider web spread, still NEEDS SPEC. */
        COBWEB(4),
        /** 5: heavy knockback with twelve damage. */
        IMPACT(5),
        /** 6: pulls the shooter back to the last safe spot. */
        WARP(6),
        /** 7: four fuse-60 TNT at the impact. */
        CLUSTER(7);

        private final int legacyType;

        Type(int legacyType) {
            this.legacyType = legacyType;
        }

        /** The legacy {@code rx_type} number. */
        public int legacyType() {
            return legacyType;
        }

        /** The item id of the rocket, {@code rims:rocket_<name>}. */
        public String itemId() {
            return "rims:rocket_" + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** One impact rule. */
    public record Rule(Type type, int radius, double damage) {
    }

    private PubbRocketRules() {
    }

    /**
     * The impact rule of one rocket.
     *
     * @param type the rocket
     * @return its radius and damage, {@code radius 0} when the rocket has no area effect
     * @throws NullPointerException when {@code type} is {@code null}
     */
    public static Rule of(Type type) {
        java.util.Objects.requireNonNull(type, "type");
        return switch (type) {
            case EMT -> new Rule(type, 7, 0.0D);
            case SHOCKWAVE -> new Rule(type, 5, 6.0D);
            case PURIFIER -> new Rule(type, 6, 0.0D);
            case COBWEB -> new Rule(type, 0, 0.0D);
            case IMPACT -> new Rule(type, 6, 12.0D);
            case WARP -> new Rule(type, 0, 0.0D);
            case CLUSTER -> new Rule(type, 0, 0.0D);
        };
    }

    /**
     * The rocket an item id names.
     *
     * @param itemId the item id, for example {@code rims:rocket_emt}
     * @return the rocket, empty when the id is not a rocket
     * @throws NullPointerException when {@code itemId} is {@code null}
     */
    public static Optional<Type> fromItemId(String itemId) {
        java.util.Objects.requireNonNull(itemId, "itemId");
        for (Type type : Type.values()) {
            if (type.itemId().equals(itemId)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }

    /**
     * The rocket a projectile tag names, the tag the host puts on a fired arrow.
     *
     * @param tag the entity tag, for example {@code rims_rocket_emt}
     * @return the rocket, empty when the tag is not a rocket
     */
    public static Optional<Type> fromTag(String tag) {
        java.util.Objects.requireNonNull(tag, "tag");
        String prefix = "rims_rocket_";
        if (!tag.startsWith(prefix)) {
            return Optional.empty();
        }
        String name = tag.substring(prefix.length()).toUpperCase(java.util.Locale.ROOT);
        for (Type type : Type.values()) {
            if (type.name().equals(name)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
