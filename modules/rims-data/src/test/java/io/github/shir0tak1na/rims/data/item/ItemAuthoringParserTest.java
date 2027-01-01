package io.github.shir0tak1na.rims.data.item;

import static org.junit.jupiter.api.Assertions.*;

import io.github.shir0tak1na.rims.api.item.RimsItemDefinition;
import io.github.shir0tak1na.rims.api.item.RimsItemId;
import io.github.shir0tak1na.rims.data.item.ItemAuthoringParser.ParseResult;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.TreeMap;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

class ItemAuthoringParserTest {
    private static ParseResult parse(String json) { return ItemAuthoringParser.parse("demo.json", json); }
    private static String item(String extra) {
        return "{\"schemaVersion\":1,\"id\":\"rims:demo/coin\",\"carrier\":\"minecraft:gold_nugget\",\"displayName\":\"Demo Coin\"" + extra + "}";
    }
    private static String withDisplayName(String valueJson) {
        return "{\"schemaVersion\":1,\"id\":\"rims:demo/coin\",\"carrier\":\"minecraft:gold_nugget\",\"displayName\":" + valueJson + "}";
    }
    private static List<String> codes(ParseResult result) { return result.problems().stream().map(AuthoringProblem::code).toList(); }
    private static void assertCode(ParseResult result, String code) {
        assertFalse(result.valid()); assertTrue(result.definition().isEmpty()); assertTrue(codes(result).contains(code), () -> "expected " + code + " in " + codes(result));
    }

    @Test void parsesCompleteDefinitionWithoutDroppingOrRewritingValues() {
        ParseResult result = parse("""
                {
                  "schemaVersion": 1,
                  "id": "rims:demo/field_kit",
                  "carrier": "minecraft:paper",
                  "displayName": "Field Kit 试用装",
                  "lore": ["First line", "Second line"],
                  "itemModel": "rims:item/field_kit",
                  "maxStackSize": 16,
                  "behavior": "none",
                  "allowedAttributes": ["cooldown", "tier"],
                  "attributes": {"charge": "003", "rarity": "rare"}
                }
                """);
        assertTrue(result.valid(), () -> result.problems().toString());
        RimsItemDefinition def = result.definition().orElseThrow();
        assertEquals("rims:demo/field_kit", def.id().asString());
        assertEquals("minecraft:paper", def.carrier());
        assertEquals("Field Kit 试用装", def.displayName());
        assertEquals(List.of("First line", "Second line"), def.lore());
        assertEquals("rims:item/field_kit", def.itemModel().orElseThrow());
        assertEquals(OptionalInt.of(16), def.maxStackSize());
        assertEquals("none", def.behavior());
        assertEquals(List.of("charge", "cooldown", "rarity", "tier"), List.copyOf(def.allowedAttributes()));
        assertEquals("003", def.defaultAttributes().get("charge"));
        assertEquals("rare", def.defaultAttributes().get("rarity"));
        assertThrows(UnsupportedOperationException.class, () -> def.lore().add("no"));
        assertThrows(UnsupportedOperationException.class, () -> def.allowedAttributes().add("no"));
        assertThrows(UnsupportedOperationException.class, () -> def.defaultAttributes().put("no", "no"));
    }

    @Test void minimalDocumentGetsConservativeDefaults() {
        ParseResult result = parse(item(""));
        assertTrue(result.valid(), () -> result.problems().toString());
        RimsItemDefinition def = result.definition().orElseThrow();
        assertEquals("none", def.behavior());
        assertTrue(def.lore().isEmpty());
        assertTrue(def.itemModel().isEmpty());
        assertTrue(def.maxStackSize().isEmpty());
        assertTrue(def.allowedAttributes().isEmpty());
        assertTrue(def.defaultAttributes().isEmpty());
    }

    @Test void syntaxErrorStopsAtFirstProblemWithSourcePosition() {
        ParseResult result = parse("{\n  \"schemaVersion\": 1,\n  \"id\": \"rims:a\",\n  \"id\": \"rims:b\"\n}");
        assertEquals(List.of("DUPLICATE_KEY"), codes(result));
        AuthoringProblem p = result.problems().getFirst();
        assertEquals("demo.json", p.file()); assertEquals(4, p.line()); assertEquals(3, p.column()); assertEquals("$", p.path());
        assertTrue(p.format().startsWith("demo.json:4:3 $ [DUPLICATE_KEY]"));
    }

