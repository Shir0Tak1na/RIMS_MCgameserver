package io.github.shir0tak1na.rims.services.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.loot.LootModifier;
import io.github.shir0tak1na.rims.api.loot.LootTable;
import io.github.shir0tak1na.rims.api.runtime.LootEntry;
import io.github.shir0tak1na.rims.api.runtime.LootPool;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

/** Locks that an authoring report's modifiers survive publication and reach a draw. */
class LootModifierHostTest {
    @Test void publishedTableKeepsAlignedModifiersAndDrawsThem() {
        LootPool pool = new LootPool("rims:pubb/a", List.of(new LootEntry.ItemEntry("rims:sword", 1),
                new LootEntry.ItemEntry("rims:pickaxe", 1)));
        LootModifier enchant = new LootModifier.EnchantRandomly("#rims:weapon");
        LootModifier lore = new LootModifier.SetComponents(List.of("RARE"));
        LootCatalogHost host = new LootCatalogHost(() -> new LootCatalogHost.LoadReport(
                List.of(pool), Map.of(), Map.of("rims:pubb/a", List.of(List.of(enchant), List.of(lore))),
                List.of(), 1));
        LootCatalogHost.ReloadResult result = host.reload();
        assertTrue(result.accepted(), () -> result.diagnostics().toString());
        LootTable table = host.current().orElseThrow();
        assertEquals(List.of(List.of(enchant), List.of(lore)), table.modifiers("rims:pubb/a"));
        SplittableRandom random = new SplittableRandom(3L);
        boolean sawSword = false;
        for (int index = 0; index < 200; index++) {
            LootTable.DrawResult draw = table.draw(random, "rims:pubb/a");
            if (draw.itemId().equals("rims:sword")) {
                assertEquals(List.of(enchant), draw.modifiers());
                sawSword = true;
            } else {
                assertEquals("rims:pickaxe", draw.itemId());
                assertEquals(List.of(lore), draw.modifiers());
            }
        }
        assertTrue(sawSword);
    }

    @Test void thePlainReportsStillPublishWithoutModifiers() {
        LootCatalogHost host = new LootCatalogHost(() -> new LootCatalogHost.LoadReport(
                List.of(new LootPool("rims:pubb/a", List.of(new LootEntry.ItemEntry("rims:coin", 1)))),
                List.of(), 1));
        assertTrue(host.reload().accepted());
        assertEquals(List.of(List.of()), host.current().orElseThrow().modifiers("rims:pubb/a"));
    }

    @Test void aMisalignedModifierReportIsRejectedAndKeepsThePreviousTable() {
        LootCatalogHost host = new LootCatalogHost(() -> new LootCatalogHost.LoadReport(
                List.of(new LootPool("rims:pubb/a", List.of(new LootEntry.ItemEntry("rims:coin", 1)))),
                Map.of(), List.of(), 1));
        assertTrue(host.reload().accepted());
        LootTable good = host.current().orElseThrow();
        LootCatalogHost broken = new LootCatalogHost(() -> new LootCatalogHost.LoadReport(
                List.of(new LootPool("rims:pubb/a", List.of(new LootEntry.ItemEntry("rims:coin", 1)))),
                Map.of(), Map.of("rims:pubb/a", List.of(List.of(), List.of())), List.of(), 1));
        LootCatalogHost.ReloadResult rejected = broken.reload();
        assertTrue(!rejected.accepted());
        assertTrue(rejected.diagnostics().getFirst().contains("[TOO_MANY_ENTRIES]"),
                () -> rejected.diagnostics().toString());
        assertEquals(good.contentHash(), host.current().orElseThrow().contentHash());
        assertThrows(NullPointerException.class, () -> new LootCatalogHost.LoadReport(null, Map.of(), Map.of(),
                List.of(), 0));
    }
}
