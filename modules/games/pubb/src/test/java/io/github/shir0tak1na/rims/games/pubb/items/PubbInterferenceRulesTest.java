package io.github.shir0tak1na.rims.games.pubb.items;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;
import io.github.shir0tak1na.rims.games.pubb.items.PubbInterferenceRules.*;
import io.github.shir0tak1na.rims.games.pubb.items.PubbInventory.*;

class PubbInterferenceRulesTest {
    static Random fixed(int start, boolean bit) {
        return new Random() {
            public int nextInt(int bound) { return Math.floorMod(start, bound); }
            public boolean nextBoolean() { return bit; }
        };
    }

    static PubbPlayerInventory withSlot(int index, Stack stack, int offhandIndex, Stack offhand) {
        List<Stack> slots = new ArrayList<>(Collections.nCopies(PubbPlayerInventory.TOTAL_SLOTS, null));
        slots.set(index, stack);
        if (offhand != null) slots.set(offhandIndex, offhand);
        return PubbPlayerInventory.of(slots);
    }

    @Test void mapsCanonicalLegacyAndPortItemIds() {
        assertEquals(Tool.POLLUTION_SWORD, PubbInterferenceRules.fromItemId("rims:interfere_pollution").orElseThrow());
        assertEquals(Tool.EROSION_SWORD, PubbInterferenceRules.fromItemId("rims:interfere_erosion").orElseThrow());
        assertEquals(Tool.TIDY_MASTER, PubbInterferenceRules.fromItemId("rims:interfere_shuffler").orElseThrow());
        assertEquals(Tool.QILIN_BOW, PubbInterferenceRules.fromItemId("rims:interfere_qilin").orElseThrow());
        assertEquals(Tool.CORRUPTION_SWORD, PubbInterferenceRules.fromItemId("rims:interfere_corruption").orElseThrow());
        assertEquals(Tool.DISARM_ROD, PubbInterferenceRules.fromItemId("rims:interfere_disarm").orElseThrow());
        assertEquals(Tool.POLLUTION_SWORD, PubbInterferenceRules.fromItemId("rims:pubb/pollution_sword").orElseThrow());
        assertEquals(Tool.TIDY_MASTER, PubbInterferenceRules.fromItemId("rims:pubb/tidy_master").orElseThrow());
        assertTrue(PubbInterferenceRules.fromItemId("rims:general/coin").isEmpty());
        assertTrue(PubbInterferenceRules.fromItemId(null).isEmpty());
    }

    @Test void pollutionSwordDropsPaneOnlyWhenFull() {
        AttackResult ok = PubbInterferenceRules.onHit(Tool.POLLUTION_SWORD, PubbInventory.empty(), fixed(0, false));
        assertEquals("pollute", ok.effect());
        assertTrue(ok.drops().isEmpty());
        assertEquals(PubbInterferenceTools.POLLUTION_PANE, ok.inventory().slot(0).itemId());
        List<Stack> full = new ArrayList<>(Collections.nCopies(36, new Stack("minecraft:stone", 1, "")));
        AttackResult drop = PubbInterferenceRules.onHit(Tool.POLLUTION_SWORD, PubbInventory.of(full), fixed(0, false));
        assertEquals(1, drop.drops().size());
        assertEquals(PubbInterferenceTools.POLLUTION_PANE, drop.drops().get(0).itemId());
    }

    @Test void erosionSwordRemovesExactlyOneAndReportsEmptyNoop() {
        List<Stack> slots = new ArrayList<>(Collections.nCopies(36, null));
        slots.set(5, new Stack("minecraft:arrow", 3, "{a:1}"));
        AttackResult result = PubbInterferenceRules.onHit(Tool.EROSION_SWORD, PubbInventory.of(slots), fixed(0, false));
        assertEquals("erode", result.effect());
        assertEquals(2, result.inventory().slot(5).count());
        assertTrue(result.drops().isEmpty());
        AttackResult empty = PubbInterferenceRules.onHit(Tool.EROSION_SWORD, PubbInventory.empty(), fixed(0, false));
        assertEquals("noop_empty", empty.effect());
    }

    @Test void tidyMasterAndCorruptionReportExpectedOutcome() {
        List<Stack> slots = new ArrayList<>(Collections.nCopies(36, null));
        slots.set(0, new Stack("minecraft:apple", 1, ""));
        slots.set(35, new Stack("minecraft:bread", 2, "{x:1}"));
        AttackResult tidy = PubbInterferenceRules.onHit(Tool.TIDY_MASTER, PubbInventory.of(slots), new Random(1));
        assertEquals("tidy_master", tidy.effect());
        assertEquals(3, java.util.stream.IntStream.range(0, 36).mapToObj(tidy.inventory()::slot)
                .filter(java.util.Objects::nonNull).mapToInt(Stack::count).sum());
        AttackResult corrupt = PubbInterferenceRules.onHit(Tool.CORRUPTION_SWORD, PubbInventory.of(slots), fixed(0, true));
        assertEquals("corrupt", corrupt.effect());
        assertTrue(corrupt.drops().isEmpty());
        Stack replaced = java.util.stream.IntStream.range(0, 36).mapToObj(corrupt.inventory()::slot)
                .filter(stack -> stack != null && (stack.itemId().equals(PubbInventory.SOUL_SAND) || stack.itemId().equals(PubbInventory.SOUL_SOIL)))
                .findFirst().orElseThrow();
        assertEquals(PubbInventory.SOUL_SOIL, replaced.itemId());
    }

