package io.github.shir0tak1na.rims.data.item;

import static org.junit.jupiter.api.Assertions.*;

import io.github.shir0tak1na.rims.data.item.ItemPackLoader.LoadResult;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ItemPackLoaderTest {
    @TempDir Path dir;
    private static String valid(String id, String name) {
        return "{\"schemaVersion\":1,\"id\":\"" + id + "\",\"carrier\":\"minecraft:paper\",\"displayName\":\"" + name + "\"}";
    }
    private static List<String> codes(LoadResult result) { return result.problems().stream().map(AuthoringProblem::code).toList(); }
    private void write(String name, String text) throws IOException { Files.writeString(dir.resolve(name), text, StandardCharsets.UTF_8); }

    @Test void absentDirectoryIsACleanEmptyPackAndLoadNeverCreatesIt() {
        Path missing = dir.resolve("config").resolve("rims").resolve("items");
        LoadResult result = ItemPackLoader.load(missing);
        assertTrue(result.isClean()); assertTrue(result.missingDirectory()); assertEquals(0, result.filesRead());
        assertTrue(result.definitions().isEmpty()); assertFalse(Files.exists(dir.resolve("config")));
    }

    @Test void loadsFlatJsonFilesAndIgnoresOtherEntriesAndSubdirectories() throws IOException {
        write("z_coin.json", valid("rims:demo/coin", "Coin"));
        write("a_kit.json", valid("rims:demo/kit", "Kit").replace("minecraft:paper", "minecraft:gold_nugget"));
        write("notes.txt", "not json");
        write("UPPER.JSON", valid("rims:ignored/upper", "Ignored"));
        write("no_extension", "{}");
        Files.createDirectory(dir.resolve("directory.json"));
        Files.createDirectory(dir.resolve("nested"));
        Files.writeString(dir.resolve("nested").resolve("hidden.json"), valid("rims:ignored/nested", "Ignored"), StandardCharsets.UTF_8);
        LoadResult result = ItemPackLoader.load(dir);
        assertTrue(result.isClean(), () -> result.problems().toString());
        assertFalse(result.missingDirectory()); assertEquals(2, result.filesRead());
        assertEquals(List.of("rims:demo/kit", "rims:demo/coin"), result.definitions().stream().map(d -> d.id().asString()).toList());
        assertThrows(UnsupportedOperationException.class, () -> result.definitions().add(result.definitions().getFirst()));
    }

    @Test void emptyExistingDirectoryIsACleanEmptyPack() {
        LoadResult result = ItemPackLoader.load(dir);
        assertTrue(result.isClean()); assertFalse(result.missingDirectory()); assertEquals(0, result.filesRead()); assertTrue(result.definitions().isEmpty());
    }

    @Test void pathThatIsAFileIsRejected() throws IOException {
        Path file = dir.resolve("items");
        Files.writeString(file, "x", StandardCharsets.UTF_8);
        LoadResult result = ItemPackLoader.load(file);
        assertFalse(result.isClean()); assertEquals(List.of("NOT_A_DIRECTORY"), codes(result));
    }

    @Test void aggregatesProblemsAcrossFilesAndFlagsEveryBadDocument() throws IOException {
        write("01_valid.json", valid("rims:demo/ok", "OK"));
        write("02_missing_field.json", "{\"schemaVersion\":1}");
        write("03_semantic.json", "{\"schemaVersion\":1,\"id\":\"rims:demo/bad\",\"carrier\":\"minecraft:paper\",\"displayName\":\"Bad\",\"maxStackSize\":0}");
        write("04_broken.json", "{ not json");
        LoadResult result = ItemPackLoader.load(dir);
        assertFalse(result.isClean()); assertEquals(4, result.filesRead());
        assertEquals(List.of("MISSING_FIELD", "MISSING_FIELD", "MISSING_FIELD", "INVALID_MAX_STACK_SIZE", "INVALID_JSON"), codes(result));
        // A document with any semantic problem is diagnostic-only and is never offered as a definition.
        assertEquals(List.of("rims:demo/ok"), result.definitions().stream().map(d -> d.id().asString()).toList());
        assertEquals("02_missing_field.json", result.problems().getFirst().file());
    }

    @Test void duplicateIdFlagsTheLaterFilenameAndDoesNotAddASecondDefinition() throws IOException {
        write("b.json", valid("rims:same/item", "Second"));
        write("a.json", valid("rims:same/item", "First"));
        LoadResult result = ItemPackLoader.load(dir);
        assertFalse(result.isClean()); assertEquals(List.of("DUPLICATE_ITEM_ID"), codes(result));
        AuthoringProblem p = result.problems().getFirst();
        assertEquals("b.json", p.file()); assertEquals("$.id", p.path()); assertEquals(1, result.definitions().size());
        assertEquals("First", result.definitions().getFirst().displayName());
    }

    @Test void rejectsMalformedUtf8InsteadOfReplacingCharacters() throws IOException {
        Files.write(dir.resolve("bad.json"), new byte[]{'{', '"', 'x', '"', ':', '"', (byte) 0xff, (byte) 0xfe, '"', '}'});
        LoadResult result = ItemPackLoader.load(dir);
        assertEquals(List.of("INVALID_UTF8"), codes(result)); assertTrue(result.definitions().isEmpty());
    }

    @Test void stripsUtf8BomThroughParserAndHandlesChineseText() throws IOException {
        byte[] bom = {(byte) 0xef, (byte) 0xbb, (byte) 0xbf};
        byte[] body = valid("rims:demo/unicode", "测试道具").getBytes(StandardCharsets.UTF_8);
        byte[] joined = new byte[bom.length + body.length];
        System.arraycopy(bom, 0, joined, 0, bom.length); System.arraycopy(body, 0, joined, bom.length, body.length);
        Files.write(dir.resolve("unicode.json"), joined);
        LoadResult result = ItemPackLoader.load(dir);
        assertTrue(result.isClean(), () -> result.problems().toString());
        assertEquals("rims:demo/unicode", result.definitions().getFirst().id().asString());
        assertEquals("测试道具", result.definitions().getFirst().displayName());
    }

    @Test void rejectsEmptyAndOversizedDocuments() throws IOException {
        write("a_empty.json", "");
        Files.write(dir.resolve("b_huge.json"), new byte[ItemPackLoader.MAX_FILE_BYTES + 1]);
        LoadResult result = ItemPackLoader.load(dir);
        assertEquals(List.of("INVALID_JSON", "FILE_TOO_LARGE"), codes(result)); assertTrue(result.definitions().isEmpty());
    }

    @Test void enforcesTotalByteBudgetAcrossFiles() throws IOException {
        byte[] spaces = new byte[ItemPackLoader.MAX_FILE_BYTES];
        java.util.Arrays.fill(spaces, (byte) ' ');
        for (int i = 0; i < 65; i++) Files.write(dir.resolve(String.format("f%02d.json", i)), spaces);
        LoadResult result = ItemPackLoader.load(dir);
        assertFalse(result.isClean()); assertTrue(codes(result).contains("TOO_MANY_BYTES"));
        assertEquals(65, result.filesRead());
    }

    @Test void enforcesFileCountBudgetBeforeReading() throws IOException {
        for (int i = 0; i < ItemPackLoader.MAX_FILES + 1; i++) write(String.format("f%04d.json", i), "{}");
        LoadResult result = ItemPackLoader.load(dir);
        assertFalse(result.isClean()); assertEquals(List.of("TOO_MANY_FILES"), codes(result));
        assertTrue(result.definitions().isEmpty()); assertEquals(0, result.filesRead());
    }
}
