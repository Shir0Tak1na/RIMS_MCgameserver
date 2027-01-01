package io.github.shir0tak1na.rims.data.loot;

import io.github.shir0tak1na.rims.api.runtime.LootEntry;
import io.github.shir0tak1na.rims.api.runtime.LootPool;
import io.github.shir0tak1na.rims.data.item.AuthoringProblem;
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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Reads a flat, operator-authored loot directory: one {@code *.json} file per pool. The loader never
 * writes or creates files and never installs partial results; pools plus problems are a report and
 * only a clean report may be published by the host.
 *
 * <p>Per-file syntax and semantic checks belong to {@link LootPoolParser}. This loader adds the
 * cross-file concerns that only a whole directory can answer: duplicate pool ids between files and
 * references to pools that no file declares. Reference cycles and nesting depth stay with the frozen
 * {@code LootCatalog.compile} contract and are reported by the host as a runtime diagnostic.
 */
public final class LootPackLoader {
    /** Largest accepted single file, matching the item authoring limit. */
    public static final int MAX_FILE_BYTES = 262_144;
    /** Cumulative byte budget for one loot directory. */
    public static final long MAX_TOTAL_BYTES = 16L * 1024L * 1024L;
    /** Largest accepted number of pool files. */
    public static final int MAX_FILES = 4096;
    /** Only immediate files with this extension are candidates. */
    public static final String EXTENSION = ".json";

    private LootPackLoader() {}

    /** Parsed pools are for diagnostics when problems is non-empty; callers must require {@link #isClean()}. */
    public record LoadResult(List<LootPool> pools, List<AuthoringProblem> problems, int filesRead,
                             boolean missingDirectory) {
        public LoadResult {
            pools = List.copyOf(pools);
            problems = List.copyOf(problems);
            if (filesRead < 0) throw new IllegalArgumentException("filesRead must be non-negative");
        }

        public boolean isClean() {
            return problems.isEmpty();
        }
    }

    /** Loads only immediate regular {@code *.json} files (no recursion, no symlink following), sorted by filename. */
    public static LoadResult load(Path directory) {
        if (directory == null) throw new NullPointerException("directory");
        Path root = directory.toAbsolutePath().normalize();
        if (!Files.exists(root, LinkOption.NOFOLLOW_LINKS)) {
            return new LoadResult(List.of(), List.of(new AuthoringProblem(root.toString(), "$", 1, 1,
                    "LOOT_DIRECTORY_MISSING",
                    "loot directory does not exist; create it and add one .json file per pool")), 0, true);
        }
        if (!Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) {
            return failed(root, "NOT_A_DIRECTORY", "loot authoring path exists but is not a directory");
        }
        List<Path> candidates = new ArrayList<>();
        try (Stream<Path> entries = Files.list(root)) {
            entries.filter(path -> Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
                    .filter(path -> path.getFileName().toString().endsWith(EXTENSION))
                    .forEach(candidates::add);
        } catch (IOException | UncheckedIOException error) {
            return failed(root, "IO_ERROR", "cannot list loot directory: " + reason(error));
        }
        candidates.sort((left, right) -> left.getFileName().toString().compareTo(right.getFileName().toString()));
        if (candidates.size() > MAX_FILES) {
            return failed(root, "TOO_MANY_FILES",
                    "found " + candidates.size() + " loot files; limit is " + MAX_FILES);
        }
        if (candidates.isEmpty()) {
            return new LoadResult(List.of(), List.of(new AuthoringProblem(root.toString(), "$", 1, 1,
                    "LOOT_DIRECTORY_EMPTY",
                    "loot directory contains no .json pool files; an empty catalogue is not published")), 0, false);
        }

        List<LootPool> pools = new ArrayList<>();
        List<String> owners = new ArrayList<>();
        List<AuthoringProblem> problems = new ArrayList<>();
        Map<String, String> firstOwner = new HashMap<>();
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
                        "loot directory exceeds " + MAX_TOTAL_BYTES + " bytes in total"));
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
            LootPoolParser.ParseResult parsed = LootPoolParser.parse(name, json);
            problems.addAll(parsed.problems());
            if (parsed.pool().isPresent()) {
                LootPool pool = parsed.pool().get();
                String owner = firstOwner.putIfAbsent(pool.id(), name);
                if (owner != null) {
                    problems.add(new AuthoringProblem(name, "$.id", 1, 1, "DUPLICATE_POOL",
                            "pool " + pool.id() + " is already declared in " + owner));
                } else {
                    pools.add(pool);
                    owners.add(name);
                }
            }
        }
        problems.addAll(danglingReferences(pools, owners));
        return new LoadResult(pools, problems, filesRead, false);
    }

    /* Reported after every file so the aggregated report stays deterministic: file order first, references last. */
    private static List<AuthoringProblem> danglingReferences(List<LootPool> pools, List<String> owners) {
        Set<String> declared = new HashSet<>();
        for (LootPool pool : pools) declared.add(pool.id());
        List<AuthoringProblem> problems = new ArrayList<>();
        for (int poolIndex = 0; poolIndex < pools.size(); poolIndex++) {
            LootPool pool = pools.get(poolIndex);
            List<LootEntry> entries = pool.entries();
            for (int entryIndex = 0; entryIndex < entries.size(); entryIndex++) {
                if (entries.get(entryIndex) instanceof LootEntry.PoolReference reference
                        && !declared.contains(reference.poolId())) {
                    problems.add(new AuthoringProblem(owners.get(poolIndex),
                            "$.entries[" + entryIndex + "].pool", 1, 1, "DANGLING_POOL_REFERENCE",
                            "pool " + pool.id() + " references unknown pool " + reference.poolId()
                                    + "; no loot file in this directory declares it"));
                }
            }
        }
        return problems;
    }

    private static LoadResult failed(Path root, String code, String message) {
        return new LoadResult(List.of(), List.of(new AuthoringProblem(root.toString(), "$", 1, 1, code, message)), 0,
                false);
    }

    private static String reason(Throwable error) {
        String message = error.getMessage();
        return message == null || message.isBlank() ? error.getClass().getSimpleName() : message;
    }
}