    @Test void rejectsEmptyDocumentMissingSeparatorsTrailingCommasAndTrailingData() {
        assertCode(parse(" \r\n\t"), "INVALID_JSON");
        assertCode(parse("{\"schemaVersion\":1,}"), "INVALID_JSON");
        assertCode(parse("[1,]"), "INVALID_JSON");
        assertCode(parse("[1 2]"), "INVALID_JSON");
        assertCode(parse(item("") + " {}"), "INVALID_JSON");
        assertCode(parse("{\"a\":tru}"), "INVALID_JSON");
        assertCode(parse("{\"a\":01}"), "INVALID_JSON");
        assertCode(parse("{unquoted:1}"), "INVALID_JSON");
    }

    @Test void rootMustBeObjectAndTypeErrorsAreSemantic() {
        assertCode(parse("[]"), "INVALID_ROOT"); assertCode(parse("null"), "INVALID_ROOT");
        assertCode(parse("{\"schemaVersion\":\"1\",\"id\":\"rims:a\",\"carrier\":\"minecraft:paper\",\"displayName\":\"A\"}"), "INVALID_SCHEMA_VERSION");
        assertCode(parse("{\"schemaVersion\":2,\"id\":\"rims:a\",\"carrier\":\"minecraft:paper\",\"displayName\":\"A\"}"), "INVALID_SCHEMA_VERSION");
        assertCode(parse("{\"schemaVersion\":1.0,\"id\":\"rims:a\",\"carrier\":\"minecraft:paper\",\"displayName\":\"A\"}"), "INVALID_SCHEMA_VERSION");
    }

    @Test void missingRequiredFieldsAreAllReported() {
        ParseResult result = parse("{}");
        assertEquals(List.of("MISSING_FIELD", "MISSING_FIELD", "MISSING_FIELD", "MISSING_FIELD"), codes(result));
        assertEquals(List.of("$.schemaVersion", "$.id", "$.carrier", "$.displayName"), result.problems().stream().map(AuthoringProblem::path).toList());
    }

    @Test void unknownFieldsAreReportedAndNeverIgnored() {
        ParseResult result = parse(item(",\"behaviour\":\"none\",\"power\":9000"));
        assertEquals(List.of("UNKNOWN_FIELD", "UNKNOWN_FIELD"), codes(result));
        assertEquals(List.of("$.behaviour", "$.power"), result.problems().stream().map(AuthoringProblem::path).toList());
    }

    @Test void collectsIndependentSemanticProblemsInOneDocument() {
        ParseResult result = parse("{\"schemaVersion\":9,\"id\":\"Bad ID\",\"carrier\":\"minecraft:air\",\"displayName\":\"§red\",\"maxStackSize\":100,\"behavior\":\"FIRE\"}");
        assertEquals(List.of("INVALID_SCHEMA_VERSION", "INVALID_ITEM_ID", "INVALID_CARRIER_ID", "INVALID_DISPLAY_NAME", "INVALID_MAX_STACK_SIZE", "INVALID_BEHAVIOR"), codes(result));
        assertTrue(result.definition().isEmpty());
    }

    @Test void validatesLogicalIdsSeparatelyFromCarrierIds() {
        for (String id : List.of("rims", "rims:a:b", "Rims:a", ":a", "rims:", "rims:a b", "")) {
            ParseResult r = parse("{\"schemaVersion\":1,\"id\":\"" + id + "\",\"carrier\":\"minecraft:paper\",\"displayName\":\"A\"}");
            assertCode(r, "INVALID_ITEM_ID");
        }
        for (String carrier : List.of("paper", "minecraft:air", "other:paper", "minecraft:", "minecraft:Paper")) {
            ParseResult r = parse("{\"schemaVersion\":1,\"id\":\"rims:a\",\"carrier\":\"" + carrier + "\",\"displayName\":\"A\"}");
            assertCode(r, "INVALID_CARRIER_ID");
        }
        assertTrue(parse("{\"schemaVersion\":1,\"id\":\"ri_ms.odds:dir/a-b_c.d\",\"carrier\":\"minecraft:stone\",\"displayName\":\"A\"}").valid());
    }

    @Test void displayNameMustBeBoundedPlainText() {
        assertCode(parse(withDisplayName("\"   \"")), "INVALID_DISPLAY_NAME");
        assertCode(parse(withDisplayName("\"bad\\nline\"")), "INVALID_DISPLAY_NAME");
        assertCode(parse(withDisplayName("\"bad\\u00a7color\"")), "INVALID_DISPLAY_NAME");
        assertCode(parse(withDisplayName("\"" + "x".repeat(129) + "\"")), "INVALID_DISPLAY_NAME");
        assertCode(parse(withDisplayName("42")), "INVALID_DISPLAY_NAME");
        assertTrue(parse(withDisplayName("\"" + "x".repeat(128) + "\"")).valid());
    }

