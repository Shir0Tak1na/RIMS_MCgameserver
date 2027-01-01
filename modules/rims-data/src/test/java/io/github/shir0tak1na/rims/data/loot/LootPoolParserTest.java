package io.github.shir0tak1na.rims.data.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.loot.CountRange;
import io.github.shir0tak1na.rims.api.runtime.LootEntry;
import io.github.shir0tak1na.rims.api.runtime.LootPool;
import io.github.shir0tak1na.rims.data.item.AuthoringProblem;
import java.util.List;
import org.junit.jupiter.api.Test;

class LootPoolParserTest {
    private static final String FILE = "pool.json";

    private static LootPoolParser.ParseResult parse(String json) {
        return LootPoolParser.parse(FILE, json);
    }

    private static List<String> codes(LootPoolParser.ParseResult result) {
        return result.problems().stream().map(AuthoringProblem::code).toList();
    }

    private static String document(String entries) {
        return "{\"schemaVersion\":1,\"id\":\"rims:pubb/test\",\"entries\":[" + entries + "]}";
    }

    @Test void parsesMixedItemAndPoolEntriesInDeclarationOrder() {
        LootPoolParser.ParseResult result = parse("{\"schemaVersion\":1,\"id\":\"rims:pubb/weapon_roll\",\"entries\":["
                + "{\"item\":\"rims:pubb/emt_launcher\",\"weight\":679},"
                + "{\"pool\":\"rims:pubb/weapon_common\",\"weight\":5000}]}");
        assertTrue(result.valid(), () -> result.problems().toString());
        LootPool pool = result.pool().orElseThrow();
        assertEquals("rims:pubb/weapon_roll", pool.id());
        assertEquals(2, pool.entries().size());
        LootEntry.ItemEntry leaf = assertInstanceOf(LootEntry.ItemEntry.class, pool.entries().get(0));
        assertEquals("rims:pubb/emt_launcher", leaf.itemId());
        assertEquals(679, leaf.weight());
        LootEntry.PoolReference nested = assertInstanceOf(LootEntry.PoolReference.class, pool.entries().get(1));
        assertEquals("rims:pubb/weapon_common", nested.poolId());
        assertEquals(5000, nested.weight());
    }

    @Test void acceptsEveryLegalWeightBoundary() {
        assertTrue(parse(document("{\"item\":\"rims:a/x\",\"weight\":1}")).valid());
        assertTrue(parse(document("{\"item\":\"rims:a/x\",\"weight\":1000000}")).valid());
    }

    @Test void reportsMissingRequiredFields() {
        LootPoolParser.ParseResult noEntries = parse("{\"schemaVersion\":1,\"id\":\"rims:pubb/test\"}");
        assertEquals(List.of("MISSING_FIELD"), codes(noEntries));
        assertEquals("$.entries", noEntries.problems().getFirst().path());
        assertEquals("pool.json", noEntries.problems().getFirst().file());

        LootPoolParser.ParseResult noId = parse("{\"schemaVersion\":1,\"entries\":[{\"item\":\"rims:a/x\",\"weight\":1}]}");
        assertEquals(List.of("MISSING_FIELD"), codes(noId));
        assertEquals("$.id", noId.problems().getFirst().path());

        LootPoolParser.ParseResult noSchema = parse("{\"id\":\"rims:pubb/test\",\"entries\":[{\"item\":\"rims:a/x\",\"weight\":1}]}");
        assertEquals(List.of("MISSING_FIELD"), codes(noSchema));
        assertEquals("$.schemaVersion", noSchema.problems().getFirst().path());
    }

    @Test void reportsUnknownFieldsAtPoolAndEntryLevel() {
        LootPoolParser.ParseResult top = parse(
                "{\"schemaVersion\":1,\"id\":\"rims:pubb/test\",\"comment\":\"hi\",\"entries\":[{\"item\":\"rims:a/x\",\"weight\":1}]}");
        assertEquals(List.of("INVALID_POOL_FILE"), codes(top));
        assertEquals("$.comment", top.problems().getFirst().path());

        LootPoolParser.ParseResult nested = parse(document("{\"item\":\"rims:a/x\",\"weight\":1,\"chance\":2}"));
        assertEquals(List.of("INVALID_POOL_FILE"), codes(nested));
        assertEquals("$.entries[0].chance", nested.problems().getFirst().path());
    }

