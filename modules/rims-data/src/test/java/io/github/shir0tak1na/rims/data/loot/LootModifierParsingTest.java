package io.github.shir0tak1na.rims.data.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.loot.LootModifier;
import io.github.shir0tak1na.rims.data.item.AuthoringProblem;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Locks the strict schema-2 modifier grammar and the one diagnostic code operators get. */
class LootModifierParsingTest {
    private static final String FILE = "pool.json";
    private static final String SWORD = "minecraft:diamond_sword";

    private static LootPoolParser.ParseResult parse(String json) {
        return LootPoolParser.parse(FILE, json);
    }

    private static List<String> codes(LootPoolParser.ParseResult result) {
        return result.problems().stream().map(AuthoringProblem::code).toList();
    }

    private static String document(String entries) {
        return "{\"schemaVersion\":2,\"id\":\"rims:pubb/test\",\"entries\":[" + entries + "]}";
    }

    private static LootPoolParser.ParseResult parseEntry(String entry) {
        return parse(document(entry));
    }

    /** Parses one entry and returns its single modifier list; the whole document must be valid. */
    private static List<LootModifier> modifiers(String modifierJson) {
        LootPoolParser.ParseResult result = parseEntry(entryWith(modifierJson));
        assertTrue(result.valid(), () -> result.problems().toString());
        return result.draft().orElseThrow().entries().getFirst().modifiers();
    }

    private static String entryWith(String modifierJson) {
        return "{\"item\":\"" + SWORD + "\",\"modifiers\":[" + modifierJson + "]}";
    }

    /** Every invalid modifier shape must surface as exactly one INVALID_MODIFIER diagnostic. */
    private static AuthoringProblem rejected(String modifierJson) {
        LootPoolParser.ParseResult result = parseEntry(entryWith(modifierJson));
        assertFalse(result.valid(), () -> "document was accepted: " + modifierJson);
        assertEquals(List.of("INVALID_MODIFIER"), codes(result), () -> result.problems().toString());
        assertEquals("$.entries[0].modifiers[0]", result.problems().getFirst().path());
        return result.problems().getFirst();
    }

    @Test void parsesAllFourModifierTypesWithTheirDefaults() {
        List<LootModifier> parsed = modifiers(
                "{\"type\":\"enchant_randomly\",\"group\":\"#rims:weapon\"},"
                + "{\"type\":\"enchant_randomly\",\"group\":\"#rims:pickaxe\",\"levels\":[2,3]},"
                + "{\"type\":\"set_enchantments\",\"enchantments\":{\"minecraft:mending\":1}},"
                + "{\"type\":\"set_damage\",\"range\":[0.05,0.95]},"
                + "{\"type\":\"set_components\",\"lore\":[\"RARE | 稀有\",\"second\"]}");
        assertEquals(5, parsed.size());
        assertEquals(new LootModifier.EnchantRandomly("#rims:weapon", 1, 1), parsed.get(0));
        assertEquals(new LootModifier.EnchantRandomly("#rims:pickaxe", 2, 3), parsed.get(1));
        assertEquals(Map.of("minecraft:mending", 1),
                assertInstanceOf(LootModifier.SetEnchantments.class, parsed.get(2)).enchantments());
        assertEquals(new LootModifier.SetDamage(0.05, 0.95), parsed.get(3));
        assertEquals(List.of("RARE | 稀有", "second"),
                assertInstanceOf(LootModifier.SetComponents.class, parsed.get(4)).lore());
        assertTrue(parseEntry("{\"item\":\"" + SWORD + "\"}").draft().orElseThrow().entries().getFirst()
                .modifiers().isEmpty());
    }