    @Test void loreEnforcesElementCountLineAndTotalBounds() {
        assertCode(parse(item(",\"lore\":\"single\"")), "INVALID_LORE");
        assertCode(parse(item(",\"lore\":[\"ok\",2,null,\"   \",\"§x\"]")), "INVALID_LORE");
        assertEquals(4, parse(item(",\"lore\":[\"ok\",2,null,\"   \",\"§x\"]")).problems().size());
        String line = "x".repeat(257);
        assertCode(parse(item(",\"lore\":[\"" + line + "\"]")), "INVALID_LORE");
        String max = "x".repeat(256);
        String prefix = item(",\"lore\":[");
        prefix = prefix.substring(0, prefix.length() - 1);
        StringBuilder tooMany = new StringBuilder(prefix);
        for (int i = 0; i < 25; i++) tooMany.append(i == 0 ? "" : ",").append("\"").append("x".repeat(10)).append(i).append("\"");
        assertCode(parse(tooMany.append("]}").toString()), "INVALID_LORE");
        StringBuilder tooLong = new StringBuilder(prefix);
        for (int i = 0; i < 24; i++) tooLong.append(i == 0 ? "" : ",").append("\"").append(max).append("\"");
        assertCode(parse(tooLong.append("]}").toString()), "INVALID_LORE");
    }

    @Test void modelMustBeAValidNamespacedIdentifier() {
        for (String model : List.of("paper", "Rims:item", "rims:", "rims:item/../Bad", "")) assertCode(parse(item(",\"itemModel\":\"" + model + "\"")), "INVALID_ITEM_MODEL");
        assertCode(parse(item(",\"itemModel\":12")), "INVALID_ITEM_MODEL");
        assertEquals("minecraft:paper", parse(item(",\"itemModel\":\"minecraft:paper\"")).definition().orElseThrow().itemModel().orElseThrow());
    }

    @Test void maxStackMustBeAnIntegerWithinAuthoringRange() {
        for (String raw : List.of("0", "100", "-1", "1.5", "2e1", "\"16\"", "true", "null", "99999999999999999999999")) assertCode(parse(item(",\"maxStackSize\":" + raw + "")), "INVALID_MAX_STACK_SIZE");
        assertEquals(OptionalInt.of(1), parse(item(",\"maxStackSize\":1")).definition().orElseThrow().maxStackSize());
        assertEquals(OptionalInt.of(99), parse(item(",\"maxStackSize\":99")).definition().orElseThrow().maxStackSize());
    }

    @Test void onlyNoOpBehaviorIsAcceptedByAuthoringSchemaOne() {
        for (String raw : List.of("\"Consume\"", "\"has space\"", "\"\"", "1", "null")) assertCode(parse(item(",\"behavior\":" + raw + "")), "INVALID_BEHAVIOR");
        for (String raw : List.of("consume", "launcher", "fire")) assertCode(parse(item(",\"behavior\":\"" + raw + "\"")), "UNSUPPORTED_BEHAVIOR");
        assertEquals("none", parse(item(",\"behavior\":\"none\"")).definition().orElseThrow().behavior());
    }

    @Test void attributesAreStringsAndInvalidEntriesAreNotSilentlyDropped() {
        assertCode(parse(item(",\"attributes\":[]")), "INVALID_ATTRIBUTES");
        ParseResult bad = parse(item(",\"attributes\":{\"charge\":3,\"ok\":true,\"nothing\":null,\"list\":[],\"Bad\":\"x\",\"long\":\"" + "v".repeat(257) + "\",\"good\":\"kept\"}"));
        assertTrue(codes(bad).stream().allMatch("INVALID_ATTRIBUTES"::equals));
        assertEquals(6, bad.problems().size(), () -> bad.problems().toString());
        assertTrue(bad.problems().stream().anyMatch(p -> p.path().equals("$.attributes.charge")));
        assertTrue(parse(item(",\"attributes\":{\"empty\":\"\",\"number_text\":\"123\",\"flag\":\"true\"}")).valid());
        assertCode(parse(item(",\"attributes\":{\"x\":\"\\ud800\"}")), "INVALID_JSON");
    }