    @Test void requiresExactlyOneOfItemOrPoolPerEntry() {
        LootPoolParser.ParseResult both = parse(document("{\"item\":\"rims:a/x\",\"pool\":\"rims:a/y\",\"weight\":1}"));
        assertEquals(List.of("INVALID_ENTRY_BINDING"), codes(both));
        assertEquals("$.entries[0]", both.problems().getFirst().path());

        LootPoolParser.ParseResult neither = parse(document("{\"weight\":1}"));
        assertEquals(List.of("INVALID_ENTRY_BINDING"), codes(neither));
    }

    @Test void rejectsOutOfRangeFractionalAndQuotedWeights() {
        assertEquals(List.of("INVALID_WEIGHT"), codes(parse(document("{\"item\":\"rims:a/x\",\"weight\":0}"))));
        assertEquals(List.of("INVALID_WEIGHT"), codes(parse(document("{\"item\":\"rims:a/x\",\"weight\":1000001}"))));
        assertEquals(List.of("INVALID_WEIGHT"), codes(parse(document("{\"item\":\"rims:a/x\",\"weight\":1.5}"))));
        assertEquals(List.of("INVALID_WEIGHT"), codes(parse(document("{\"pool\":\"rims:a/y\",\"weight\":\"5\"}"))));
        assertEquals(List.of("INVALID_WEIGHT"), codes(parse(document("{\"item\":\"rims:a/x\",\"weight\":-3}"))));
        LootPoolParser.ParseResult missingWeight = parse(document("{\"item\":\"rims:a/x\"}"));
        assertEquals(List.of("MISSING_FIELD"), codes(missingWeight));
        assertEquals("$.entries[0].weight", missingWeight.problems().getFirst().path());
    }

    @Test void rejectsMalformedPoolIds() {
        assertEquals(List.of("INVALID_POOL_ID"), codes(parse(
                "{\"schemaVersion\":1,\"id\":\"Rims:pubb/test\",\"entries\":[{\"item\":\"rims:a/x\",\"weight\":1}]}")));
        String overlong = "rims:" + "a".repeat(260);
        assertEquals(List.of("INVALID_POOL_ID"), codes(parse(
                "{\"schemaVersion\":1,\"id\":\"" + overlong + "\",\"entries\":[{\"item\":\"rims:a/x\",\"weight\":1}]}")));
        assertEquals(List.of("INVALID_POOL_ID"), codes(parse(
                "{\"schemaVersion\":1,\"id\":5,\"entries\":[{\"item\":\"rims:a/x\",\"weight\":1}]}")));
    }

    @Test void rejectsEmptyAndOversizedEntryLists() {
        LootPoolParser.ParseResult empty = parse(document(""));
        assertEquals(List.of("EMPTY_POOL"), codes(empty));
        assertEquals("$.entries", empty.problems().getFirst().path());

        StringBuilder many = new StringBuilder();
        for (int i = 0; i < LootPoolParser.MAX_ENTRIES + 1; i++) {
            if (i > 0) many.append(',');
            many.append("{\"item\":\"rims:a/x\",\"weight\":1}");
        }
        LootPoolParser.ParseResult oversized = parse(document(many.toString()));
        assertEquals(List.of("TOO_MANY_ENTRIES"), codes(oversized));
        assertEquals("$.entries", oversized.problems().getFirst().path());

        StringBuilder boundary = new StringBuilder();
        for (int i = 0; i < LootPoolParser.MAX_ENTRIES; i++) {
            if (i > 0) boundary.append(',');
            boundary.append("{\"item\":\"rims:a/x\",\"weight\":1}");
        }
        assertTrue(parse(document(boundary.toString())).valid());
        assertEquals(LootPoolParser.MAX_ENTRIES, parse(document(boundary.toString())).pool().orElseThrow().entries().size());
    }

    @Test void rejectsWrongSchemaVersionAndNonObjectRoot() {
        assertEquals(List.of("INVALID_SCHEMA_VERSION"), codes(parse(
                "{\"schemaVersion\":3,\"id\":\"rims:pubb/test\",\"entries\":[{\"item\":\"rims:a/x\",\"weight\":1}]}")));
        assertEquals(List.of("INVALID_SCHEMA_VERSION"), codes(parse(
                "{\"schemaVersion\":\"1\",\"id\":\"rims:pubb/test\",\"entries\":[{\"item\":\"rims:a/x\",\"weight\":1}]}")));
        LootPoolParser.ParseResult array = parse("[]");
        assertEquals(List.of("INVALID_POOL_FILE"), codes(array));
        assertEquals("$", array.problems().getFirst().path());
        assertEquals(List.of("INVALID_POOL_FILE"), codes(parse(document("\"text\""))));
        assertEquals(List.of("INVALID_POOL_FILE"), codes(parse(
                "{\"schemaVersion\":1,\"id\":\"rims:pubb/test\",\"entries\":{}}")));
    }

