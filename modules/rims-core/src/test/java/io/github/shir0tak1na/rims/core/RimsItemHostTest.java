package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.item.InvalidReason;
import io.github.shir0tak1na.rims.api.item.RimsItemIdentification;
import io.github.shir0tak1na.rims.api.item.RimsItemId;
import io.github.shir0tak1na.rims.services.item.RimsItemService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RimsItemHostTest {
    static final RimsItemId LAUNCHER = new RimsItemId("rims", "pubb/emt_launcher");
    static final RimsItemId COIN = new RimsItemId("rims", "general/coin");
    static final RimsItemId TICKET = new RimsItemId("rims", "misc/stacked_ticket");
    static final RimsItemId POLLUTION = new RimsItemId("rims", "interfere_pollution");
    static final RimsItemId EROSION = new RimsItemId("rims", "interfere_erosion");
    static final RimsItemId TIDY = new RimsItemId("rims", "interfere_shuffler");
    static final RimsItemId CORRUPTION = new RimsItemId("rims", "interfere_corruption");
    static final RimsItemId QILIN = new RimsItemId("rims", "interfere_qilin");
    static final RimsItemId DISARM = new RimsItemId("rims", "interfere_disarm");
    static final String UNKNOWN_CARRIER = "{\"schemaVersion\":1,\"id\":\"rims:ghost\",\"carrier\":\"minecraft:not_a_real_item\",\"displayName\":\"Ghost\"}";
    static final String VALID_GHOST = "{\"schemaVersion\":1,\"id\":\"rims:ghost\",\"carrier\":\"minecraft:paper\",\"displayName\":\"Ghost\"}";
    @TempDir Path temporary;

    @BeforeAll
    static void bootMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        bindCarrier("paper", 64);
        bindCarrier("gold_nugget", 64);
        bindCarrier("iron_sword", 1);
        bindCarrier("stone_sword", 1);
        bindCarrier("golden_sword", 1);
        bindCarrier("stick", 64);
        bindCarrier("bow", 1);
        bindCarrier("breeze_rod", 1);
    }

    static void bindCarrier(String carrier, int maxStack) {
        var item = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(carrier));
        var components = DataComponentMap.builder().set(DataComponents.MAX_STACK_SIZE, maxStack).build();
        item.builtInRegistryHolder().bindComponents(components);
    }

    @Test
    void realStarterFilesLoadIntoUsableProductionStacks() throws IOException {
        Path items = temporary.resolve("config/rims/items");
        assertTrue(StarterItemPack.ensureInstalled(items));
        RimsItemHost host = new RimsItemHost(items);
        assertEquals(Optional.empty(), host.current());
        assertEquals(0, host.generation());
        RimsItemReloadResult result = host.reload();
        assertTrue(result.accepted(), result.diagnostics().toString());
        assertTrue(result.diagnostics().isEmpty());
        assertEquals(1, result.activeGeneration());
        assertEquals(9, result.activeDefinitions());
        assertEquals(9, result.filesRead());
        RimsItemService service = host.current().orElseThrow();
        assertEquals(9, service.registry().size());
        assertEquals(java.util.List.of(COIN, CORRUPTION, DISARM, EROSION, POLLUTION, QILIN, TIDY, TICKET, LAUNCHER), service.registry().definitions().stream().map(item -> item.id()).toList());
        ItemStack launcher = service.create(LAUNCHER);
        ItemStack coins = service.create(COIN, 7);
        ItemStack tickets = service.create(TICKET);
        assertEquals("3", ((RimsItemIdentification.Valid) service.identify(launcher)).item().data().attributes().get("charge"));
        assertEquals(1, launcher.getMaxStackSize());
        assertEquals(64, coins.getMaxStackSize());
        assertEquals(16, tickets.getMaxStackSize());
        assertEquals("silver", ((RimsItemIdentification.Valid) service.identify(tickets)).item().data().attributes().get("tier"));
        assertTrue(service.isValid(coins, COIN));
        assertThrows(IllegalArgumentException.class, () -> service.create(LAUNCHER, 2));
    }

    @Test
    void brokenOrImpossibleFilesNeverReplaceTheLastGoodCatalogue() throws IOException {
        Path items = temporary.resolve("config/rims/items");
        assertTrue(StarterItemPack.ensureInstalled(items));
        RimsItemHost host = new RimsItemHost(items);
        assertTrue(host.reload().accepted());
        RimsItemService first = host.current().orElseThrow();
        Path coin = items.resolve("coin.json");
        String originalCoin = Files.readString(coin);

        Files.writeString(coin, "{ not handwritten json");
        RimsItemReloadResult syntax = host.reload();
        assertFalse(syntax.accepted());
        assertEquals(1, syntax.activeGeneration());
        assertEquals(9, syntax.activeDefinitions());
        assertEquals(9, syntax.filesRead());
        assertTrue(syntax.diagnostics().stream().anyMatch(line -> line.contains("coin.json") && line.contains("[INVALID_JSON]")));
        assertSame(first, host.current().orElseThrow());
        assertInstanceOf(RimsItemIdentification.Valid.class, first.identify(first.create(COIN)));

        Files.writeString(coin, originalCoin);
        Path ghost = items.resolve("ghost.json");
        Files.writeString(ghost, UNKNOWN_CARRIER);
        RimsItemReloadResult carrier = host.reload();
        assertFalse(carrier.accepted());
        assertEquals(1, carrier.activeGeneration());
        assertTrue(carrier.diagnostics().stream().anyMatch(line -> line.contains("UNKNOWN_CARRIER") && line.contains("rims:ghost")));
        assertSame(first, host.current().orElseThrow());
        assertEquals(9, first.registry().size());

        Files.writeString(ghost, VALID_GHOST);
        RimsItemReloadResult repaired = host.reload();
        assertTrue(repaired.accepted(), repaired.diagnostics().toString());
        assertEquals(2, repaired.activeGeneration());
        assertEquals(10, repaired.activeDefinitions());
        assertEquals(10, repaired.filesRead());
        RimsItemService second = host.current().orElseThrow();
        assertNotSame(first, second);
        assertEquals(10, second.registry().size());
        assertTrue(second.isValid(second.create(new RimsItemId("rims", "ghost")), new RimsItemId("rims", "ghost")));
        assertEquals(9, first.registry().size());
        assertTrue(first.isValid(first.create(COIN), COIN));
    }

    @Test
    void missingDirectoryIsNotSilentlyTreatedAsAnEmptyCatalogue() throws IOException {
        Path missing = temporary.resolve("never-created/rims/items");
        RimsItemHost host = new RimsItemHost(missing);
        RimsItemReloadResult result = host.reload();
        assertFalse(result.accepted());
        assertEquals(0, result.activeGeneration());
        assertEquals(0, result.activeDefinitions());
        assertEquals(0, result.filesRead());
        assertTrue(result.diagnostics().getFirst().contains("[ITEM_DIRECTORY_MISSING]"));
        assertFalse(Files.exists(missing));
        assertEquals(Optional.empty(), host.current());
        assertThrows(NullPointerException.class, () -> new RimsItemHost(null));
    }
}