    @Test void allowedAttributesAreDeduplicatedAgainstDefaultsAndBoundTotalKeys() {
        assertCode(parse(item(",\"allowedAttributes\":\"charge\"")), "INVALID_ALLOWED_ATTRIBUTES");
        assertCode(parse(item(",\"allowedAttributes\":[\"charge\",\"charge\"]")), "INVALID_ALLOWED_ATTRIBUTES");
        assertCode(parse(item(",\"allowedAttributes\":[\"charge\",\"Bad\"]")), "INVALID_ALLOWED_ATTRIBUTES");
        ParseResult okay = parse(item(",\"allowedAttributes\":[\"charge\",\"tier\"],\"attributes\":{\"charge\":\"2\"}"));
        assertTrue(okay.valid(), () -> okay.problems().toString());
        assertEquals(1, okay.definition().orElseThrow().defaultAttributes().size());
        assertEquals("2", okay.definition().orElseThrow().defaultAttributes().get("charge"));
    }

    @Test void decodesEscapesSurrogatePairsBomAndCrLfWithoutChangingText() {
        String json = "\ufeff{\r\n  \"schemaVersion\": 1,\r\n  \"id\": \"rims:demo\\/kit\",\r\n  \"carrier\": \"minecraft:paper\",\r\n  \"displayName\": \"Caf\\u00e9 \\ud83d\\ude00\",\r\n  \"lore\": [\"Caf\\u00e9 \\ud83d\\ude00\", \"quote \\\" and slash \\\\\"]\r\n}";
        ParseResult r = parse(json);
        assertTrue(r.valid(), () -> r.problems().toString());
        assertEquals("Café 😀", r.definition().orElseThrow().displayName());
        assertEquals("rims:demo/kit", r.definition().orElseThrow().id().asString());
        assertEquals(List.of("Café 😀", "quote \" and slash \\"), r.definition().orElseThrow().lore());
    }

    @Test void rejectsMalformedStringsEscapesControlsAndDeepNesting() {
        for (String json : List.of("{\"a\":\"unterminated}", "{\"a\":\"raw\nnewline\"}", "{\"a\":\"\\x41\"}", "{\"a\":\"\\u12G4\"}", "{\"a\":\"\\ud800\"}", "{\"a\":\"\\udc00\"}")) assertCode(parse(json), "INVALID_JSON");
        StringBuilder deep = new StringBuilder("{\"x\":");
        deep.append("[".repeat(33)).append("]".repeat(33)).append("}");
        assertCode(parse(deep.toString()), "INVALID_JSON");
    }

    @Test void problemRecordCarriesUsefulFormattingAndFileLabel() {
        AuthoringProblem p = new AuthoringProblem("items/coin.json", "$.carrier", 2, 13, "INVALID_CARRIER_ID", "bad carrier");
        assertEquals("items/coin.json:2:13 $.carrier [INVALID_CARRIER_ID] bad carrier", p.format());
        assertEquals("x.json", ItemAuthoringParser.parse("x.json", "null").problems().getFirst().file());
        assertThrows(IllegalArgumentException.class, () -> ItemAuthoringParser.parse(" ", "{}"));
        assertThrows(NullPointerException.class, () -> ItemAuthoringParser.parse("x.json", null));
    }

    @Test void v11FieldsParseIntoTheDefinitionWithoutBeingDropped() {
        ParseResult result = parse(item(",\"enchantments\":{\"minecraft:sharpness\":3,\"minecraft:knockback\":1},"
                + "\"unbreakable\":true,\"maxDamage\":8"));
        assertTrue(result.valid(), () -> result.problems().toString());
        RimsItemDefinition def = result.definition().orElseThrow();
        assertEquals(Map.of("minecraft:knockback", 1, "minecraft:sharpness", 3), def.enchantments());
        assertEquals(List.of("minecraft:knockback", "minecraft:sharpness"), List.copyOf(def.enchantments().keySet()));
        assertTrue(def.unbreakable());
        assertEquals(8, def.maxDamage());
        assertThrows(UnsupportedOperationException.class, () -> def.enchantments().put("rims:no", 1));
    }

    @Test void v11FieldsStayOptionalAndDefaultToEmptyFalseAndUnspecified() {
        RimsItemDefinition def = parse(item("")).definition().orElseThrow();
        assertTrue(def.enchantments().isEmpty());
        assertFalse(def.unbreakable());
        assertNull(def.maxDamage());
        RimsItemDefinition explicitOff = parse(item(",\"unbreakable\":false")).definition().orElseThrow();
        assertFalse(explicitOff.unbreakable());
    }