    @Test void rejectsMalformedEntryIdentifiers() {
        assertEquals(List.of("INVALID_ITEM_ID"), codes(parse(document("{\"item\":\"rims:\",\"weight\":1}"))));
        assertEquals(List.of("INVALID_ITEM_ID"), codes(parse(document("{\"item\":\"not namespaced\",\"weight\":1}"))));
        assertEquals(List.of("INVALID_REFERENCE_ID"), codes(parse(document("{\"pool\":\"rims:pubb/Bad\",\"weight\":1}"))));
    }

    @Test void reportsSyntaxErrorsAndDuplicateKeysWithoutGuessing() {
        LootPoolParser.ParseResult broken = parse("{ not json");
        assertEquals(List.of("INVALID_JSON"), codes(broken));
        assertEquals(1, broken.problems().getFirst().line());
        assertEquals("$", broken.problems().getFirst().path());

        LootPoolParser.ParseResult duplicated = parse(
                "{\"schemaVersion\":1,\"id\":\"rims:a\",\"id\":\"rims:b\",\"entries\":[]}");
        assertEquals(List.of("DUPLICATE_KEY"), codes(duplicated));
    }

    @Test void acceptsBomAndCrlfForHandwrittenFiles() {
        String json = "\ufeff{\r\n  \"schemaVersion\": 1,\r\n  \"id\": \"rims:pubb/test\",\r\n"
                + "  \"entries\": [ { \"item\": \"rims:a/x\", \"weight\": 3 } ]\r\n}\r\n";
        LootPoolParser.ParseResult result = parse(json);
        assertTrue(result.valid(), () -> result.problems().toString());
        assertEquals(3, result.pool().orElseThrow().entries().getFirst().weight());
    }

    @Test void documentLevelChecksDoNotResolveReferences() {
        // A dangling reference is a directory concern: one file cannot prove that a target is missing.
        LootPoolParser.ParseResult result = parse(document("{\"pool\":\"rims:pubb/elsewhere\",\"weight\":7}"));
        assertTrue(result.valid(), () -> result.problems().toString());
        assertFalse(result.problems().iterator().hasNext());
    }

    @Test void rejectsMissingArguments() {
        assertThrows(NullPointerException.class, () -> LootPoolParser.parse(FILE, null));
        assertThrows(IllegalArgumentException.class, () -> LootPoolParser.parse(null, "{}"));
        assertThrows(IllegalArgumentException.class, () -> LootPoolParser.parse("  ", "{}"));
    }

    /* --- authoring schema 2: defaults, counts, tags and the tier/category structure --- */

    private static String document2(String entries) {
        return "{\"schemaVersion\":2,\"id\":\"rims:pubb/test\",\"entries\":[" + entries + "]}";
    }

    private static LootPoolParser.PoolDraft draft(String json) {
        LootPoolParser.ParseResult result = parse(json);
        assertTrue(result.valid(), () -> result.problems().toString());
        return result.draft().orElseThrow();
    }

