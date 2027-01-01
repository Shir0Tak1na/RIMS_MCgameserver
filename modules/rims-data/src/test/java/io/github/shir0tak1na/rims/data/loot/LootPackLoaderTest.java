package io.github.shir0tak1na.rims.data.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.loot.CountRange;
import io.github.shir0tak1na.rims.api.runtime.LootEntry;
import io.github.shir0tak1na.rims.api.runtime.LootPool;
import io.github.shir0tak1na.rims.data.item.AuthoringProblem;
import io.github.shir0tak1na.rims.data.loot.LootPackLoader.LoadResult;
import java.io.IOException;
import java.util.Arrays;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LootPackLoaderTest {
    @TempDir Path dir;

    private static String pool(String id, String entries) {
        return "{\"schemaVersion\":1,\"id\":\"" + id + "\",\"entries\":[" + entries + "]}";
    }

    private static String item(String id, int weight) {
        return "{\"item\":\"" + id + "\",\"weight\":" + weight + "}";
    }

    private static String reference(String id, int weight) {
        return "{\"pool\":\"" + id + "\",\"weight\":" + weight + "}";
    }

    private static List<String> codes(LoadResult result) {
        return result.problems().stream().map(AuthoringProblem::code).toList();
    }

    private void write(String name, String text) throws IOException {
        Files.writeString(dir.resolve(name), text, StandardCharsets.UTF_8);
    }

    @Test void loadsEveryJsonFileRecursivelySortedByRelativePath() throws IOException {
        write("b_common.json", pool("rims:pubb/common", item("rims:a/coin", 4)));
        write("a_roll.json", pool("rims:pubb/roll", item("rims:a/coin", 1) + "," + reference("rims:pubb/common", 5)));
        write("notes.txt", "not json");
        Files.createDirectory(dir.resolve("nested"));
        write("nested/hidden.json", pool("rims:ignored/nested", item("rims:a/x", 1)));
        LoadResult result = LootPackLoader.load(dir);
        assertTrue(result.isClean(), () -> result.problems().toString());
        assertFalse(result.missingDirectory());
        assertEquals(3, result.filesRead());
        assertEquals(List.of("rims:pubb/roll", "rims:pubb/common", "rims:ignored/nested"),
                result.pools().stream().map(LootPool::id).toList());
        assertEquals(2, result.pools().getFirst().entries().size());
        assertThrows(UnsupportedOperationException.class, () -> result.pools().add(result.pools().getFirst()));
    }

    @Test void duplicatePoolIdsAcrossFilesAreRejectedOnTheLaterFile() throws IOException {
        write("a_first.json", pool("rims:pubb/same", item("rims:a/coin", 1)));
        write("b_second.json", pool("rims:pubb/same", item("rims:a/coin", 2)));
        LoadResult result = LootPackLoader.load(dir);
        assertFalse(result.isClean());
        assertEquals(List.of("DUPLICATE_POOL"), codes(result));
        AuthoringProblem problem = result.problems().getFirst();
        assertEquals("b_second.json", problem.file());
        assertEquals("$.id", problem.path());
        assertEquals(1, result.pools().size());
        assertEquals(1, result.pools().getFirst().entries().getFirst().weight());
    }

    @Test void danglingPoolReferencesAreReportedInPoolAndEntryOrder() throws IOException {
        write("a_roll.json", pool("rims:pubb/roll",
                reference("rims:pubb/missing_one", 1) + "," + item("rims:a/coin", 2) + ","
                        + reference("rims:pubb/missing_two", 3)));
        write("b_common.json", pool("rims:pubb/common", item("rims:a/coin", 4)));
        LoadResult result = LootPackLoader.load(dir);
        assertFalse(result.isClean());
        assertEquals(List.of("DANGLING_POOL_REFERENCE", "DANGLING_POOL_REFERENCE"), codes(result));
        assertEquals("a_roll.json", result.problems().get(0).file());
        assertEquals("$.entries[0].pool", result.problems().get(0).path());
        assertEquals("$.entries[2].pool", result.problems().get(1).path());
        assertEquals(2, result.pools().size());
    }

    @Test void resolvableCrossFileReferencesStayClean() throws IOException {
        write("a_roll.json", pool("rims:pubb/roll", reference("rims:pubb/common", 5)));
        write("b_common.json", pool("rims:pubb/common", item("rims:a/coin", 4)));
        LoadResult result = LootPackLoader.load(dir);
        assertTrue(result.isClean(), () -> result.problems().toString());
        assertEquals(2, result.pools().size());
    }

    @Test void missingDirectoryIsADiagnosticAndIsNeverCreated() {
        Path missing = dir.resolve("config").resolve("rims").resolve("loot");
        LoadResult result = LootPackLoader.load(missing);
        assertTrue(result.missingDirectory());
        assertFalse(result.isClean());
        assertEquals(List.of("LOOT_DIRECTORY_MISSING"), codes(result));
        assertEquals(0, result.filesRead());
        assertTrue(result.pools().isEmpty());
        assertFalse(Files.exists(dir.resolve("config")));
    }

    @Test void emptyExistingDirectoryIsAnExplicitDiagnosticNotASilentEmptyPack() {
        LoadResult result = LootPackLoader.load(dir);
        assertFalse(result.missingDirectory());
        assertFalse(result.isClean());
        assertEquals(List.of("LOOT_DIRECTORY_EMPTY"), codes(result));
        assertEquals(0, result.filesRead());
        assertTrue(result.pools().isEmpty());
    }

    @Test void aggregatesPerFileProblemsInFilenameOrderAndKeepsGoodFiles() throws IOException {
        write("01_ok.json", pool("rims:pubb/ok", item("rims:a/coin", 1)));
        write("02_broken.json", "{ not json");
        write("03_semantic.json", pool("rims:pubb/bad", item("rims:a/coin", 0)));
        LoadResult result = LootPackLoader.load(dir);
        assertFalse(result.isClean());
        assertEquals(List.of("INVALID_JSON", "INVALID_WEIGHT"), codes(result));
        assertEquals("02_broken.json", result.problems().get(0).file());
        assertEquals("03_semantic.json", result.problems().get(1).file());
        assertEquals(3, result.filesRead());
        assertEquals(List.of("rims:pubb/ok"), result.pools().stream().map(LootPool::id).toList());
    }

    @Test void pathThatIsAFileIsRejected() throws IOException {
        Path file = dir.resolve("loot");
        Files.writeString(file, "x", StandardCharsets.UTF_8);
        LoadResult result = LootPackLoader.load(file);
        assertEquals(List.of("NOT_A_DIRECTORY"), codes(result));
    }

    @Test void rejectsMalformedUtf8InsteadOfReplacingCharacters() throws IOException {
        Files.write(dir.resolve("bad.json"), new byte[]{'{', '"', 'x', '"', ':', '"', (byte) 0xff, (byte) 0xfe, '"', '}'});
        LoadResult result = LootPackLoader.load(dir);
        assertEquals(List.of("INVALID_UTF8"), codes(result));
        assertTrue(result.pools().isEmpty());
    }

    @Test void rejectsOversizedDocuments() throws IOException {
        Files.write(dir.resolve("huge.json"), new byte[LootPackLoader.MAX_FILE_BYTES + 1]);
        LoadResult result = LootPackLoader.load(dir);
        assertEquals(List.of("FILE_TOO_LARGE"), codes(result));
    }

    @Test void requiresANonNullDirectory() {
        assertThrows(NullPointerException.class, () -> LootPackLoader.load(null));
    }

    /* --- authoring schema 2: tags.json, in-place expansion and aligned count vectors --- */

    private static String pool2(String id, String defaults, String entries) {
        return "{\"schemaVersion\":2,\"id\":\"" + id + "\"," + (defaults.isEmpty() ? "" : defaults + ",")
                + "\"entries\":[" + entries + "]}";
    }

    private static String tags(String tagId, String... items) {
        return "{\"schemaVersion\":1,\"tags\":{\"" + tagId + "\":["
                + String.join(",", Arrays.stream(items).map(item -> "\"" + item + "\"").toList())
                + "]}}";
    }

    @Test void expandsTagsInPlaceAndKeepsEntryWeightAndCount() throws IOException {
        write("tags.json", tags("rims:pubb/swords", "minecraft:iron_sword", "minecraft:diamond_sword"));
        write("a_pool.json", pool2("rims:pubb/rare/weapon", "\"defaults\":{\"weight\":10,\"count\":[2,4]}",
                "\"rims:interfere_pollution\","
                        + "{\"tag\":\"#rims:pubb/swords\",\"weight\":5},"
                        + "{\"item\":\"minecraft:arrow\",\"count\":[16,32]}"));
        LoadResult result = LootPackLoader.load(dir);
        assertTrue(result.isClean(), () -> result.problems().toString());
        assertEquals(1, result.filesRead());
        assertEquals(List.of("rims:pubb/rare/weapon"), result.pools().stream().map(LootPool::id).toList());
        LootPool pool = result.pools().getFirst();
        assertEquals(List.of("rims:interfere_pollution", "minecraft:iron_sword", "minecraft:diamond_sword",
                "minecraft:arrow"),
                pool.entries().stream().map(entry -> ((LootEntry.ItemEntry) entry).itemId()).toList());
        assertEquals(List.of(10, 5, 5, 10), pool.entries().stream().map(entry -> entry.weight()).toList());
        assertEquals(List.of(new CountRange(2, 4), new CountRange(2, 4), new CountRange(2, 4),
                new CountRange(16, 32)),
                result.counts("rims:pubb/rare/weapon"));
        assertEquals(pool.entries().size(), result.counts("rims:pubb/rare/weapon").size());
        assertEquals(List.of(), result.counts("rims:pubb/unknown"));
    }

    @Test void unknownTagsAreReportedAtTheAuthoringEntryIndex() throws IOException {
        write("a_pool.json", pool2("rims:pubb/rare/weapon", "",
                "\"rims:a/x\",{\"tag\":\"#rims:pubb/missing\"}"));
        LoadResult result = LootPackLoader.load(dir);
        assertFalse(result.isClean());
        assertEquals(List.of("UNKNOWN_TAG"), codes(result));
        assertEquals("$.entries[1].tag", result.problems().getFirst().path());
        assertEquals("a_pool.json", result.problems().getFirst().file());
    }

    @Test void tagsFileIsNeverLoadedAsAPool() throws IOException {
        write("tags.json", tags("rims:pubb/swords", "minecraft:iron_sword"));
        LoadResult onlyTags = LootPackLoader.load(dir);
        assertFalse(onlyTags.isClean());
        assertEquals(List.of("LOOT_DIRECTORY_EMPTY"), codes(onlyTags));
        assertEquals(0, onlyTags.filesRead());

        write("a_pool.json", pool("rims:pubb/common", item("rims:a/coin", 1)));
        LoadResult withPool = LootPackLoader.load(dir);
        assertTrue(withPool.isClean(), () -> withPool.problems().toString());
        assertEquals(1, withPool.filesRead());
        assertEquals(List.of("rims:pubb/common"), withPool.pools().stream().map(LootPool::id).toList());
    }

    @Test void invalidTagDeclarationsRejectTheWholeDirectory() throws IOException {
        write("a_pool.json", pool2("rims:pubb/rare/weapon", "", "{\"tag\":\"#rims:pubb/swords\"}"));
        write("tags.json", "{\"schemaVersion\":1,\"tags\":{\"rims:pubb/swords\":[]}}");
        LoadResult emptyTag = LootPackLoader.load(dir);
        assertEquals(List.of("EMPTY_TAG"), codes(emptyTag));
        assertEquals("tags.json", emptyTag.problems().getFirst().file());

        write("tags.json", "{ not json");
        LoadResult broken = LootPackLoader.load(dir);
        assertEquals(List.of("INVALID_TAGS_FILE"), codes(broken));
        assertEquals("tags.json", broken.problems().getFirst().file());

        write("tags.json", tags("rims:pubb/swords", "minecraft:iron_sword", "minecraft:iron_sword"));
        assertEquals(List.of("DUPLICATE_TAG_ITEM"), codes(LootPackLoader.load(dir)));
    }

    @Test void versionOnePoolsAreAlignedWithTheDefaultCount() throws IOException {
        write("a_pool.json", pool("rims:pubb/common", item("rims:a/coin", 4) + "," + item("rims:a/gem", 2)));
        LoadResult result = LootPackLoader.load(dir);
        assertTrue(result.isClean(), () -> result.problems().toString());
        assertEquals(List.of(CountRange.exact(1), CountRange.exact(1)), result.counts("rims:pubb/common"));
    }
}