    @Test void acceptsTheLevelsIntegerShorthandAndTheLevelBoundaries() {
        assertEquals(List.of(new LootModifier.EnchantRandomly("#rims:weapon", 3, 3)),
                modifiers("{\"type\":\"enchant_randomly\",\"group\":\"#rims:weapon\",\"levels\":3}"));
        assertEquals(List.of(new LootModifier.EnchantRandomly("#rims:weapon", 1, 255)),
                modifiers("{\"type\":\"enchant_randomly\",\"group\":\"#rims:weapon\",\"levels\":[1,255]}"));
        assertEquals(List.of(new LootModifier.EnchantRandomly("#rims:weapon", 255, 255)),
                modifiers("{\"type\":\"enchant_randomly\",\"group\":\"#rims:weapon\",\"levels\":255}"));
    }

    @Test void rejectsLevelsOutsideOneTo255AndReversedRanges() {
        rejected("{\"type\":\"enchant_randomly\",\"group\":\"#rims:weapon\",\"levels\":0}");
        rejected("{\"type\":\"enchant_randomly\",\"group\":\"#rims:weapon\",\"levels\":256}");
        rejected("{\"type\":\"enchant_randomly\",\"group\":\"#rims:weapon\",\"levels\":[3,1]}");
        rejected("{\"type\":\"enchant_randomly\",\"group\":\"#rims:weapon\",\"levels\":[0,1]}");
        rejected("{\"type\":\"enchant_randomly\",\"group\":\"#rims:weapon\",\"levels\":1.5}");
        rejected("{\"type\":\"enchant_randomly\",\"group\":\"#rims:weapon\",\"levels\":\"2\"}");
        rejected("{\"type\":\"enchant_randomly\",\"group\":\"#rims:weapon\",\"levels\":[1]}");
    }

    @Test void enchantCurseDefaultsTheGroupTheLevelsAndTheTwentyPercentChance() {
        assertEquals(List.of(new LootModifier.EnchantCurse("#rims:curse", 1, 1, 0.20d)),
                modifiers("""
                        {"type":"enchant_curse"}
                        """.strip()));
        assertEquals(List.of(new LootModifier.EnchantCurse("#rims:curse", 1, 1, 0.20d)),
                modifiers("""
                        {"type":"enchant_curse","group":"#rims:curse","levels":[1,1],"chance":0.20}
                        """.strip()));
        assertEquals(List.of(new LootModifier.EnchantCurse("#rims:my_curses", 2, 3, 0.0d)),
                modifiers("""
                        {"type":"enchant_curse","group":"#rims:my_curses","levels":[2,3],"chance":0}
                        """.strip()));
        assertEquals(List.of(new LootModifier.EnchantCurse("#rims:curse", 1, 1, 1.0d)),
                modifiers("""
                        {"type":"enchant_curse","chance":1}
                        """.strip()));
        assertEquals(List.of(new LootModifier.EnchantCurse("#rims:curse", 255, 255, 0.5d)),
                modifiers("""
                        {"type":"enchant_curse","levels":255,"chance":0.5}
                        """.strip()));
        assertEquals(LootModifier.TYPE_ENCHANT_CURSE, modifiers("""
                {"type":"enchant_curse"}
                """.strip()).getFirst().type());
    }

    @Test void rejectsEnchantCurseOutsideTheChanceGroupAndLevelGrammar() {
        rejected("""
                {"type":"enchant_curse","chance":-0.1}
                """.strip());
        rejected("""
                {"type":"enchant_curse","chance":1.1}
                """.strip());
        rejected("""
                {"type":"enchant_curse","chance":"0.2"}
                """.strip());
        rejected("""
                {"type":"enchant_curse","chance":true}
                """.strip());
        rejected("""
                {"type":"enchant_curse","chance":null}
                """.strip());
        rejected("""
                {"type":"enchant_curse","chance":1e400}
                """.strip());
        rejected("""
                {"type":"enchant_curse","group":"rims:curse"}
                """.strip());
        rejected("""
                {"type":"enchant_curse","group":"#Rims:curse"}
                """.strip());
        rejected("""
                {"type":"enchant_curse","group":"#rims:"}
                """.strip());
        rejected("""
                {"type":"enchant_curse","group":7}
                """.strip());
        rejected("""
                {"type":"enchant_curse","levels":0}
                """.strip());
        rejected("""
                {"type":"enchant_curse","levels":256}
                """.strip());
        rejected("""
                {"type":"enchant_curse","levels":[3,1]}
                """.strip());
        rejected("""
                {"type":"enchant_curse","levels":"1"}
                """.strip());
        rejected("""
                {"type":"enchant_curse","percent":20}
                """.strip());
        assertTrue(rejected("""
                {"type":"enchant_curse","chance":1.5}
                """.strip()).message().contains("chance"));
        assertTrue(rejected("""
                {"type":"enchant_curse","group":"rims:curse"}
                """.strip()).message().contains("#namespace:path"));
        assertEquals("$.entries[0].modifiers[0]", rejected("""
                {"type":"enchant_curse","chance":-0.1}
                """.strip()).path());
    }

