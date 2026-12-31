package io.github.shir0tak1na.rims.games.pubb.items;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/** Additional PUBB interference actions built on the 36-slot domain inventory. */
public final class PubbInterferenceTools {
    public static final String POLLUTION_PANE = "minecraft:gray_stained_glass_pane";
    private PubbInterferenceTools() {}
    /** Pollution sword hit: gives one gray stained-glass pane via vanilla-like give semantics (drop when full). */
    public static PubbInventory.InsertOutcome pollute(PubbInventory inventory) { return inventory.insert(new PubbInventory.Stack(POLLUTION_PANE, 1, "")); }
    /** Tidy Master: 12 random slot pairs (a random perfect matching of all 36 slots); preserves every stack and component. */
    public static PubbInventory tidyMaster(PubbInventory inventory, RandomGenerator random) {
        List<Integer> order = new ArrayList<>(); for (int i = 0; i < PubbInventory.TOTAL_SLOTS; i++) order.add(i);
        for (int i = order.size() - 1; i > 0; i--) { int j = random.nextInt(i + 1); int tmp = order.get(i); order.set(i, order.get(j)); order.set(j, tmp); }
        List<PubbInventory.Stack> next = new ArrayList<>(); for (int i = 0; i < PubbInventory.TOTAL_SLOTS; i++) next.add(null);
        for (int i = 0; i < order.size(); i += 2) { int a = order.get(i), b = order.get(i + 1); next.set(a, inventory.slot(b)); next.set(b, inventory.slot(a)); }
        return PubbInventory.of(next);
    }
}