    @Test void appliesDefaultsAndPerEntryOverridesForWeightAndCount() {
        LootPoolParser.PoolDraft draft = draft("{\"schemaVersion\":2,\"id\":\"rims:pubb/rare/weapon\","
                + "\"tier\":\"rare\",\"category\":\"weapon\","
                + "\"defaults\":{\"weight\":10,\"count\":[1,1]},\"entries\":["
                + "\"rims:interfere_pollution\","
                + "{\"item\":\"minecraft:arrow\",\"count\":[16,32]},"
                + "{\"item\":\"minecraft:diamond_sword\",\"weight\":3},"
                + "{\"tag\":\"#rims:pubb/swords\",\"weight\":5},"
                + "{\"pool\":\"rims:pubb/rare/weapon_rare_only\",\"weight\":2}]}");
        assertEquals("rims:pubb/rare/weapon", draft.id());
        assertEquals("rare", draft.tier());
        assertEquals("weapon", draft.category());
        assertEquals(5, draft.entries().size());
        LootPoolParser.EntryDraft.Item shortHand =
                assertInstanceOf(LootPoolParser.EntryDraft.Item.class, draft.entries().get(0));
        assertEquals("rims:interfere_pollution", shortHand.itemId());
        assertEquals(10, shortHand.weight());
        assertEquals(CountRange.exact(1), shortHand.count());
        LootPoolParser.EntryDraft.Item arrow =
                assertInstanceOf(LootPoolParser.EntryDraft.Item.class, draft.entries().get(1));
        assertEquals("minecraft:arrow", arrow.itemId());
        assertEquals(10, arrow.weight());
        assertEquals(new CountRange(16, 32), arrow.count());
        LootPoolParser.EntryDraft.Item sword =
                assertInstanceOf(LootPoolParser.EntryDraft.Item.class, draft.entries().get(2));
        assertEquals(3, sword.weight());
        assertEquals(CountRange.exact(1), sword.count());
        LootPoolParser.EntryDraft.Tag tag =
                assertInstanceOf(LootPoolParser.EntryDraft.Tag.class, draft.entries().get(3));
        assertEquals("rims:pubb/swords", tag.tagId());
        assertEquals(5, tag.weight());
        assertEquals(CountRange.exact(1), tag.count());
        LootPoolParser.EntryDraft.Pool nested =
                assertInstanceOf(LootPoolParser.EntryDraft.Pool.class, draft.entries().get(4));
        assertEquals("rims:pubb/rare/weapon_rare_only", nested.poolId());
        assertEquals(2, nested.weight());
        // A draft that still needs tag expansion has no weighted-only view.
        assertTrue(parse("{\"schemaVersion\":2,\"id\":\"rims:pubb/rare/weapon\",\"entries\":[{\"tag\":\"#rims:a/b\"}]}")
                .pool().isEmpty());
    }

    @Test void acceptsBothCountSpellingsAndTheImplicitOneByOneDefault() {
        LootPoolParser.PoolDraft draft = draft(document2("{\"item\":\"rims:a/x\",\"count\":5},"
                + "{\"item\":\"rims:a/y\",\"count\":[2,4]},{\"item\":\"rims:a/z\"}"));
        assertEquals(CountRange.exact(5), draft.entries().get(0).count());
        assertEquals(new CountRange(2, 4), draft.entries().get(1).count());
        assertEquals(CountRange.exact(1), draft.entries().get(2).count());
        assertTrue(draft.entries().stream().allMatch(entry -> entry.weight() == 1));
    }

    @Test void acceptsTheCountBoundariesInclusive() {
        LootPoolParser.PoolDraft draft = draft(document2("{\"item\":\"rims:a/x\",\"count\":64},"
                + "{\"item\":\"rims:a/y\",\"count\":[1,64]}"));
        assertEquals(CountRange.exact(64), draft.entries().get(0).count());
        assertEquals(new CountRange(1, 64), draft.entries().get(1).count());
    }

    @Test void rejectsCountsOutsideOneToSixtyFourReversedRangesAndOtherShapes() {
        assertEquals(List.of("INVALID_COUNT"), codes(parse(document2("{\"item\":\"rims:a/x\",\"count\":0}"))));
        assertEquals(List.of("INVALID_COUNT"), codes(parse(document2("{\"item\":\"rims:a/x\",\"count\":65}"))));
        assertEquals(List.of("INVALID_COUNT"), codes(parse(document2("{\"item\":\"rims:a/x\",\"count\":[5,3]}"))));
        assertEquals(List.of("INVALID_COUNT"), codes(parse(document2("{\"item\":\"rims:a/x\",\"count\":[1]}"))));
        assertEquals(List.of("INVALID_COUNT"), codes(parse(document2("{\"item\":\"rims:a/x\",\"count\":\"3\"}"))));
        assertEquals(List.of("INVALID_COUNT"), codes(parse(document2("{\"item\":\"rims:a/x\",\"count\":[0,4]}"))));
        LootPoolParser.ParseResult defaults = parse("{\"schemaVersion\":2,\"id\":\"rims:pubb/test\","
                + "\"defaults\":{\"count\":0},\"entries\":[\"rims:a/x\"]}");
        assertEquals(List.of("INVALID_COUNT"), codes(defaults));
        assertEquals("$.defaults.count", defaults.problems().getFirst().path());
        assertEquals("$.entries[0].count",
                parse(document2("{\"item\":\"rims:a/x\",\"count\":65}")).problems().getFirst().path());
    }