    @Test void enchantCurseKeepsItsFieldsInTheContentHash() {
        assertEquals(new LootModifier.EnchantCurse("#rims:curse", 1, 1, 0.20d),
                modifiers("""
                        {"type":"enchant_curse","chance":0.2}
                        """.strip()).getFirst());
        assertTrue(modifiers("""
                {"type":"enchant_curse","chance":0.2}
                """.strip()).getFirst().describe().contains("chance 0.2"));
    }

    @Test void requiresGroupToBeATagReference() {
        rejected("{\"type\":\"enchant_randomly\"}");
        rejected("{\"type\":\"enchant_randomly\",\"group\":\"rims:weapon\"}");
        rejected("{\"type\":\"enchant_randomly\",\"group\":\"#Rims:weapon\"}");
        rejected("{\"type\":\"enchant_randomly\",\"group\":\"#rims:\"}");
        rejected("{\"type\":\"enchant_randomly\",\"group\":\"#\"}");
        rejected("{\"type\":\"enchant_randomly\",\"group\":7}");
        assertTrue(rejected("{\"type\":\"enchant_randomly\",\"group\":\"rims:weapon\"}")
                .message().contains("#namespace:path"));
    }

    @Test void rejectsUnknownTypesUnknownFieldsAndNonObjectModifiers() {
        assertTrue(rejected("{\"type\":\"glow\"}").message().contains("enchant_randomly"));
        rejected("\"enchant_randomly\"");
        rejected("{\"group\":\"#rims:weapon\"}");
        rejected("{\"type\":7}");
        rejected("{\"type\":\"enchant_randomly\",\"group\":\"#rims:weapon\",\"chance\":2}");
        rejected("{\"type\":\"set_enchantments\",\"enchantments\":{\"minecraft:mending\":1},\"group\":\"#a:b\"}");
        rejected("{\"type\":\"set_damage\",\"range\":[0.1,0.2],\"levels\":[1,2]}");
        rejected("{\"type\":\"set_components\",\"lore\":[\"a\"],\"name\":\"x\"}");
    }

    @Test void rejectsSetEnchantmentsOutsideTheLevelAndIdGrammar() {
        rejected("{\"type\":\"set_enchantments\"}");
        rejected("{\"type\":\"set_enchantments\",\"enchantments\":{}}");
        rejected("{\"type\":\"set_enchantments\",\"enchantments\":{\"minecraft:mending\":0}}");
        rejected("{\"type\":\"set_enchantments\",\"enchantments\":{\"minecraft:mending\":256}}");
        rejected("{\"type\":\"set_enchantments\",\"enchantments\":{\"minecraft:mending\":1.5}}");
        rejected("{\"type\":\"set_enchantments\",\"enchantments\":{\"mending\":1}}");
        rejected("{\"type\":\"set_enchantments\",\"enchantments\":{\"Minecraft:mending\":1}}");
        rejected("{\"type\":\"set_enchantments\",\"enchantments\":[\"minecraft:mending\"]}");
        StringBuilder many = new StringBuilder("{\"type\":\"set_enchantments\",\"enchantments\":{");
        for (int index = 0; index <= LootModifier.MAX_ENCHANTMENTS; index++) {
            if (index > 0) many.append(',');
            many.append("\"minecraft:e").append(index).append("\":1");
        }
        many.append("}}");
        rejected(many.toString());
    }

