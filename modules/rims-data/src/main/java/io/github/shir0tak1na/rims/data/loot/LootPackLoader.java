package io.github.shir0tak1na.rims.data.loot;

import io.github.shir0tak1na.rims.api.loot.CountRange;
import io.github.shir0tak1na.rims.api.loot.LootModifier;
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
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Reads a flat, operator-authored loot directory: one {@code *.json} file per pool plus the optional
 * {@code tags.json}. The loader never writes or creates files and never installs partial results; pools,
 * counts plus problems are a report and only a clean report may be published by the host.
 *
 * <p>Per-file syntax and semantic checks belong to {@link LootPoolParser}. This loader adds the
 * cross-file concerns that only a whole directory can answer: duplicate pool ids between files,
 * tag expansion against {@link LootTags}, references to pools that no file declares and the final
 * one-to-one count vectors. Tag entries are spliced <em>in place</em> before compilation: every item of
 * the tag becomes one entry with the tag entry's weight and count, in the declared tag order, so
 * expanded entries are ordered and count toward the pool limits exactly like authored ones.
 *
 * <p>{@code tags.json} is reserved and is never treated as a pool file, so a directory that only holds
 * it is still an empty loot directory. Reference cycles and nesting depth stay with the frozen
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
    /** Directory nesting allowed below the loot root; deeper files are ignored. */
    public static final int MAX_DEPTH = 8;
    /** Reserved tag declaration file; excluded from the pool file count. */
    public static final String TAGS_FILE = LootTags.FILE_NAME;

    private LootPackLoader() {}

    /**
     * Parsed pools, their aligned count vectors and per-entry modifier lists, plus every diagnostic;
     * callers must require {@link #isClean()} before publishing because a non-clean report may hold
     * partially expanded pools.
     */
    public record LoadResult(List<LootPool> pools, Map<String, List<CountRange>> counts,
                             Map<String, List<List<LootModifier>>> modifiers, List<AuthoringProblem> problems,
                             int filesRead, boolean missingDirectory) {
        public LoadResult {
            pools = List.copyOf(pools);
            LinkedHashMap<String, List<CountRange>> countCopy = new LinkedHashMap<>();
            for (Map.Entry<String, List<CountRange>> member : counts.entrySet()) {
                countCopy.put(member.getKey(), List.copyOf(member.getValue()));
            }
            counts = Collections.unmodifiableMap(countCopy);
            LinkedHashMap<String, List<List<LootModifier>>> modifierCopy = new LinkedHashMap<>();
            for (Map.Entry<String, List<List<LootModifier>>> member : modifiers.entrySet()) {
                List<List<LootModifier>> perEntry = new ArrayList<>(member.getValue().size());
                for (List<LootModifier> entryModifiers : member.getValue()) {
                    perEntry.add(List.copyOf(entryModifiers));
                }
                modifierCopy.put(member.getKey(), List.copyOf(perEntry));
            }
            modifiers = Collections.unmodifiableMap(modifierCopy);
            problems = List.copyOf(problems);
            if (filesRead < 0) throw new IllegalArgumentException("filesRead must be non-negative");
        }

        /** A report whose entries declare no modifiers, e.g. an empty or rejected directory. */
        public LoadResult(List<LootPool> pools, Map<String, List<CountRange>> counts,
                          List<AuthoringProblem> problems, int filesRead, boolean missingDirectory) {
            this(pools, counts, Map.of(), problems, filesRead, missingDirectory);
        }

        public boolean isClean() {
            return problems.isEmpty();
        }

        /** Count ranges of one loaded pool, aligned with its entries; empty for an unknown pool id. */
        public List<CountRange> counts(String poolId) {
            List<CountRange> ranges = counts.get(poolId);
            return ranges == null ? List.of() : ranges;
        }

        /** Per-entry modifier lists of one loaded pool; empty for an unknown pool id. */
        public List<List<LootModifier>> modifiers(String poolId) {
            List<List<LootModifier>> perEntry = modifiers.get(poolId);
            return perEntry == null ? List.of() : perEntry;
        }
    }

    /**
     * Loads regular {@code *.json} files anywhere under the directory (bounded recursion, no symlink
     * following), sorted by POSIX relative path. Sub-directories are organisational only: a pool id always
     * comes from the file body, and {@code tags.json} is reserved at the loot root only.
     */
    public static LoadResult load(Path directory) {
        if (directory == null) throw new NullPointerException("directory");
        Path root = directory.toAbsolutePath().normalize();
        if (!Files.exists(root, LinkOption.NOFOLLOW_LINKS)) {
            return new LoadResult(List.of(), Map.of(), List.of(new AuthoringProblem(root.toString(), "$", 1, 1,
                    "LOOT_DIRECTORY_MISSING",
                    "loot directory does not exist; create it and add one .json file per pool")), 0, true);
        }
        if (!Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) {
            return failed(root, "NOT_A_DIRECTORY", "loot authoring path exists but is not a directory");
        }
        List<Path> candidates = new ArrayList<>();
        try (Stream<Path> entries = Files.walk(root, MAX_DEPTH)) {
            entries.filter(path -> Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
                    .filter(path -> path.getFileName().toString().endsWith(EXTENSION))
                    .filter(path -> !(root.equals(path.getParent())
                            && path.getFileName().toString().equals(TAGS_FILE)))
                    .forEach(candidates::add);
        } catch (IOException | UncheckedIOException error) {
            return failed(root, "IO_ERROR", "cannot list loot directory: " + reason(error));
        }
        candidates.sort((left, right) -> relativeKey(root, left).compareTo(relativeKey(root, right)));
        if (candidates.size() > MAX_FILES) {
            return failed(root, "TOO_MANY_FILES",
                    "found " + candidates.size() + " loot files; limit is " + MAX_FILES);
        }
        if (candidates.isEmpty()) {
            return new LoadResult(List.of(), Map.of(), List.of(new AuthoringProblem(root.toString(), "$", 1, 1,
                    "LOOT_DIRECTORY_EMPTY",
                    "loot directory contains no .json pool files; an empty catalogue is not published")), 0, false);
        }

        List<LootPool> pools = new ArrayList<>();
        Map<String, List<CountRange>> counts = new LinkedHashMap<>();
        Map<String, List<List<LootModifier>>> modifiers = new LinkedHashMap<>();
        Map<String, int[]> origins = new HashMap<>();
        List<String> owners = new ArrayList<>();
        List<AuthoringProblem> problems = new ArrayList<>();
        Map<String, String> firstOwner = new HashMap<>();
        long totalBytes = 0;

        /* tags.json is read first: every pool file in this directory may reference it. The reserved name
           is not counted in filesRead, which stays "how many pool files were inspected". */
        Map<String, List<String>> tags = Map.of();
        // When tags.json itself is rejected its declarations are untrusted: the file problem is the
        // diagnostic and every reference is skipped silently instead of adding UNKNOWN_TAG noise.
        boolean reportUnknownTags = true;
        Path tagsFile = root.resolve(TAGS_FILE);
        if (Files.isRegularFile(tagsFile, LinkOption.NOFOLLOW_LINKS)) {
            byte[] tagBytes = readFile(tagsFile, TAGS_FILE, MAX_FILE_BYTES, problems);
            if (tagBytes != null) {
                totalBytes += tagBytes.length;
                String tagsJson = decode(tagBytes, TAGS_FILE, problems);
                if (tagsJson != null) {
                    LootTags.Result tagsResult = LootTags.parse(TAGS_FILE, tagsJson);
                    problems.addAll(tagsResult.problems());
                    tags = tagsResult.tags();
                    reportUnknownTags = tagsResult.isClean();
                }
            }
        }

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
            byte[] bytes = readFile(candidate, name, MAX_FILE_BYTES, problems);
            if (bytes == null) continue;
            String json = decode(bytes, name, problems);
            if (json == null) continue;
            LootPoolParser.ParseResult parsed = LootPoolParser.parse(name, json);
            problems.addAll(parsed.problems());
            LootPoolParser.PoolDraft draft = parsed.draft().orElse(null);
            if (draft == null) continue;
            String owner = firstOwner.putIfAbsent(draft.id(), name);
            if (owner != null) {
                problems.add(new AuthoringProblem(name, "$.id", 1, 1, "DUPLICATE_POOL",
                        "pool " + draft.id() + " is already declared in " + owner));
                continue;
            }
            Expanded expanded = expand(name, draft, tags, reportUnknownTags, problems);
            pools.add(expanded.pool());
            counts.put(draft.id(), expanded.counts());
            modifiers.put(draft.id(), expanded.modifiers());
            origins.put(draft.id(), expanded.origins());
            owners.add(name);
        }
        problems.addAll(danglingReferences(pools, owners, origins));
        return new LoadResult(pools, counts, modifiers, problems, filesRead, false);
    }

    /* One pool after tag expansion: the compiled-shape pool, its aligned counts and modifiers and, per
       emitted entry, the authoring index it came from (so later diagnostics can still point at the
       handwritten entry). */
    private record Expanded(LootPool pool, List<CountRange> counts, List<List<LootModifier>> modifiers,
                            int[] origins) {}

    private static Expanded expand(String file, LootPoolParser.PoolDraft draft, Map<String, List<String>> tags,
            boolean reportUnknownTags, List<AuthoringProblem> problems) {
        List<LootEntry> entries = new ArrayList<>();
        List<CountRange> counts = new ArrayList<>();
        List<List<LootModifier>> entryModifiers = new ArrayList<>();
        List<Integer> origins = new ArrayList<>();
        List<LootPoolParser.EntryDraft> drafts = draft.entries();
        for (int index = 0; index < drafts.size(); index++) {
            LootPoolParser.EntryDraft entry = drafts.get(index);
            if (entry instanceof LootPoolParser.EntryDraft.Item item) {
                entries.add(new LootEntry.ItemEntry(item.itemId(), item.weight()));
                counts.add(item.count());
                entryModifiers.add(item.modifiers());
                origins.add(index);
            } else if (entry instanceof LootPoolParser.EntryDraft.Pool reference) {
                entries.add(new LootEntry.PoolReference(reference.poolId(), reference.weight()));
                counts.add(reference.count());
                entryModifiers.add(List.of());
                origins.add(index);
            } else {
                LootPoolParser.EntryDraft.Tag tag = (LootPoolParser.EntryDraft.Tag) entry;
                List<String> items = tags.get(tag.tagId());
                if (items == null) {
                    if (reportUnknownTags) {
                        problems.add(new AuthoringProblem(file, "$.entries[" + index + "].tag", 1, 1, "UNKNOWN_TAG",
                                "tag #" + tag.tagId() + " is not declared in " + TAGS_FILE
                                        + "; declare it there or use concrete item ids"));
                    }
                    continue;
                }
                for (String itemId : items) {
                    entries.add(new LootEntry.ItemEntry(itemId, tag.weight()));
                    counts.add(tag.count());
                    entryModifiers.add(tag.modifiers());
                    origins.add(index);
                }
            }
        }
        if (entries.size() > LootPoolParser.MAX_ENTRIES) {
            problems.add(new AuthoringProblem(file, "$.entries", 1, 1, "TOO_MANY_ENTRIES",
                    "expanded entry count " + entries.size() + " exceeds " + LootPoolParser.MAX_ENTRIES
                            + "; tags are spliced in place, so each tag item counts as one entry"));
        }
        return new Expanded(new LootPool(draft.id(), List.copyOf(entries)), List.copyOf(counts),
                List.copyOf(entryModifiers), origins.stream().mapToInt(Integer::intValue).toArray());
    }

    private static byte[] readFile(Path file, String name, int limit, List<AuthoringProblem> problems) {
        try {
            byte[] bytes = Files.readAllBytes(file);
            if (bytes.length > limit) {
                problems.add(new AuthoringProblem(name, "$", 1, 1, "FILE_TOO_LARGE",
                        "file is " + bytes.length + " bytes; limit is " + limit));
                return null;
            }
            return bytes;
        } catch (IOException | OutOfMemoryError error) {
            problems.add(new AuthoringProblem(name, "$", 1, 1, "IO_ERROR", "cannot read file: " + reason(error)));
            return null;
        }
    }

    private static String decode(byte[] bytes, String name, List<AuthoringProblem> problems) {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException invalid) {
            problems.add(new AuthoringProblem(name, "$", 1, 1, "INVALID_UTF8",
                    "file is not valid UTF-8; save it as UTF-8 without malformed byte sequences"));
            return null;
        }
    }

    /* Reported after every file so the aggregated report stays deterministic: file order first, references last. */
    private static List<AuthoringProblem> danglingReferences(List<LootPool> pools, List<String> owners,
            Map<String, int[]> origins) {
        Set<String> declared = new HashSet<>();
        for (LootPool pool : pools) declared.add(pool.id());
        List<AuthoringProblem> problems = new ArrayList<>();
        for (int poolIndex = 0; poolIndex < pools.size(); poolIndex++) {
            LootPool pool = pools.get(poolIndex);
            int[] origin = origins.getOrDefault(pool.id(), new int[0]);
            List<LootEntry> entries = pool.entries();
            for (int entryIndex = 0; entryIndex < entries.size(); entryIndex++) {
                if (entries.get(entryIndex) instanceof LootEntry.PoolReference reference
                        && !declared.contains(reference.poolId())) {
                    int authoringIndex = entryIndex < origin.length ? origin[entryIndex] : entryIndex;
                    problems.add(new AuthoringProblem(owners.get(poolIndex),
                            "$.entries[" + authoringIndex + "].pool", 1, 1, "DANGLING_POOL_REFERENCE",
                            "pool " + pool.id() + " references unknown pool " + reference.poolId()
                                    + "; no loot file in this directory declares it"));
                }
            }
        }
        return problems;
    }

    private static String relativeKey(Path root, Path file) {
        return root.relativize(file).toString().replace('\\', '/');
    }

    private static LoadResult failed(Path root, String code, String message) {
        return new LoadResult(List.of(), Map.of(), List.of(new AuthoringProblem(root.toString(), "$", 1, 1, code,
                message)), 0, false);
    }

    private static String reason(Throwable error) {
        String message = error.getMessage();
        return message == null || message.isBlank() ? error.getClass().getSimpleName() : message;
    }
}
