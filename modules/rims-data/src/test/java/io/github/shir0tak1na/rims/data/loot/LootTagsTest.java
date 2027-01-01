package io.github.shir0tak1na.rims.data.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.data.item.AuthoringProblem;
import java.util.List;
import org.junit.jupiter.api.Test;

class LootTagsTest {
    private static final String FILE = "tags.json";

    private static LootTags.Result parse(String json) {
        return LootTags.parse(FILE, json);
    }

    private static List<String> codes(LootTags.Result result) {
        return result.problems().stream().map(AuthoringProblem::code).toList();
    }

    private static String document(String tags) {
        return "{\"schemaVersion\":1,\"tags\":{" + tags + "}}";
    }

    @Test void readsDeclaredTagsInAuthoringOrder() {
        LootTags.Result result = parse(document(
                "\"rims:pubb/swords\":[\"minecraft:iron_sword\",\"minecraft:diamond_sword\"],"
                        + "\"rims:pubb/bows\":[\"minecraft:bow\"]"));
        assertTrue(result.isClean(), () -> result.problems().toString());
        assertEquals(List.of("rims:pubb/swords", "rims:pubb/bows"), List.copyOf(result.tags().keySet()));
        assertEquals(List.of("minecraft:iron_sword", "minecraft:diamond_sword"),
                result.items("rims:pubb/swords"));
        assertEquals(List.of(), result.items("rims:pubb/unknown"));
    }

    @Test void rejectsDocumentsThatAreNotTheDeclaredShape() {
        assertEquals(List.of("INVALID_TAGS_FILE"), codes(parse("{ not json")));
        assertEquals(List.of("INVALID_TAGS_FILE"), codes(parse("[]")));
        assertEquals(List.of("INVALID_TAGS_FILE"), codes(parse("{\"schemaVersion\":2,\"tags\":{}}")));
        assertEquals(List.of("INVALID_TAGS_FILE", "INVALID_TAGS_FILE"),
                codes(parse("{\"schemaVersion\":1,\"tags\":[],\"extra\":1}")));
        assertEquals(List.of("INVALID_TAGS_FILE"), codes(parse("{\"schemaVersion\":1}")));
        assertEquals(List.of("INVALID_TAGS_FILE"), codes(parse("{\"schemaVersion\":1,\"tags\":{\"rims:a/b\":[1]}}")));
    }

    @Test void reportsInvalidTagIdsAndUnknownIdGrammar() {
        LootTags.Result result = parse(document("\"Rims:pubb/swords\":[\"minecraft:iron_sword\"]"));
        assertEquals(List.of("INVALID_TAG_ID"), codes(result));
        assertEquals("$.tags.Rims:pubb/swords", result.problems().getFirst().path());
        assertEquals(List.of("INVALID_TAG_ID"), codes(parse(document("\"not namespaced\":[\"minecraft:bow\"]"))));
    }

    @Test void rejectsEmptyTagsOversizedTagsAndDuplicateItems() {
        LootTags.Result empty = parse(document("\"rims:pubb/empty\":[]"));
        assertEquals(List.of("EMPTY_TAG"), codes(empty));
        assertEquals("$.tags.rims:pubb/empty", empty.problems().getFirst().path());

        LootTags.Result duplicate = parse(document(
                "\"rims:pubb/swords\":[\"minecraft:iron_sword\",\"minecraft:iron_sword\"]"));
        assertEquals(List.of("DUPLICATE_TAG_ITEM"), codes(duplicate));

        StringBuilder many = new StringBuilder("\"rims:pubb/big\":[");
        for (int index = 0; index <= LootTags.MAX_ITEMS_PER_TAG; index++) {
            if (index > 0) many.append(',');
            many.append("\"minecraft:item_" + index + "\"");
        }
        many.append(']');
        assertEquals(List.of("INVALID_TAGS_FILE"), codes(parse(document(many.toString()))));
    }

    @Test void rejectsNullArgumentsInsteadOfGuessing() {
        assertThrows(NullPointerException.class, () -> LootTags.parse(FILE, null));
        assertThrows(IllegalArgumentException.class, () -> LootTags.parse(null, "{}"));
        assertThrows(IllegalArgumentException.class, () -> LootTags.parse(" ", "{}"));
    }

    @Test void emptyDeclarationIsCleanAndHasNoTags() {
        LootTags.Result empty = LootTags.Result.empty();
        assertTrue(empty.isClean());
        assertTrue(empty.tags().isEmpty());
    }
}
