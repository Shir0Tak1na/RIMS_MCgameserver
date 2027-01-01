package io.github.shir0tak1na.rims.data.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.loot.LootModifier;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Locks how a directory loader keeps modifiers aligned while tags are spliced in place. */
class LootModifierPackTest {
    @TempDir Path dir;

    private void write(String name, String text) throws IOException {
        Files.writeString(dir.resolve(name), text, StandardCharsets.UTF_8);
    }

    @Test void modifiersTravelThroughTagExpansionAlignedWithEntries() throws IOException {
        write("tags.json", "{\"schemaVersion\":1,\"tags\":{\"rims:pubb/swords\":[\"minecraft:iron_sword\","
                + "\"minecraft:diamond_sword\"]}}");
        write("mix.json", "{\"schemaVersion\":2,\"id\":\"rims:pubb/mix\",\"entries\":["
                + "{\"item\":\"minecraft:bow\",\"modifiers\":[{\"type\":\"set_damage\",\"range\":[0.1,0.2]}]},"
                + "{\"tag\":\"#rims:pubb/swords\",\"modifiers\":[{\"type\":\"enchant_randomly\",\"group\":\"#rims:weapon\"}]},"
                + "{\"pool\":\"rims:pubb/other\"}]}");
        write("other.json", "{\"schemaVersion\":2,\"id\":\"rims:pubb/other\",\"entries\":["
                + "{\"item\":\"minecraft:arrow\",\"modifiers\":[{\"type\":\"set_components\",\"lore\":[\"X\"]}]}]}");
        LootPackLoader.LoadResult loaded = LootPackLoader.load(dir);
        assertTrue(loaded.isClean(), () -> loaded.problems().toString());
        LootModifier damage = new LootModifier.SetDamage(0.1, 0.2);
        LootModifier enchant = new LootModifier.EnchantRandomly("#rims:weapon");
        LootModifier lore = new LootModifier.SetComponents(List.of("X"));
        assertEquals(List.of(List.of(damage), List.of(enchant), List.of(enchant), List.of()),
                loaded.modifiers("rims:pubb/mix"));
        assertEquals(List.of(List.of(lore)), loaded.modifiers("rims:pubb/other"));
        assertEquals(List.of(), loaded.modifiers("rims:absent"));
        assertEquals(4, loaded.pools().stream().filter(pool -> pool.id().equals("rims:pubb/mix"))
                .findFirst().orElseThrow().entries().size());
    }

    @Test void anInvalidModifierRejectsTheWholeDirectory() throws IOException {
        write("bad.json", "{\"schemaVersion\":2,\"id\":\"rims:pubb/bad\",\"entries\":["
                + "{\"item\":\"minecraft:bow\",\"modifiers\":[{\"type\":\"set_damage\",\"range\":[2,3]}]}]}");
        LootPackLoader.LoadResult loaded = LootPackLoader.load(dir);
        assertEquals(List.of("INVALID_MODIFIER"),
                loaded.problems().stream().map(problem -> problem.code()).toList());
        assertEquals("$.entries[0].modifiers[0]", loaded.problems().getFirst().path());
        assertTrue(loaded.modifiers("rims:pubb/bad").isEmpty());
    }
}