    @Test void enchantmentsRejectWrongShapeUnnamespacedIdsAndOutOfRangeLevels() {
        assertCode(parse(item(",\"enchantments\":[]")), "INVALID_ENCHANTMENTS");
        assertCode(parse(item(",\"enchantments\":\"sharpness\"")), "INVALID_ENCHANTMENTS");
        assertCode(parse(item(",\"enchantments\":{\"sharpness\":1}")), "INVALID_ENCHANTMENTS");
        assertCode(parse(item(",\"enchantments\":{\"minecraft:sharpness\":0}")), "INVALID_ENCHANTMENTS");
        assertCode(parse(item(",\"enchantments\":{\"minecraft:sharpness\":256}")), "INVALID_ENCHANTMENTS");
        assertCode(parse(item(",\"enchantments\":{\"minecraft:sharpness\":1.5}")), "INVALID_ENCHANTMENTS");
        assertCode(parse(item(",\"enchantments\":{\"minecraft:sharpness\":\"3\"}")), "INVALID_ENCHANTMENTS");
        assertCode(parse(item(",\"enchantments\":{\"minecraft:sharpness\":true}")), "INVALID_ENCHANTMENTS");
        assertTrue(parse(item(",\"enchantments\":{\"minecraft:sharpness\":255}")).valid());
        assertTrue(parse(item(",\"enchantments\":{\"minecraft:sharpness\":1}")).valid());
        assertCode(parse(item(",\"enchantments\":{\"minecraft:sharpness\":1,\"minecraft:sharpness\":2}")), "DUPLICATE_KEY");
        StringBuilder seventeen = new StringBuilder();
        for (int i = 0; i < 17; i++) seventeen.append(i == 0 ? "" : ",").append("\"rims:e").append(i).append("\":1");
        assertCode(parse(item(",\"enchantments\":{" + seventeen + "}")), "INVALID_ENCHANTMENTS");
        StringBuilder sixteen = new StringBuilder();
        for (int i = 0; i < 16; i++) sixteen.append(i == 0 ? "" : ",").append("\"rims:e").append(i).append("\":1");
        assertTrue(parse(item(",\"enchantments\":{" + sixteen + "}")).valid());
    }

    @Test void unbreakableMustBeAJsonBoolean() {
        for (String raw : List.of("\"true\"", "1", "null", "[]", "{}")) {
            assertCode(parse(item(",\"unbreakable\":" + raw)), "INVALID_UNBREAKABLE");
        }
        assertTrue(parse(item(",\"unbreakable\":true")).valid());
    }

    @Test void maxDamageMustBeAnIntegerWithinTheAuthoringRange() {
        for (String raw : List.of("0", "10001", "-1", "1.5", "\"8\"", "true", "null")) {
            assertCode(parse(item(",\"maxDamage\":" + raw)), "INVALID_MAX_DAMAGE");
        }
        assertEquals(1, parse(item(",\"maxDamage\":1")).definition().orElseThrow().maxDamage());
        assertEquals(10000, parse(item(",\"maxDamage\":10000")).definition().orElseThrow().maxDamage());
    }

    @Test void definitionRecordDefendsItsOwnV11Bounds() {
        RimsItemId id = RimsItemId.parse("rims:demo/coin").orElseThrow();
        for (Map<String, Integer> enchantments : List.of(
                Map.of("sharpness", 1),
                Map.of("minecraft:sharpness", 0),
                Map.of("minecraft:sharpness", 256))) {
            TreeMap<String, Integer> copy = new TreeMap<>(enchantments);
            assertThrows(IllegalArgumentException.class, () -> definition(id, copy, false, null));
        }
        assertThrows(IllegalArgumentException.class, () -> definition(id, new TreeMap<>(), false, 0));
        assertThrows(IllegalArgumentException.class, () -> definition(id, new TreeMap<>(), false, 10001));
        assertEquals(8, definition(id, new TreeMap<>(Map.of("minecraft:sharpness", 255)), true, 8).maxDamage());
    }

    private static RimsItemDefinition definition(RimsItemId id, TreeMap<String, Integer> enchantments,
            boolean unbreakable, Integer maxDamage) {
        return new RimsItemDefinition(id, "minecraft:paper", 1, "A", List.of(), Optional.empty(), OptionalInt.empty(),
                "none", new TreeSet<>(), new TreeMap<>(), enchantments, unbreakable, maxDamage);
    }
}