    @Test void rejectsEveryVersionTwoFieldInAVersionOneDocument() {
        LootPoolParser.ParseResult defaults = parse("{\"schemaVersion\":1,\"id\":\"rims:pubb/test\","
                + "\"defaults\":{\"weight\":2},\"entries\":[{\"item\":\"rims:a/x\",\"weight\":1}]}");
        assertEquals(List.of("INVALID_POOL_FILE"), codes(defaults));
        assertEquals("$.defaults", defaults.problems().getFirst().path());
        assertTrue(defaults.problems().getFirst().message().contains("schemaVersion 2"),
                () -> "message must ask for schemaVersion 2: " + defaults.problems().getFirst().message());

        LootPoolParser.ParseResult tiered = parse("{\"schemaVersion\":1,\"id\":\"rims:pubb/rare/weapon\","
                + "\"tier\":\"rare\",\"category\":\"weapon\","
                + "\"entries\":[{\"item\":\"rims:a/x\",\"weight\":1}]}");
        assertEquals(List.of("INVALID_POOL_FILE", "INVALID_POOL_FILE"), codes(tiered));
        assertEquals("$.tier", tiered.problems().get(0).path());
        assertEquals("$.category", tiered.problems().get(1).path());

        LootPoolParser.ParseResult tagEntry = parse(document("{\"tag\":\"#rims:a/b\",\"weight\":1}"));
        assertEquals(List.of("INVALID_POOL_FILE"), codes(tagEntry));
        assertEquals("$.entries[0].tag", tagEntry.problems().getFirst().path());

        LootPoolParser.ParseResult countEntry = parse(document("{\"item\":\"rims:a/x\",\"weight\":1,\"count\":2}"));
        assertEquals(List.of("INVALID_POOL_FILE"), codes(countEntry));
        assertEquals("$.entries[0].count", countEntry.problems().getFirst().path());

        LootPoolParser.ParseResult shorthand = parse(document("\"rims:a/x\""));
        assertEquals(List.of("INVALID_POOL_FILE"), codes(shorthand));
        assertEquals("$.entries[0]", shorthand.problems().getFirst().path());
    }

    @Test void rejectsTiersAndCategoriesOutsideTheClosedEnums() {
        LootPoolParser.ParseResult tier = parse("{\"schemaVersion\":2,\"id\":\"rims:pubb/mythic/weapon\","
                + "\"tier\":\"mythic\",\"category\":\"weapon\",\"entries\":[\"rims:a/x\"]}");
        assertEquals(List.of("INVALID_TIER"), codes(tier));
        assertEquals("$.tier", tier.problems().getFirst().path());

        // The legacy ammo pool is folded into material; it is not a category of its own.
        LootPoolParser.ParseResult category = parse("{\"schemaVersion\":2,\"id\":\"rims:pubb/rare/ammo\","
                + "\"tier\":\"rare\",\"category\":\"ammo\",\"entries\":[\"rims:a/x\"]}");
        assertEquals(List.of("INVALID_CATEGORY"), codes(category));
        assertEquals("$.category", category.problems().getFirst().path());
    }

    @Test void requiresTierAndCategoryTogether() {
        LootPoolParser.PoolDraft tierOnly = draft("{\"schemaVersion\":2,\"id\":\"rims:pubb/rare\","
                + "\"tier\":\"rare\",\"entries\":[\"rims:a/x\"]}");
        assertEquals("rare", tierOnly.tier());
        assertNull(tierOnly.category());

        LootPoolParser.ParseResult tierOnlyWrongId = parse("{\"schemaVersion\":2,\"id\":\"rims:pubb/rare/weapon\","
                + "\"tier\":\"rare\",\"entries\":[\"rims:a/x\"]}");
        assertEquals(List.of("TIER_ID_MISMATCH"), codes(tierOnlyWrongId));

        LootPoolParser.ParseResult categoryOnly = parse("{\"schemaVersion\":2,\"id\":\"rims:pubb/rare/weapon\","
                + "\"category\":\"weapon\",\"entries\":[\"rims:a/x\"]}");
        assertEquals(List.of("INVALID_POOL_FILE"), codes(categoryOnly));
    }

