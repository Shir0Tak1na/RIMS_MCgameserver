package io.github.shir0tak1na.rims.data.item;

import io.github.shir0tak1na.rims.api.item.RimsItemDefinition;
import io.github.shir0tak1na.rims.api.item.RimsItemId;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * Reads a flat, operator-authored item directory. The loader never writes or creates files and never
 * installs partial results. Definitions plus problems are a report; only a clean report may be activated.
 */
public final class ItemPackLoader {
    public static final int MAX_FILE_BYTES = 262_144;
    public static final long MAX_TOTAL_BYTES = 16L * 1024L * 1024L;
    public static final int MAX_FILES = 4096;
    public static final String EXTENSION = ".json";

    private ItemPackLoader() {}

    /** Parsed definitions are for diagnostics when problems is non-empty; callers must require isClean(). */
    public record LoadResult(List<RimsItemDefinition> definitions, List<AuthoringProblem> problems,
                             int filesRead, boolean missingDirectory) {
        public LoadResult {
            definitions = List.copyOf(definitions);
            problems = List.copyOf(problems);
            if (filesRead < 0) throw new IllegalArgumentException("filesRead must be non-negative");
        }

        public boolean isClean() {
            return problems.isEmpty();
        }
    }

    /** Loads only immediate regular *.json files (no recursion, no symlink following), sorted by filename. */
    public static LoadResult load(Path directory) {
        if (directory == null) throw new NullPointerException("directory");
        Path root = directory.toAbsolutePath().normalize();
        if (!Files.exists(root, LinkOption.NOFOLLOW_LINKS)) {
            return new LoadResult(List.of(), List.of(), 0, true);
        }
        if (!Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) {
            return failed(root, root.toString(), 0, "NOT_A_DIRECTORY", "item authoring path exists but is not a directory");
        }
        List<Path> candidates = new ArrayList<>();
        try (Stream<Path> entries = Files.list(root)) {
            entries.filter(path -> Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
                    .filter(path -> path.getFileName().toString().endsWith(EXTENSION))
                    .forEach(candidates::add);
        } catch (IOException | UncheckedIOException error) {
            return failed(root, root.toString(), 0, "IO_ERROR", "cannot list item directory: " + reason(error));
        }
        candidates.sort((left, right) -> left.getFileName().toString().compareTo(right.getFileName().toString()));
        if (candidates.size() > MAX_FILES) {
            return failed(root, root.toString(), 0, "TOO_MANY_FILES",
                    "found " + candidates.size() + " item files; limit is " + MAX_FILES);
        }

        List<RimsItemDefinition> definitions = new ArrayList<>();
        List<AuthoringProblem> problems = new ArrayList<>();
        Map<RimsItemId, String> firstOwner = new HashMap<>();
        long totalBytes = 0;
        int filesRead = 0;
        for (Path candidate : candidates) {
            String name = candidate.getFileName().toString();
            filesRead++;
            long size;
            try {
                size = Files.size(candidate);
            } catch (IOException error) {
                problems.add(new AuthoringProblem(name, "$", 1, 1, "IO_ERROR", "cannot read file size: " + reason(error)));
                continue;
            }
            if (size > MAX_FILE_BYTES) {
                problems.add(new AuthoringProblem(name, "$", 1, 1, "FILE_TOO_LARGE",
                        "file is " + size + " bytes; limit is " + MAX_FILE_BYTES));
                continue;
            }
            if (totalBytes + size > MAX_TOTAL_BYTES) {
                problems.add(new AuthoringProblem(name, "$", 1, 1, "TOO_MANY_BYTES",
                        "item directory exceeds " + MAX_TOTAL_BYTES + " bytes in total"));
                break;
            }
            totalBytes += size;
            byte[] bytes;
            try {
                bytes = Files.readAllBytes(candidate);
            } catch (IOException | OutOfMemoryError error) {
                problems.add(new AuthoringProblem(name, "$", 1, 1, "IO_ERROR", "cannot read file: " + reason(error)));
                continue;
            }
            if (bytes.length > MAX_FILE_BYTES) {
                problems.add(new AuthoringProblem(name, "$", 1, 1, "FILE_TOO_LARGE",
                        "file is " + bytes.length + " bytes; limit is " + MAX_FILE_BYTES));
                continue;
            }
            String json;
            try {
                json = StandardCharsets.UTF_8.newDecoder()
                        .onMalformedInput(CodingErrorAction.REPORT)
                        .onUnmappableCharacter(CodingErrorAction.REPORT)
                        .decode(ByteBuffer.wrap(bytes)).toString();
            } catch (CharacterCodingException invalid) {
                problems.add(new AuthoringProblem(name, "$", 1, 1, "INVALID_UTF8",
                        "file is not valid UTF-8; save it as UTF-8 without malformed byte sequences"));
                continue;
            }
            ItemAuthoringParser.ParseResult parsed = ItemAuthoringParser.parse(name, json);
            problems.addAll(parsed.problems());
            if (parsed.definition().isPresent()) {
                RimsItemDefinition definition = parsed.definition().get();
                String owner = firstOwner.putIfAbsent(definition.id(), name);
                if (owner != null) {
                    problems.add(new AuthoringProblem(name, "$.id", 1, 1, "DUPLICATE_ITEM_ID",
                            "item " + definition.id().asString() + " is already defined in " + owner));
                } else {
                    definitions.add(definition);
                }
            }
        }
        return new LoadResult(definitions, problems, filesRead, false);
    }

    private static LoadResult failed(Path root, String path, int filesRead, String code, String message) {
        return new LoadResult(List.of(), List.of(new AuthoringProblem(path, "$", 1, 1, code, message)), filesRead, false);
    }

    private static String reason(Throwable error) {
        String message = error.getMessage();
        return message == null || message.isBlank() ? error.getClass().getSimpleName() : message;
    }
}