    @Test void acceptsSetEnchantmentsAtTheLevelAndSizeBoundaries() {
        assertEquals(Map.of("minecraft:mending", 255, "minecraft:unbreaking", 1),
                assertInstanceOf(LootModifier.SetEnchantments.class, modifiers(
                        "{\"type\":\"set_enchantments\",\"enchantments\":{\"minecraft:unbreaking\":1,\"minecraft:mending\":255}}")
                        .getFirst()).enchantments());
    }

    @Test void rejectsSetDamageOutsideTheUnitInterval() {
        rejected("{\"type\":\"set_damage\"}");
        rejected("{\"type\":\"set_damage\",\"range\":[0.5]}");
        rejected("{\"type\":\"set_damage\",\"range\":\"0.5\"}");
        rejected("{\"type\":\"set_damage\",\"range\":[0.5,0.4]}");
        rejected("{\"type\":\"set_damage\",\"range\":[-0.1,0.5]}");
        rejected("{\"type\":\"set_damage\",\"range\":[0.0,1.1]}");
        rejected("{\"type\":\"set_damage\",\"range\":[\"0.1\",0.2]}");
        assertEquals(new LootModifier.SetDamage(0.0, 1.0),
                modifiers("{\"type\":\"set_damage\",\"range\":[0,1]}").getFirst());
        assertEquals(new LootModifier.SetDamage(0.5, 0.5),
                modifiers("{\"type\":\"set_damage\",\"range\":[0.5,0.5]}").getFirst());
    }

    @Test void rejectsLoreBeyondTheLineCountOrLineLengthLimits() {
        rejected("{\"type\":\"set_components\"}");
        rejected("{\"type\":\"set_components\",\"lore\":[]}");
        rejected("{\"type\":\"set_components\",\"lore\":[1]}");
        rejected("{\"type\":\"set_components\",\"lore\":[" + overLines(LootModifier.MAX_LORE_LINES + 1) + "]}");
        rejected("{\"type\":\"set_components\",\"lore\":[\"" + line(LootModifier.MAX_LORE_LINE_LENGTH + 1) + "\"]}");
        assertEquals(LootModifier.MAX_LORE_LINE_LENGTH, ((LootModifier.SetComponents) modifiers(
                "{\"type\":\"set_components\",\"lore\":[\"" + line(LootModifier.MAX_LORE_LINE_LENGTH) + "\"]}")
                .getFirst()).lore().getFirst().length());
        assertEquals(LootModifier.MAX_LORE_LINES, ((LootModifier.SetComponents) modifiers(
                "{\"type\":\"set_components\",\"lore\":[" + overLines(LootModifier.MAX_LORE_LINES) + "]}")
                .getFirst()).lore().size());
    }

    private static String line(int length) {
        return "x".repeat(length);
    }

    private static String overLines(int count) {
        List<String> lines = new ArrayList<>();
        for (int index = 0; index < count; index++) lines.add("\"line" + index + "\"");
        return String.join(",", lines);
    }

