package io.github.shir0tak1na.rims.api.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.runtime.DataValidationError;
import io.github.shir0tak1na.rims.api.runtime.DataValidationException;
import io.github.shir0tak1na.rims.api.runtime.LootCatalog;
import io.github.shir0tak1na.rims.api.runtime.LootEntry;
import io.github.shir0tak1na.rims.api.runtime.LootPool;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

/** Locks the modifier value grammar and the way modifiers enter table identity and draws. */
class LootModifierContractTest {
    private static LootCatalog catalog() {
        return LootCatalog.compile(List.of(
                new LootPool("rims:a", List.of(new LootEntry.ItemEntry("rims:coin", 3),
                        new LootEntry.ItemEntry("rims:gem", 7))),
                new LootPool("rims:b", List.of(new LootEntry.PoolReference("rims:a", 1)))));
    }

    private static LootModifier.EnchantRandomly randomly(String group) {
        return new LootModifier.EnchantRandomly(group);
    }

    @Test void theFourTypesValidateTheirOwnGrammar() {
        assertEquals("#rims:weapon", randomly("#rims:weapon").group());
        assertEquals(1, randomly("#rims:weapon").minLevel());
        assertEquals(255, new LootModifier.EnchantRandomly("#rims:weapon", 1, 255).maxLevel());
        assertThrows(IllegalArgumentException.class, () -> randomly("rims:weapon"));
        assertThrows(IllegalArgumentException.class, () -> randomly("#Rims:weapon"));
        assertThrows(IllegalArgumentException.class, () -> randomly(null));
        assertThrows(IllegalArgumentException.class, () -> new LootModifier.EnchantRandomly("#rims:weapon", 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new LootModifier.EnchantRandomly("#rims:weapon", 1, 256));
        assertThrows(IllegalArgumentException.class, () -> new LootModifier.EnchantRandomly("#rims:weapon", 3, 2));
        assertThrows(IllegalArgumentException.class,
                () -> new LootModifier.SetEnchantments(Map.of("mending", 1)));
        assertThrows(IllegalArgumentException.class,
                () -> new LootModifier.SetEnchantments(Map.of("minecraft:mending", 0)));
        assertThrows(IllegalArgumentException.class,
                () -> new LootModifier.SetEnchantments(Map.of()));
        assertThrows(IllegalArgumentException.class, () -> new LootModifier.SetDamage(-0.1, 0.5));
        assertThrows(IllegalArgumentException.class, () -> new LootModifier.SetDamage(0.5, 1.5));
        assertThrows(IllegalArgumentException.class, () -> new LootModifier.SetDamage(0.6, 0.5));
        assertThrows(IllegalArgumentException.class, () -> new LootModifier.SetDamage(Double.NaN, 0.5));
        assertThrows(IllegalArgumentException.class, () -> new LootModifier.SetComponents(List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new LootModifier.SetComponents(List.of("x".repeat(LootModifier.MAX_LORE_LINE_LENGTH + 1))));
        assertThrows(NullPointerException.class, () -> new LootModifier.SetComponents(null));
        assertEquals(LootModifier.TYPE_ENCHANT_RANDOMLY, randomly("#rims:weapon").type());
        assertEquals(LootModifier.TYPE_SET_DAMAGE, new LootModifier.SetDamage(0.0, 1.0).type());
        assertTrue(randomly("#rims:weapon").describe().contains("#rims:weapon"));
    }

    @Test void enchantCurseValidatesChanceLevelsAndGroup() {
        LootModifier.EnchantCurse defaults = new LootModifier.EnchantCurse();
        assertEquals("#rims:curse", defaults.group());
        assertEquals(1, defaults.minLevel());
        assertEquals(1, defaults.maxLevel());
        assertEquals(0.20d, defaults.chance());
        assertEquals(LootModifier.TYPE_ENCHANT_CURSE, defaults.type());
        assertEquals(1, LootModifier.MAX_CURSES_PER_ENTRY);
        assertEquals(0.20d, new LootModifier.EnchantCurse("#rims:curse", 1, 3).chance());
        assertEquals(0.0d, new LootModifier.EnchantCurse("#rims:curse", 1, 1, 0.0d).chance());
        assertEquals(1.0d, new LootModifier.EnchantCurse("#rims:curse", 1, 1, 1.0d).chance());
        assertThrows(IllegalArgumentException.class,
                () -> new LootModifier.EnchantCurse("#rims:curse", 1, 1, -0.1d));
        assertThrows(IllegalArgumentException.class,
                () -> new LootModifier.EnchantCurse("#rims:curse", 1, 1, 1.1d));
        assertThrows(IllegalArgumentException.class,
                () -> new LootModifier.EnchantCurse("#rims:curse", 1, 1, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new LootModifier.EnchantCurse("rims:curse"));
        assertThrows(IllegalArgumentException.class, () -> new LootModifier.EnchantCurse(null));
        assertThrows(IllegalArgumentException.class, () -> new LootModifier.EnchantCurse("#rims:curse", 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new LootModifier.EnchantCurse("#rims:curse", 1, 256));
        assertThrows(IllegalArgumentException.class, () -> new LootModifier.EnchantCurse("#rims:curse", 3, 2));
        assertTrue(defaults.describe().contains("#rims:curse"));
        assertTrue(defaults.describe().contains("chance 0.2"));
    }

    @Test void theCurseFieldsArePartOfTheCanonicalHash() {
        LootTable plain = LootTable.compile(catalog(), Map.of());
        LootTable cursed = LootTable.compile(catalog(), Map.of(), Map.of("rims:a",
                List.of(List.of(new LootModifier.EnchantCurse()), List.of())));
        assertNotEquals(plain.contentHash(), cursed.contentHash());
        assertNotEquals(cursed.contentHash(), LootTable.compile(catalog(), Map.of(), Map.of("rims:a",
                List.of(List.of(new LootModifier.EnchantCurse("#rims:curse", 1, 1, 0.05d)), List.of())))
                .contentHash());
        assertNotEquals(cursed.contentHash(), LootTable.compile(catalog(), Map.of(), Map.of("rims:a",
                List.of(List.of(new LootModifier.EnchantCurse("#rims:my_curses")), List.of())))
                .contentHash());
        assertNotEquals(cursed.contentHash(), LootTable.compile(catalog(), Map.of(), Map.of("rims:a",
                List.of(List.of(new LootModifier.EnchantCurse("#rims:curse", 1, 3)), List.of())))
                .contentHash());
        assertEquals(cursed.contentHash(), LootTable.compile(catalog(), Map.of(), Map.of("rims:a",
                List.of(List.of(new LootModifier.EnchantCurse("#rims:curse", 1, 1, 0.2d)), List.of())))
                .contentHash());
    }

    @Test void setEnchantmentsIsOrderIndependentAndImmutable() {
        Map<String, Integer> forward = new LinkedHashMap<>();
        forward.put("minecraft:mending", 1);
        forward.put("minecraft:unbreaking", 2);
        Map<String, Integer> backward = new LinkedHashMap<>();
        backward.put("minecraft:unbreaking", 2);
        backward.put("minecraft:mending", 1);
        LootModifier.SetEnchantments first = new LootModifier.SetEnchantments(forward);
        LootModifier.SetEnchantments second = new LootModifier.SetEnchantments(backward);
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertEquals(List.of("minecraft:mending", "minecraft:unbreaking"),
                List.copyOf(first.enchantments().keySet()));
        assertThrows(UnsupportedOperationException.class,
                () -> first.enchantments().put("minecraft:sharpness", 1));
        forward.put("minecraft:sharpness", 3);
        assertEquals(2, first.enchantments().size());
    }

    @Test void compilePadsPoolsWithoutModifiersWithEmptyLists() {
        LootTable table = LootTable.compile(catalog(), Map.of());
        assertEquals(List.of(List.of(), List.of()), table.modifiers("rims:a"));
        assertEquals(List.of(List.of()), table.modifiers("rims:b"));
        assertEquals(List.of(), table.modifiers("rims:absent"));
        assertThrows(UnsupportedOperationException.class, () -> table.modifiers("rims:a").add(List.of()));
        assertThrows(NullPointerException.class, () -> table.modifiers(null));
        assertSame(table.catalog(), table.catalog());
    }
    @Test void compileRejectsUnknownAndMisalignedModifierLists() {
        DataValidationException unknown = assertThrows(DataValidationException.class,
                () -> LootTable.compile(catalog(), Map.of(), Map.of("rims:missing", List.of(List.of()))));
        assertEquals(DataValidationError.MISSING_POOL_REFERENCE, unknown.error());
        assertEquals("modifiers[rims:missing]", unknown.path());

        DataValidationException tooFew = assertThrows(DataValidationException.class,
                () -> LootTable.compile(catalog(), Map.of(), Map.of("rims:a", List.of(List.of()))));
        assertEquals(DataValidationError.TOO_MANY_ENTRIES, tooFew.error());
        assertEquals("modifiers[rims:a]", tooFew.path());

        DataValidationException tooMany = assertThrows(DataValidationException.class,
                () -> LootTable.compile(catalog(), Map.of(),
                        Map.of("rims:b", List.of(List.of(), List.of()))));
        assertEquals(DataValidationError.TOO_MANY_ENTRIES, tooMany.error());

        assertThrows(NullPointerException.class, () -> LootTable.compile(catalog(), Map.of(), null));
        assertThrows(NullPointerException.class,
                () -> LootTable.compile(catalog(), Map.of(), Map.of("rims:a", List.of(List.of(), null))));
        assertThrows(NullPointerException.class, () -> LootTable.compile(catalog(), Map.of(),
                Map.of("rims:a", List.of(List.of(randomly("#rims:weapon")), java.util.Collections.singletonList(null)))));
    }

    @Test void hashIsSensitiveToModifiersButNotToMapOrder() {
        Map<String, List<List<LootModifier>>> forward = new LinkedHashMap<>();
        forward.put("rims:a", List.of(List.of(randomly("#rims:weapon")), List.of()));
        forward.put("rims:b", List.of(List.of()));
        Map<String, List<List<LootModifier>>> backward = new LinkedHashMap<>();
        backward.put("rims:b", List.of(List.of()));
        backward.put("rims:a", List.of(List.of(randomly("#rims:weapon")), List.of()));
        LootTable first = LootTable.compile(catalog(), Map.of(), forward);
        LootTable second = LootTable.compile(catalog(), Map.of(), backward);
        assertEquals(first.contentHash(), second.contentHash());
        assertNotEquals(first.contentHash(), LootTable.compile(catalog(), Map.of()).contentHash());

        LootTable otherLevels = LootTable.compile(catalog(), Map.of(), Map.of("rims:a",
                List.of(List.of(new LootModifier.EnchantRandomly("#rims:weapon", 1, 3)), List.of())));
        assertNotEquals(first.contentHash(), otherLevels.contentHash());
        LootTable otherGroup = LootTable.compile(catalog(), Map.of(), Map.of("rims:a",
                List.of(List.of(randomly("#rims:pickaxe")), List.of())));
        assertNotEquals(first.contentHash(), otherGroup.contentHash());
        LootTable damage = LootTable.compile(catalog(), Map.of(), Map.of("rims:a",
                List.of(List.of(new LootModifier.SetDamage(0.0, 1.0)), List.of())));
        assertNotEquals(first.contentHash(), damage.contentHash());
        LootTable damageOther = LootTable.compile(catalog(), Map.of(), Map.of("rims:a",
                List.of(List.of(new LootModifier.SetDamage(0.0, 0.5)), List.of())));
        assertNotEquals(damage.contentHash(), damageOther.contentHash());
        LootTable lore = LootTable.compile(catalog(), Map.of(), Map.of("rims:a",
                List.of(List.of(new LootModifier.SetComponents(List.of("RARE"))), List.of())));
        assertNotEquals(first.contentHash(), lore.contentHash());
        assertNotEquals(lore.contentHash(), LootTable.compile(catalog(), Map.of(), Map.of("rims:a",
                List.of(List.of(new LootModifier.SetComponents(List.of("RARE", "TWO"))), List.of())))
                .contentHash());
        Map<String, Integer> forwardEnchantments = new LinkedHashMap<>();
        forwardEnchantments.put("minecraft:mending", 1);
        forwardEnchantments.put("minecraft:unbreaking", 2);
        Map<String, Integer> backwardEnchantments = new LinkedHashMap<>();
        backwardEnchantments.put("minecraft:unbreaking", 2);
        backwardEnchantments.put("minecraft:mending", 1);
        LootTable firstMap = LootTable.compile(catalog(), Map.of(), Map.of("rims:a",
                List.of(List.of(new LootModifier.SetEnchantments(forwardEnchantments)), List.of())));
        LootTable secondMap = LootTable.compile(catalog(), Map.of(), Map.of("rims:a",
                List.of(List.of(new LootModifier.SetEnchantments(backwardEnchantments)), List.of())));
        assertEquals(firstMap.contentHash(), secondMap.contentHash());
    }

    @Test void theModifierListIsAlsoPartOfTheOfficialDomainEncoding() {
        LootTable plain = LootTable.compile(catalog(), Map.of());
        assertEquals(64, plain.contentHash().length());
        assertTrue(plain.contentHash().matches("[0-9a-f]{64}"));
        assertEquals("rims.loot-table.v3", LootTable.DOMAIN);
    }

    @Test void drawReportsTheModifiersOfTheHitEntry() {
        List<LootModifier> gemModifiers = List.of(
                new LootModifier.EnchantRandomly("#rims:weapon", 1, 3),
                new LootModifier.SetDamage(0.05, 0.95));
        LootTable table = LootTable.compile(catalog(), Map.of(), Map.of("rims:a",
                List.of(List.of(), gemModifiers)));
        SplittableRandom random = new SplittableRandom(5L);
        List<String> seen = new ArrayList<>();
        for (int index = 0; index < 500; index++) {
            LootTable.DrawResult result = table.draw(random, "rims:b");
            if (result.itemId().equals("rims:gem")) {
                assertEquals(gemModifiers, result.modifiers());
                seen.add(result.itemId());
            } else {
                assertEquals("rims:coin", result.itemId());
                assertEquals(List.of(), result.modifiers());
                seen.add(result.itemId());
            }
        }
        assertTrue(seen.contains("rims:gem") && seen.contains("rims:coin"), () -> seen.toString());
        assertThrows(UnsupportedOperationException.class, () -> table.draw(random, "rims:b").modifiers()
                .add(new LootModifier.SetDamage(0.0, 1.0)));
    }

    @Test void drawResultsStillSupportTheModifierFreeConstructor() {
        LootTable.DrawResult legacy = new LootTable.DrawResult("rims:x", 2, List.of("rims:a"));
        assertEquals(List.of(), legacy.modifiers());
        LootTable.DrawResult explicit = new LootTable.DrawResult("rims:x", 2, List.of("rims:a"),
                List.of(new LootModifier.SetDamage(0.0, 1.0)));
        assertEquals(1, explicit.modifiers().size());
        assertThrows(NullPointerException.class,
                () -> new LootTable.DrawResult("rims:x", 2, List.of("rims:a"), null));
    }
}
