package io.github.shir0tak1na.rims.data.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
                "{\"schemaVersion\":2,\"id\":\"rims:pubb/test\",\"entries\":[{\"item\":\"rims:a/x\",\"weight\":1}]}")));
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
}