    /** R-001: the delivery decides, not the attacker's hand at hit time. */
    @Test void aProjectileHitUsesTheShotAndAMeleeHitUsesTheHand() {
        Optional<Tool> qilinShot = Optional.of(Tool.QILIN_BOW);
        Optional<Tool> pollutionInHand = Optional.of(Tool.POLLUTION_SWORD);

        // Qilin arrow, shooter swapped to a sword: still the qilin disarm.
        assertEquals(Optional.of(Tool.QILIN_BOW),
                PubbInterferenceRules.hitTool(true, qilinShot, pollutionInHand));
        // Plain arrow, shooter swapped to the qilin bow: a plain hit.
        assertEquals(Optional.empty(),
                PubbInterferenceRules.hitTool(true, Optional.empty(), qilinShot));
        // Untracked projectile with a melee tool in hand: still a plain hit.
        assertEquals(Optional.empty(),
                PubbInterferenceRules.hitTool(true, Optional.empty(), pollutionInHand));
        // Melee keeps reading the hand, except for the projectile-only bow.
        assertEquals(pollutionInHand,
                PubbInterferenceRules.hitTool(false, Optional.empty(), pollutionInHand));
        assertEquals(Optional.empty(),
                PubbInterferenceRules.hitTool(false, Optional.empty(), qilinShot));
        // A recorded shot that is not a projectile weapon never fires through an arrow.
        assertEquals(Optional.empty(),
                PubbInterferenceRules.hitTool(true, pollutionInHand, Optional.empty()));
        assertThrows(NullPointerException.class,
                () -> PubbInterferenceRules.hitTool(true, null, Optional.empty()));
        assertThrows(NullPointerException.class,
                () -> PubbInterferenceRules.hitTool(true, Optional.empty(), null));
    }

    @Test void meleeEntryPointRejectsQilinAndDisarm() {
        assertThrows(IllegalArgumentException.class, () -> PubbInterferenceRules.onHit(Tool.QILIN_BOW, PubbInventory.empty(), fixed(0, false)));
        assertThrows(IllegalArgumentException.class, () -> PubbInterferenceRules.onHit(Tool.DISARM_ROD, PubbInventory.empty(), fixed(0, false)));
    }

    @Test void qilinArrowDestroysFirstDisarmableStackInCircularArmoryOrder() {
        PubbPlayerInventory target = PubbPlayerInventory.of(slotsWith(5, new Stack("minecraft:iron_sword", 4, "{d:2}"), 30, new Stack("minecraft:diamond_helmet", 1, "{d:9}")));
        QilinResult first = PubbInterferenceRules.onArrowHit(Tool.QILIN_BOW, target, fixed(0, false));
        assertEquals(5, first.slot());
        assertEquals("qilin_disarm", first.effect());
        assertNull(first.inventory().slot(5));
        assertEquals(4, first.removed().count());
        assertEquals("{d:2}", first.removed().components());
        QilinResult second = PubbInterferenceRules.onArrowHit(Tool.QILIN_BOW, target, fixed(10, false));
        assertEquals(30, second.slot());
        QilinResult wrapped = PubbInterferenceRules.onArrowHit(Tool.QILIN_BOW, target, fixed(31, false));
        assertEquals(5, wrapped.slot());
    }

    @Test void qilinIgnoresNonDisarmableSlotsAndReportsNoop() {
        PubbPlayerInventory target = PubbPlayerInventory.of(slotsWith(7, new Stack("minecraft:apple", 3, ""), 40, new Stack("minecraft:shield", 1, "")));
        QilinResult result = PubbInterferenceRules.onArrowHit(Tool.QILIN_BOW, target, fixed(0, false));
        assertFalse(result.changed());
        assertEquals("noop_empty", result.effect());
        assertEquals(3, result.inventory().slot(7).count());
        assertNotNull(result.inventory().slot(PubbPlayerInventory.OFFHAND_SLOT));
        assertThrows(IllegalArgumentException.class, () -> PubbInterferenceRules.onArrowHit(Tool.TIDY_MASTER, target, fixed(0, false)));
    }

    @Test void disarmDestroysTargetMainhandAndOffhand() {
        PubbPlayerInventory target = PubbPlayerInventory.of(slotsWith(3, new Stack("minecraft:netherite_sword", 1, "{d:1}"), PubbPlayerInventory.OFFHAND_SLOT, new Stack("minecraft:shield", 1, "")));
        DisarmResult result = PubbInterferenceRules.onDisarm(target, 3);
        assertTrue(result.changed());
        assertEquals("disarm", result.effect());
        assertEquals("minecraft:netherite_sword", result.mainhand().itemId());
        assertEquals("minecraft:shield", result.offhand().itemId());
        assertNull(result.inventory().slot(3));
        assertNull(result.inventory().slot(PubbPlayerInventory.OFFHAND_SLOT));
        DisarmResult empty = PubbInterferenceRules.onDisarm(PubbPlayerInventory.empty(), 0);
        assertFalse(empty.changed());
        assertEquals("noop_empty", empty.effect());
    }

    static List<Stack> slotsWith(int a, Stack first, int b, Stack second) {
        List<Stack> slots = new ArrayList<>(Collections.nCopies(PubbPlayerInventory.TOTAL_SLOTS, null));
        slots.set(a, first);
        slots.set(b, second);
        return slots;
    }
}