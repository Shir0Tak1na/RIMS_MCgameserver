package io.github.shir0tak1na.rims.games.pubb.items;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

/** Attack-hit facade mapping the six PUBB interference weapons onto their slot mutations. */
public final class PubbInterferenceRules {
    public enum Tool { POLLUTION_SWORD, EROSION_SWORD, TIDY_MASTER, QILIN_BOW, CORRUPTION_SWORD, DISARM_ROD }

    public record AttackResult(PubbInventory inventory, List<PubbInventory.Stack> drops, String effect) {}

    public record QilinResult(PubbPlayerInventory inventory, int slot, PubbInventory.Stack removed, String effect) {
        public boolean changed() { return slot >= 0; }
    }

    public record DisarmResult(PubbPlayerInventory inventory, PubbInventory.Stack mainhand,
                               PubbInventory.Stack offhand, String effect) {
        public boolean changed() { return mainhand != null || offhand != null; }
    }

    private PubbInterferenceRules() {}

    /** Canonical authored ids from the legacy datapack plus the aliases shipped by the first port. */
    public static Optional<Tool> fromItemId(String itemId) {
        if (itemId == null) return Optional.empty();
        return switch (itemId) {
            case "rims:interfere_pollution", "rims:pubb/pollution_sword" -> Optional.of(Tool.POLLUTION_SWORD);
            case "rims:interfere_erosion", "rims:pubb/erosion_sword" -> Optional.of(Tool.EROSION_SWORD);
            case "rims:interfere_shuffler", "rims:pubb/tidy_master" -> Optional.of(Tool.TIDY_MASTER);
            case "rims:interfere_qilin", "rims:pubb/qilin_bow" -> Optional.of(Tool.QILIN_BOW);
            case "rims:interfere_corruption", "rims:pubb/corruption_sword" -> Optional.of(Tool.CORRUPTION_SWORD);
            case "rims:interfere_disarm", "rims:pubb/disarm_rod" -> Optional.of(Tool.DISARM_ROD);
            default -> Optional.empty();
        };
    }

    /** Applies one of the four 36-slot melee tools; qilin and disarm use their own entry points. */
    public static AttackResult onHit(Tool tool, PubbInventory target, RandomGenerator random) {
        switch (tool) {
            case POLLUTION_SWORD: {
                PubbInventory.InsertOutcome result = PubbInterferenceTools.pollute(target);
                List<PubbInventory.Stack> drops = result.dropped()
                        ? List.of(new PubbInventory.Stack(PubbInterferenceTools.POLLUTION_PANE, 1, ""))
                        : List.of();
                return new AttackResult(result.inventory(), drops, "pollute");
            }
            case EROSION_SWORD: {
                PubbInventory.ErodeOutcome result = target.erode(random);
                return new AttackResult(result.inventory(), List.of(), result.changed() ? "erode" : "noop_empty");
            }
            case TIDY_MASTER:
                return new AttackResult(PubbInterferenceTools.tidyMaster(target, random), List.of(), "tidy_master");
            case CORRUPTION_SWORD: {
                PubbInventory.CorruptOutcome result = target.corrupt(random);
                List<PubbInventory.Stack> drops = result.dropped() && result.replacement() != null
                        ? List.of(result.replacement())
                        : List.of();
                return new AttackResult(result.inventory(), drops, result.replacement() == null ? "noop_empty" : "corrupt");
            }
            case QILIN_BOW, DISARM_ROD:
                throw new IllegalArgumentException("tool requires its dedicated entry point: " + tool);
            default:
                throw new IllegalArgumentException("unknown tool: " + tool);
        }
    }

    /** Qilin bow arrow hit: circular scan of the 40-slot armory; the first disarmable stack is destroyed whole. */
    public static QilinResult onArrowHit(Tool tool, PubbPlayerInventory target, RandomGenerator random) {
        if (tool != Tool.QILIN_BOW) throw new IllegalArgumentException("not a qilin tool: " + tool);
        int start = random.nextInt(PubbInterferenceTools.QILIN_SCAN_SLOTS);
        int slot = PubbInterferenceTools.firstDisarmableSlot(target, start);
        if (slot < 0) return new QilinResult(target, -1, null, "noop_empty");
        PubbInventory.Stack removed = target.slot(slot);
        return new QilinResult(target.clear(slot), slot, removed, "qilin_disarm");
    }

    /**
     * Which tool one landed hit may use, given what actually delivered it.
     *
     * <p>The hit is resolved from the delivery, not from the attacker's hand: a projectile carries the
     * weapon that fired it (R-001), so swapping items while the arrow flies can neither move the qilin
     * effect onto a plain arrow nor lose it from a qilin one. A melee swing keeps reading the hand,
     * because a swing has no earlier moment to record - but the qilin bow is projectile-only, so a
     * melee hit can never disarm.</p>
     *
     * @param projectile whether the damage came from a projectile
     * @param shotTool the weapon recorded when that projectile was fired, empty when it has none
     * @param handTool the weapon the attacker holds right now
     * @return the tool this hit may apply, empty for a plain hit
     * @throws NullPointerException when an optional is {@code null}
     */
    public static Optional<Tool> hitTool(boolean projectile, Optional<Tool> shotTool,
            Optional<Tool> handTool) {
        Objects.requireNonNull(shotTool, "shotTool");
        Objects.requireNonNull(handTool, "handTool");
        if (projectile) {
            // Untracked projectile, plain arrow, recorder missed the spawn: a plain hit, never a guess.
            return shotTool.filter(tool -> tool == Tool.QILIN_BOW);
        }
        return handTool.filter(tool -> tool != Tool.QILIN_BOW);
    }

    /** Disarm: destroys the target mainhand and offhand; consuming the attacker item stays in the adapter. */
    public static DisarmResult onDisarm(PubbPlayerInventory target, int mainhandIndex) {
        Objects.checkIndex(mainhandIndex, PubbPlayerInventory.STORAGE_SLOTS);
        PubbInventory.Stack mainhand = target.slot(mainhandIndex);
        PubbInventory.Stack offhand = target.slot(PubbPlayerInventory.OFFHAND_SLOT);
        PubbPlayerInventory next = target.clear(mainhandIndex).clear(PubbPlayerInventory.OFFHAND_SLOT);
        return new DisarmResult(next, mainhand, offhand, mainhand != null || offhand != null ? "disarm" : "noop_empty");
    }
}