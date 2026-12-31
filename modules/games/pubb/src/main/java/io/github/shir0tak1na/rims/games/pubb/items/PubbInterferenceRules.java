package io.github.shir0tak1na.rims.games.pubb.items;

import java.util.List;
import java.util.random.RandomGenerator;

/** Attack-hit facade mapping the four PUBB inventory interference weapons to 36-slot mutations. */
public final class PubbInterferenceRules {
    public enum Tool { POLLUTION_SWORD, EROSION_SWORD, TIDY_MASTER, CORRUPTION_SWORD }
    public record AttackResult(PubbInventory inventory, List<PubbInventory.Stack> drops, String effect) {}
    private PubbInterferenceRules() {}
    public static AttackResult onHit(Tool tool, PubbInventory target, RandomGenerator random) {
        switch (tool) {
            case POLLUTION_SWORD: { PubbInventory.InsertOutcome result = PubbInterferenceTools.pollute(target); List<PubbInventory.Stack> drops = result.dropped() ? List.of(new PubbInventory.Stack(PubbInterferenceTools.POLLUTION_PANE, 1, "")) : List.of(); return new AttackResult(result.inventory(), drops, "pollute"); }
            case EROSION_SWORD: { PubbInventory.ErodeOutcome result = target.erode(random); return new AttackResult(result.inventory(), List.of(), result.changed() ? "erode" : "noop_empty"); }
            case TIDY_MASTER: return new AttackResult(PubbInterferenceTools.tidyMaster(target, random), List.of(), "tidy_master");
            case CORRUPTION_SWORD: { PubbInventory.CorruptOutcome result = target.corrupt(random); List<PubbInventory.Stack> drops = result.dropped() ? List.of(result.replacement()) : List.of(); return new AttackResult(result.inventory(), drops, result.replacement() == null ? "noop_empty" : "corrupt"); }
            default: throw new IllegalArgumentException("unknown tool");
        }
    }
}