    @Test void rejectsModifierArraysThatAreEmptyOversizedOrNotArrays() {
        LootPoolParser.ParseResult notArray = parseEntry("{\"item\":\"" + SWORD + "\",\"modifiers\":{}}");
        assertEquals(List.of("INVALID_MODIFIER"), codes(notArray));
        assertEquals("$.entries[0].modifiers", notArray.problems().getFirst().path());
        LootPoolParser.ParseResult empty = parseEntry("{\"item\":\"" + SWORD + "\",\"modifiers\":[]}");
        assertEquals(List.of("INVALID_MODIFIER"), codes(empty));
        StringBuilder many = new StringBuilder("{\"item\":\"" + SWORD + "\",\"modifiers\":[");
        for (int index = 0; index <= LootModifier.MAX_PER_ENTRY; index++) {
            if (index > 0) many.append(',');
            many.append("{\"type\":\"set_damage\",\"range\":[0,1]}");
        }
        many.append("]}");
        assertEquals(List.of("INVALID_MODIFIER"), codes(parseEntry(many.toString())));
        StringBuilder boundary = new StringBuilder("{\"item\":\"" + SWORD + "\",\"modifiers\":[");
        for (int index = 0; index < LootModifier.MAX_PER_ENTRY; index++) {
            if (index > 0) boundary.append(',');
            boundary.append("{\"type\":\"set_damage\",\"range\":[0,1]}");
        }
        boundary.append("]}");
        assertEquals(LootModifier.MAX_PER_ENTRY, parseEntry(boundary.toString()).draft().orElseThrow()
                .entries().getFirst().modifiers().size());
    }

    @Test void diagnosticsPointAtTheFailingModifierElement() {
        LootPoolParser.ParseResult result = parseEntry(entryWith(
                "{\"type\":\"set_damage\",\"range\":[0,1]},"
                        + "{\"type\":\"set_damage\",\"range\":[2,3]}"));
        assertEquals(List.of("INVALID_MODIFIER"), codes(result));
        assertEquals("$.entries[0].modifiers[1]", result.problems().getFirst().path());
        assertEquals(FILE, result.problems().getFirst().file());
    }

    @Test void modifierOrderIsPreserved() {
        List<LootModifier> parsed = modifiers(
                "{\"type\":\"set_components\",\"lore\":[\"a\"]},"
                        + "{\"type\":\"set_damage\",\"range\":[0,1]},"
                        + "{\"type\":\"enchant_randomly\",\"group\":\"#rims:weapon\"}");
        assertEquals(List.of(LootModifier.TYPE_SET_COMPONENTS, LootModifier.TYPE_SET_DAMAGE,
                LootModifier.TYPE_ENCHANT_RANDOMLY), parsed.stream().map(LootModifier::type).toList());
    }

    @Test void tagEntriesCarryTheirModifiersIntoExpansion() {
        LootPoolParser.ParseResult result = parseEntry("{\"tag\":\"#rims:pubb/swords\",\"modifiers\":["
                + "{\"type\":\"enchant_randomly\",\"group\":\"#rims:weapon\"}]}");
        assertTrue(result.valid(), () -> result.problems().toString());
        LootPoolParser.EntryDraft.Tag tag = assertInstanceOf(LootPoolParser.EntryDraft.Tag.class,
                result.draft().orElseThrow().entries().getFirst());
        assertEquals(1, tag.modifiers().size());
        assertTrue(result.pool().isEmpty());
    }

    @Test void poolReferencesCannotDeclareModifiers() {
        LootPoolParser.ParseResult result = parseEntry("{\"pool\":\"rims:pubb/other\",\"modifiers\":["
                + "{\"type\":\"set_damage\",\"range\":[0,1]}]}");
        assertEquals(List.of("INVALID_MODIFIER"), codes(result));
        assertEquals("$.entries[0].modifiers", result.problems().getFirst().path());
    }

    @Test void schemaOneDocumentsStillAskForVersionTwo() {
        LootPoolParser.ParseResult result = parse("{\"schemaVersion\":1,\"id\":\"rims:pubb/test\",\"entries\":["
                + "{\"item\":\"" + SWORD + "\",\"weight\":1,\"modifiers\":["
                + "{\"type\":\"set_damage\",\"range\":[0,1]}]}]}");
        assertEquals(List.of("INVALID_POOL_FILE"), codes(result));
        assertEquals("$.entries[0].modifiers", result.problems().getFirst().path());
        assertTrue(result.problems().getFirst().message().contains("schemaVersion 2"));
    }
}