    @Test void requiresTheIdToMatchTheTierAndCategoryPath() {
        LootPoolParser.ParseResult mismatch = parse("{\"schemaVersion\":2,\"id\":\"rims:pubb/epic/weapon\","
                + "\"tier\":\"rare\",\"category\":\"weapon\",\"entries\":[\"rims:a/x\"]}");
        assertEquals(List.of("TIER_ID_MISMATCH"), codes(mismatch));
        assertEquals("$.id", mismatch.problems().getFirst().path());

        LootPoolParser.ParseResult noParent = parse("{\"schemaVersion\":2,\"id\":\"rims:rare/weapon\","
                + "\"tier\":\"rare\",\"category\":\"weapon\",\"entries\":[\"rims:a/x\"]}");
        assertEquals(List.of("TIER_ID_MISMATCH"), codes(noParent));

        assertTrue(parse("{\"schemaVersion\":2,\"id\":\"rims:pubb/rare/weapon\","
                + "\"tier\":\"rare\",\"category\":\"weapon\",\"entries\":[\"rims:a/x\"]}").valid());
        assertEquals("rims:pubb/legendary/artifact", draft("{\"schemaVersion\":2,"
                + "\"id\":\"rims:pubb/legendary/artifact\",\"tier\":\"legendary\","
                + "\"category\":\"artifact\",\"entries\":[\"rims:a/x\"]}").id());
    }

    @Test void keepsTheTierPairOptionalInVersionTwo() {
        LootPoolParser.PoolDraft draft = draft("{\"schemaVersion\":2,\"id\":\"rims:pubb/interference\","
                + "\"defaults\":{\"weight\":1,\"count\":[1,1]},\"entries\":[\"rims:a/x\",\"rims:a/y\"]}");
        assertEquals(null, draft.tier());
        assertEquals(null, draft.category());
        LootPool pool = parse("{\"schemaVersion\":2,\"id\":\"rims:pubb/interference\",\"entries\":["
                + "\"rims:a/x\",{\"item\":\"rims:a/y\",\"weight\":4}]}").pool().orElseThrow();
        assertEquals(2, pool.entries().size());
        assertEquals(4, pool.entries().get(1).weight());
    }

    @Test void reportsUnknownFieldsInVersionTwoDocuments() {
        LootPoolParser.ParseResult top = parse("{\"schemaVersion\":2,\"id\":\"rims:pubb/test\","
                + "\"comment\":\"hi\",\"entries\":[\"rims:a/x\"]}");
        assertEquals(List.of("INVALID_POOL_FILE"), codes(top));
        assertEquals("$.comment", top.problems().getFirst().path());
        assertTrue(top.problems().getFirst().message().contains("defaults"));

        LootPoolParser.ParseResult inDefaults = parse("{\"schemaVersion\":2,\"id\":\"rims:pubb/test\","
                + "\"defaults\":{\"chance\":1},\"entries\":[\"rims:a/x\"]}");
        assertEquals(List.of("INVALID_POOL_FILE"), codes(inDefaults));
        assertEquals("$.defaults.chance", inDefaults.problems().getFirst().path());

        LootPoolParser.ParseResult inEntry = parse(document2("{\"item\":\"rims:a/x\",\"luck\":1}"));
        assertEquals(List.of("INVALID_POOL_FILE"), codes(inEntry));
        assertEquals("$.entries[0].luck", inEntry.problems().getFirst().path());
    }

    @Test void requiresTagReferencesToBeWrittenWithLeadingHash() {
        LootPoolParser.ParseResult bare = parse(document2("{\"tag\":\"rims:pubb/swords\"}"));
        assertEquals(List.of("INVALID_TAG_ID"), codes(bare));
        assertEquals("$.entries[0].tag", bare.problems().getFirst().path());
        assertEquals(List.of("INVALID_TAG_ID"), codes(parse(document2("{\"tag\":\"#Rims:swords\"}"))));
        assertEquals(List.of("INVALID_TAG_ID"), codes(parse(document2("{\"tag\":\"#\"}"))));
    }

    @Test void rejectsSchemaVersionsOtherThanOneOrTwo() {
        LootPoolParser.ParseResult three = parse("{\"schemaVersion\":3,\"id\":\"rims:pubb/test\","
                + "\"entries\":[{\"item\":\"rims:a/x\",\"weight\":1}]}");
        assertEquals(List.of("INVALID_SCHEMA_VERSION"), codes(three));
        assertEquals("$.schemaVersion", three.problems().getFirst().path());
    }
}
