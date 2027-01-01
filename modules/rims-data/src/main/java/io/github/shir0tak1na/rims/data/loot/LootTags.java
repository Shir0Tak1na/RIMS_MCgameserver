package io.github.shir0tak1na.rims.data.loot;

import io.github.shir0tak1na.rims.data.item.AuthoringProblem;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Strict reader for the optional {@code tags.json} that accompanies a loot directory.
 *
 * <p>The file is not a pool and must never be loaded as one; it only declares named item groups that
 * schema-v2 pool entries can splice in with {@code "tag": "#rims:pubb/swords"}. Grammar:
 *
 * <pre>{
 *   "schemaVersion": 1,
 *   "tags": { "rims:pubb/swords": ["minecraft:iron_sword", "rims:interference_blade"] }
 * }</pre>
 *
 * <p>Every tag id is a namespaced id, every value array is non-empty, holds at most
 * {@link #MAX_ITEMS_PER_TAG} unique namespaced item ids, and the whole document is rejected when a
 * problem exists: a half-expanded pool is never published. Diagnostics use the codes
 * {@code INVALID_TAGS_FILE} (document shape or item grammar), {@code INVALID_TAG_ID}, {@code EMPTY_TAG}
 * and {@code DUPLICATE_TAG_ITEM}; a pool that references a tag this file does not declare is reported
 * by {@link LootPackLoader} as {@code UNKNOWN_TAG}.
 */
public final class LootTags {
    /** Maximum items in one tag, inclusive. */
    public static final int MAX_ITEMS_PER_TAG = 256;
    /** Reserved file name inside a loot directory; never treated as a pool. */
    public static final String FILE_NAME = "tags.json";
    /** Only schema version understood by this reader. */
    public static final int SCHEMA_VERSION = 1;
    private static final Set<String> FIELDS = Set.of("schemaVersion", "tags");

    private LootTags() {}

    /** Declared tags plus every diagnostic found in the document; tags is empty when the file is rejected. */
    public record Result(Map<String, List<String>> tags, List<AuthoringProblem> problems) {
        public Result {
            LinkedHashMap<String, List<String>> copy = new LinkedHashMap<>();
            for (Map.Entry<String, List<String>> member : tags.entrySet()) {
                copy.put(member.getKey(), List.copyOf(member.getValue()));
            }
            tags = Collections.unmodifiableMap(copy);
            problems = List.copyOf(problems);
        }

        public boolean isClean() {
            return problems.isEmpty();
        }

        /** Items of one declared tag, or an empty list when the tag is unknown. */
        public List<String> items(String tagId) {
            List<String> items = tags.get(tagId);
            return items == null ? List.of() : items;
        }

        /** The empty declaration used when the loot directory has no {@code tags.json}. */
        public static Result empty() {
            return new Result(Map.of(), List.of());
        }
    }

    /** Parses one UTF-16 Java string that was already decoded from strict UTF-8. Never reads files. */
    public static Result parse(String file, String json) {
        if (file == null || file.isBlank()) throw new IllegalArgumentException("file label is required");
        if (json == null) throw new NullPointerException("json");
        LootPoolParser.JsonValue root;
        try {
            root = new LootPoolParser.JsonReader(json).readDocument();
        } catch (LootPoolParser.SyntaxError error) {
            return rejected(new AuthoringProblem(file, "$", error.line, error.column, "INVALID_TAGS_FILE",
                    "invalid JSON: " + error.getMessage()));
        }
        if (!(root instanceof LootPoolParser.JObject object)) {
            return rejected(problem(file, "$", root,
                    "document root must be a JSON object with schemaVersion and tags"));
        }
        List<AuthoringProblem> problems = new ArrayList<>();
        for (Map.Entry<String, LootPoolParser.JsonValue> member : object.fields().entrySet()) {
            if (!FIELDS.contains(member.getKey())) {
                problems.add(problem(file, "$." + member.getKey(), member.getValue(),
                        "unknown field; allowed fields are " + new TreeSet<>(FIELDS)));
            }
        }
        for (String required : List.of("schemaVersion", "tags")) {
            if (!object.fields().containsKey(required)) {
                problems.add(new AuthoringProblem(file, "$." + required, object.line(), object.column(),
                        "INVALID_TAGS_FILE", "required field is missing"));
            }
        }
        LootPoolParser.JsonValue schemaValue = object.fields().get("schemaVersion");
        if (schemaValue != null) {
            Long version = LootPoolParser.integral(schemaValue);
            if (version == null || version != SCHEMA_VERSION) {
                problems.add(problem(file, "$.schemaVersion", schemaValue,
                        "schemaVersion must be the integer " + SCHEMA_VERSION));
            }
        }
        Map<String, List<String>> tags = new LinkedHashMap<>();
        LootPoolParser.JsonValue tagsValue = object.fields().get("tags");
        if (tagsValue != null) {
            if (!(tagsValue instanceof LootPoolParser.JObject declarations)) {
                problems.add(problem(file, "$.tags", tagsValue,
                        "tags must be an object mapping tag ids to arrays of item ids"));
            } else {
                for (Map.Entry<String, LootPoolParser.JsonValue> member : declarations.fields().entrySet()) {
                    String tagId = member.getKey();
                    String path = "$.tags." + tagId;
                    if (!LootPoolParser.namespacedId(tagId)) {
                        problems.add(new AuthoringProblem(file, path, declarations.line(), declarations.column(),
                                "INVALID_TAG_ID",
                                "tag id must be lowercase namespace:path, e.g. rims:pubb/swords"));
                        continue;
                    }
                    if (!(member.getValue() instanceof LootPoolParser.JArray items)) {
                        problems.add(problem(file, path, member.getValue(),
                                "tag value must be an array of item ids"));
                        continue;
                    }
                    if (items.items().isEmpty()) {
                        problems.add(problem(file, "EMPTY_TAG", path, items, "tag must declare at least one item id"));
                        continue;
                    }
                    if (items.items().size() > MAX_ITEMS_PER_TAG) {
                        problems.add(problem(file, path, items,
                                "tag declares " + items.items().size() + " items; limit is " + MAX_ITEMS_PER_TAG));
                        continue;
                    }
                    Set<String> seen = new LinkedHashSet<>();
                    List<String> resolved = new ArrayList<>(items.items().size());
                    for (LootPoolParser.JsonValue entry : items.items()) {
                        String itemId = entry instanceof LootPoolParser.JString text
                                && LootPoolParser.namespacedId(text.value()) ? text.value() : null;
                        if (itemId == null) {
                            problems.add(problem(file, path, entry,
                                    "tag item must be a lowercase namespaced item id"));
                            continue;
                        }
                        if (!seen.add(itemId)) {
                            problems.add(problem(file, "DUPLICATE_TAG_ITEM", path, entry,
                                    "duplicate tag item " + itemId));
                            continue;
                        }
                        resolved.add(itemId);
                    }
                    tags.put(tagId, List.copyOf(resolved));
                }
            }
        }
        if (!problems.isEmpty()) return new Result(Map.of(), problems);
        return new Result(tags, List.of());
    }

    private static Result rejected(AuthoringProblem problem) {
        return new Result(Map.of(), List.of(problem));
    }

    private static AuthoringProblem problem(String file, String path, LootPoolParser.JsonValue at,
            String message) {
        return problem(file, "INVALID_TAGS_FILE", path, at, message);
    }

    private static AuthoringProblem problem(String file, String code, String path, LootPoolParser.JsonValue at,
            String message) {
        return new AuthoringProblem(file, path, at.line(), at.column(), code, message);
    }
}
