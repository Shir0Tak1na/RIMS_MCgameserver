package io.github.shir0tak1na.rims.data.loot;

import io.github.shir0tak1na.rims.api.loot.CountRange;
import io.github.shir0tak1na.rims.api.runtime.LootCatalog;
import io.github.shir0tak1na.rims.api.runtime.LootEntry;
import io.github.shir0tak1na.rims.api.runtime.LootPool;
import io.github.shir0tak1na.rims.data.item.AuthoringProblem;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Strict, dependency-free parser for one handwritten loot pool file (authoring schemas 1 and 2).
 *
 * <p>Syntax errors stop at the first problem; semantic checks collect every problem in that document.
 * One file declares exactly one pool, so the file itself is the unit of atomicity: a document with any
 * problem never yields a draft. Cross-file concerns (duplicate ids, tag expansion, dangling references
 * and the frozen {@link LootCatalog} graph rules) belong to {@link LootPackLoader} and
 * {@code LootCatalog.compile} and are deliberately not checked here.
 *
 * <p>Schema 1 is the weighted-pool format: every entry declares one of {@code item}/{@code pool} and a
 * mandatory {@code weight}. Schema 2 adds category-independent structure that was agreed for v2:
 * file-level {@code defaults} (weight and count), per-entry {@code count}, {@code tag} expansion
 * requests, a plain item-id string shorthand, and the optional {@code tier}/{@code category} pair.
 * Schema-1 documents that mention any of those fields are rejected with a message that asks for
 * schemaVersion 2 instead of being silently reinterpreted.
 *
 * <p>Tags are not resolved here because one file cannot know what {@code tags.json} declares; the
 * parser keeps {@link EntryDraft.Tag} in place and the loader expands it in entry order.
 */
public final class LootPoolParser {
    /** Oldest authoring schema accepted by this parser: weighted pools without counts or tags. */
    public static final int AUTHORING_SCHEMA_V1 = 1;
    /** Newest authoring schema accepted by this parser: defaults, counts and tags. */
    public static final int AUTHORING_SCHEMA_V2 = 2;
    /** Highest authoring schema accepted by this parser. */
    public static final int AUTHORING_SCHEMA = AUTHORING_SCHEMA_V2;
    /** Maximum entries in one pool, shared with the frozen catalog contract. */
    public static final int MAX_ENTRIES = LootCatalog.MAX_ENTRIES_PER_POOL;
    private static final int MAX_NESTING = 16;
    private static final int MAX_ID_LENGTH = 256;
    private static final char TAG_MARKER = '#';
    private static final Pattern NAMESPACED_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final Set<String> POOL_FIELDS_V1 = Set.of("schemaVersion", "id", "entries");
    private static final Set<String> POOL_FIELDS_V2 =
            Set.of("schemaVersion", "id", "entries", "defaults", "tier", "category");
    private static final List<String> V2_POOL_FIELDS = List.of("defaults", "tier", "category");
    private static final Set<String> ENTRY_FIELDS_V1 = Set.of("item", "pool", "weight");
    private static final Set<String> ENTRY_FIELDS_V2 = Set.of("item", "tag", "pool", "weight", "count");
    private static final List<String> V2_ENTRY_FIELDS = List.of("tag", "count");
    private static final Set<String> DEFAULTS_FIELDS = Set.of("weight", "count");

    private LootPoolParser() {}

    /** One authored entry before tag expansion; {@code count} is the already-resolved stack range. */
    public sealed interface EntryDraft permits EntryDraft.Item, EntryDraft.Tag, EntryDraft.Pool {
        /** Resolved weight: entry value, else file defaults, else 1. */
        int weight();

        /** Resolved stack-size range: entry value, else file defaults, else {@code [1,1]}. */
        CountRange count();

        /** Leaf that names a concrete item id. */
        record Item(String itemId, int weight, CountRange count) implements EntryDraft {}

        /** Request to splice every item of a declared tag in place, keeping weight and count. */
        record Tag(String tagId, int weight, CountRange count) implements EntryDraft {}

        /** Weighted reference to another pool declared in the same loot directory. */
        record Pool(String poolId, int weight, CountRange count) implements EntryDraft {}
    }

    /**
     * One parsed pool plus its authoring metadata. Entries keep declaration order; the optional
     * {@code tier}/{@code category} are the validated words, or null when the file omits them.
     */
    public record PoolDraft(String id, String tier, String category, List<EntryDraft> entries) {
        public PoolDraft {
            Objects.requireNonNull(id, "id");
            entries = List.copyOf(entries);
        }
    }

    /** Parsed draft plus every diagnostic found in the document. A draft is offered only when problems is empty. */
    public record ParseResult(Optional<PoolDraft> draft, List<AuthoringProblem> problems) {
        public ParseResult {
            draft = Optional.ofNullable(draft).orElse(Optional.empty());
            problems = List.copyOf(problems);
        }

        public boolean valid() {
            return draft.isPresent() && problems.isEmpty();
        }

        /**
         * Compact view of a draft that needs no tag expansion, for callers that only see weighted pools.
         * Returns empty when no draft exists or when the draft still contains tag entries, because only
         * the directory loader can splice those into concrete items.
         */
        public Optional<LootPool> pool() {
            PoolDraft present = draft.orElse(null);
            if (present == null) return Optional.empty();
            List<LootEntry> resolved = new ArrayList<>(present.entries().size());
            for (EntryDraft entry : present.entries()) {
                if (entry instanceof EntryDraft.Item item) {
                    resolved.add(new LootEntry.ItemEntry(item.itemId(), item.weight()));
                } else if (entry instanceof EntryDraft.Pool reference) {
                    resolved.add(new LootEntry.PoolReference(reference.poolId(), reference.weight()));
                } else {
                    return Optional.empty();
                }
            }
            return Optional.of(new LootPool(present.id(), List.copyOf(resolved)));
        }
    }

    /** Parses one UTF-16 Java string that was already decoded from strict UTF-8. Never reads files. */
    public static ParseResult parse(String file, String json) {
        if (file == null || file.isBlank()) throw new IllegalArgumentException("file label is required");
        if (json == null) throw new NullPointerException("json");
        JsonValue root;
        try {
            root = new JsonReader(json).readDocument();
        } catch (SyntaxError error) {
            return new ParseResult(Optional.empty(),
                    List.of(new AuthoringProblem(file, "$", error.line, error.column, error.code, error.getMessage())));
        }
        if (!(root instanceof JObject object)) {
            return invalid(file, problem(file, "INVALID_POOL_FILE", "$", root,
                    "document root must be a JSON object with schemaVersion, id and entries"));
        }
        List<AuthoringProblem> problems = new ArrayList<>();
        int schema = schemaVersion(file, object, problems);
        boolean schema1 = schema == AUTHORING_SCHEMA_V1;
        Set<String> poolFields = schema1 ? POOL_FIELDS_V1 : POOL_FIELDS_V2;
        for (Map.Entry<String, JsonValue> member : object.fields().entrySet()) {
            if (poolFields.contains(member.getKey())) continue;
            // A schema-1 document that mentions a v2 field gets exactly one message: "needs schemaVersion 2".
            if (schema1 && V2_POOL_FIELDS.contains(member.getKey())) continue;
            problems.add(problem(file, "INVALID_POOL_FILE", "$." + member.getKey(), member.getValue(),
                    "unknown field; allowed fields are " + new TreeSet<>(poolFields)));
        }
        for (String required : List.of("schemaVersion", "id", "entries")) {
            if (!object.fields().containsKey(required)) {
                problems.add(new AuthoringProblem(file, "$." + required, object.line(), object.column(),
                        "MISSING_FIELD", "required field is missing"));
            }
        }
        if (schema1) {
            for (String field : V2_POOL_FIELDS) {
                JsonValue value = object.fields().get(field);
                if (value != null) {
                    problems.add(problem(file, "INVALID_POOL_FILE", "$." + field, value,
                            "field requires schemaVersion 2; this document declares schemaVersion 1"));
                }
            }
        }

        String id = null;
        JsonValue idValue = object.fields().get("id");
        if (idValue != null) {
            if (idValue instanceof JString text && namespacedId(text.value())) id = text.value();
            if (id == null) {
                problems.add(problem(file, "INVALID_POOL_ID", "$.id", idValue,
                        "id must be lowercase namespace:path, e.g. rims:pubb/rare/weapon, at most " + MAX_ID_LENGTH
                                + " characters"));
            }
        }

        Integer defaultWeight = null;
        CountRange defaultCount = null;
        JsonValue defaultsValue = object.fields().get("defaults");
        if (defaultsValue != null && !schema1) {
            if (!(defaultsValue instanceof JObject defaults)) {
                problems.add(problem(file, "INVALID_POOL_FILE", "$.defaults", defaultsValue,
                        "defaults must be an object with an optional weight and count"));
            } else {
                for (Map.Entry<String, JsonValue> member : defaults.fields().entrySet()) {
                    if (!DEFAULTS_FIELDS.contains(member.getKey())) {
                        problems.add(problem(file, "INVALID_POOL_FILE", "$.defaults." + member.getKey(),
                                member.getValue(), "unknown field; allowed fields are "
                                        + new TreeSet<>(DEFAULTS_FIELDS)));
                    }
                }
                JsonValue weightValue = defaults.fields().get("weight");
                if (weightValue != null) {
                    defaultWeight = weight(weightValue);
                    if (defaultWeight == null) {
                        problems.add(problem(file, "INVALID_WEIGHT", "$.defaults.weight", weightValue,
                                weightMessage()));
                    }
                }
                JsonValue countValue = defaults.fields().get("count");
                if (countValue != null) {
                    defaultCount = count(countValue);
                    if (defaultCount == null) {
                        problems.add(problem(file, "INVALID_COUNT", "$.defaults.count", countValue, countMessage()));
                    }
                }
            }
        }

        String tier = null;
        String category = null;
        JsonValue tierValue = object.fields().get("tier");
        JsonValue categoryValue = object.fields().get("category");
        if (!schema1 && tierValue != null) {
            if (tierValue instanceof JString text && LootTier.from(text.value()).isPresent()) tier = text.value();
            if (tier == null) {
                problems.add(problem(file, "INVALID_TIER", "$.tier", tierValue,
                        "tier must be one of " + LootTier.ids()));
            }
        }
        if (!schema1 && categoryValue != null) {
            if (categoryValue instanceof JString text && LootCategory.from(text.value()).isPresent()) {
                category = text.value();
            }
            if (category == null) {
                problems.add(problem(file, "INVALID_CATEGORY", "$.category", categoryValue,
                        "category must be one of " + LootCategory.ids()));
            }
        }
        if (!schema1 && categoryValue != null && tierValue == null) {
            problems.add(new AuthoringProblem(file, "$", object.line(), object.column(), "INVALID_POOL_FILE",
                    "category requires tier; declare both for a category pool, or tier alone for a tier pool"));
        } else if (!schema1 && tier != null && id != null && (categoryValue == null || category != null)) {
            boolean matches = category != null ? tierPathMatches(id, tier, category) : tierIdMatches(id, tier);
            if (!matches) {
                problems.add(new AuthoringProblem(file, "$.id", object.line(), object.column(), "TIER_ID_MISMATCH",
                        "id must read <namespace>/" + tier + (category != null ? "/" + category : "")
                                + " when tier" + (category != null ? "/category are" : " is") + " declared, got " + id));
            }
        }

        List<EntryDraft> entries = new ArrayList<>();
        JsonValue entriesValue = object.fields().get("entries");
        if (entriesValue != null) {
            if (!(entriesValue instanceof JArray array)) {
                problems.add(problem(file, "INVALID_POOL_FILE", "$.entries", entriesValue,
                        "entries must be an array of entries"));
            } else if (array.items().isEmpty()) {
                problems.add(problem(file, "EMPTY_POOL", "$.entries", entriesValue,
                        "entries must declare at least one item, tag or pool reference"));
            } else if (array.items().size() > MAX_ENTRIES) {
                problems.add(problem(file, "TOO_MANY_ENTRIES", "$.entries", entriesValue,
                        "entry count " + array.items().size() + " exceeds " + MAX_ENTRIES));
            } else {
                for (int index = 0; index < array.items().size(); index++) {
                    EntryDraft entry = parseEntry(file, "$.entries[" + index + "]", array.items().get(index),
                            schema, defaultWeight, defaultCount, problems);
                    if (entry != null) entries.add(entry);
                }
            }
        }

        if (!problems.isEmpty()) return new ParseResult(Optional.empty(), problems);
        try {
            return new ParseResult(Optional.of(new PoolDraft(id, tier, category, List.copyOf(entries))), List.of());
        } catch (RuntimeException unexpected) {
            return invalid(file, new AuthoringProblem(file, "$", object.line(), object.column(), "INVALID_POOL_FILE",
                    "pool could not be built: " + String.valueOf(unexpected.getMessage())));
        }
    }

    /* Schema selection is a document-level decision: a wrong version is reported once, then the rest of the
       document is checked with the newest grammar so the operator does not get cascading "needs v2" noise. */
    private static int schemaVersion(String file, JObject object, List<AuthoringProblem> problems) {
        JsonValue value = object.fields().get("schemaVersion");
        if (value == null) return AUTHORING_SCHEMA_V2;
        Long parsed = integral(value);
        if (parsed != null && parsed == AUTHORING_SCHEMA_V1) return AUTHORING_SCHEMA_V1;
        if (parsed == null || parsed != AUTHORING_SCHEMA_V2) {
            problems.add(problem(file, "INVALID_SCHEMA_VERSION", "$.schemaVersion", value,
                    "schemaVersion must be the integer 1 or 2"));
        }
        return AUTHORING_SCHEMA_V2;
    }

    private static EntryDraft parseEntry(String file, String path, JsonValue value, int schema,
            Integer defaultWeight, CountRange defaultCount, List<AuthoringProblem> problems) {
        boolean schema1 = schema == AUTHORING_SCHEMA_V1;
        if (value instanceof JString shorthand) {
            if (schema1) {
                problems.add(problem(file, "INVALID_POOL_FILE", path, shorthand,
                        "string entries require schemaVersion 2; this document declares schemaVersion 1"));
                return null;
            }
            if (!namespacedId(shorthand.value())) {
                problems.add(problem(file, "INVALID_ITEM_ID", path, shorthand,
                        "string entry must be a lowercase namespaced item id such as rims:pubb/emt_launcher"));
                return null;
            }
            return new EntryDraft.Item(shorthand.value(), defaultWeight == null ? 1 : defaultWeight,
                    defaultCount == null ? CountRange.exact(1) : defaultCount);
        }
        if (!(value instanceof JObject entry)) {
            problems.add(problem(file, "INVALID_POOL_FILE", path, value,
                    "entry must be an item id string or an object with exactly one of item, tag or pool"));
            return null;
        }
        Set<String> entryFields = schema1 ? ENTRY_FIELDS_V1 : ENTRY_FIELDS_V2;
        for (Map.Entry<String, JsonValue> member : entry.fields().entrySet()) {
            if (entryFields.contains(member.getKey())) continue;
            if (schema1 && V2_ENTRY_FIELDS.contains(member.getKey())) continue;
            problems.add(problem(file, "INVALID_POOL_FILE", path + "." + member.getKey(), member.getValue(),
                    "unknown field; allowed fields are " + new TreeSet<>(entryFields)));
        }
        if (schema1) {
            for (String field : V2_ENTRY_FIELDS) {
                JsonValue extra = entry.fields().get(field);
                if (extra != null) {
                    problems.add(problem(file, "INVALID_POOL_FILE", path + "." + field, extra,
                            "field requires schemaVersion 2; this document declares schemaVersion 1"));
                }
            }
        }
        JsonValue itemValue = entry.fields().get("item");
        JsonValue tagValue = entry.fields().get("tag");
        JsonValue poolValue = entry.fields().get("pool");
        int bindings = (itemValue == null ? 0 : 1) + (tagValue == null ? 0 : 1) + (poolValue == null ? 0 : 1);
        boolean rejected = false;
        if (bindings != 1) {
            problems.add(problem(file, "INVALID_ENTRY_BINDING", path, entry, bindings == 0
                    ? "entry must declare exactly one of item, tag or pool"
                    : "entry must declare only one of item, tag or pool, not " + bindings));
            rejected = true;
        }
        Integer weight = null;
        JsonValue weightValue = entry.fields().get("weight");
        if (weightValue == null) {
            if (schema1) {
                problems.add(new AuthoringProblem(file, path + ".weight", entry.line(), entry.column(),
                        "MISSING_FIELD", "weight is required"));
                rejected = true;
            }
        } else {
            weight = weight(weightValue);
            if (weight == null) {
                problems.add(problem(file, "INVALID_WEIGHT", path + ".weight", weightValue, weightMessage()));
                rejected = true;
            }
        }
        CountRange count = null;
        JsonValue countValue = entry.fields().get("count");
        if (countValue != null && !schema1) {
            count = count(countValue);
            if (count == null) {
                problems.add(problem(file, "INVALID_COUNT", path + ".count", countValue, countMessage()));
                rejected = true;
            }
        }
        int resolvedWeight = weight == null ? (defaultWeight == null ? 1 : defaultWeight) : weight;
        CountRange resolvedCount = count != null ? count : (defaultCount == null ? CountRange.exact(1) : defaultCount);
        if (itemValue != null) {
            String itemId = itemValue instanceof JString text && namespacedId(text.value()) ? text.value() : null;
            if (itemId == null) {
                problems.add(problem(file, "INVALID_ITEM_ID", path + ".item", itemValue,
                        "item must be a lowercase namespaced item id such as rims:pubb/emt_launcher"));
                return null;
            }
            return rejected ? null : new EntryDraft.Item(itemId, resolvedWeight, resolvedCount);
        }
        if (tagValue != null) {
            String tagId = tagValue instanceof JString text ? tagId(text.value()) : null;
            if (tagId == null) {
                problems.add(problem(file, "INVALID_TAG_ID", path + ".tag", tagValue,
                        "tag must be written as #namespace:path, e.g. #rims:pubb/swords"));
                return null;
            }
            return rejected ? null : new EntryDraft.Tag(tagId, resolvedWeight, resolvedCount);
        }
        if (poolValue != null) {
            String poolId = poolValue instanceof JString text && namespacedId(text.value()) ? text.value() : null;
            if (poolId == null) {
                problems.add(problem(file, "INVALID_REFERENCE_ID", path + ".pool", poolValue,
                        "pool must be a lowercase namespaced pool id declared in another loot file"));
                return null;
            }
            return rejected ? null : new EntryDraft.Pool(poolId, resolvedWeight, resolvedCount);
        }
        return null;
    }

    private static ParseResult invalid(String file, AuthoringProblem problem) {
        return new ParseResult(Optional.empty(), List.of(problem));
    }

    private static AuthoringProblem problem(String file, String code, String path, JsonValue at, String message) {
        return new AuthoringProblem(file, path, at.line(), at.column(), code, message);
    }

    /** True when {@code value} is a lowercase {@code namespace:path} id; shared with the tags-file reader. */
    static boolean namespacedId(String value) {
        return value != null && !value.isEmpty() && value.length() <= MAX_ID_LENGTH
                && NAMESPACED_ID.matcher(value).matches();
    }

    /* Tiered ids read <namespace>/<tier>/<category>; the namespace prefix itself must be a namespaced id. */
    private static boolean tierIdMatches(String id, String tier) {
        String suffix = "/" + tier;
        if (!id.endsWith(suffix)) return false;
        return namespacedId(id.substring(0, id.length() - suffix.length()));
    }

    private static boolean tierPathMatches(String id, String tier, String category) {
        String suffix = "/" + tier + "/" + category;
        if (!id.endsWith(suffix)) return false;
        return namespacedId(id.substring(0, id.length() - suffix.length()));
    }

    /* A tag entry is written with a leading '#'; the declared tag id itself never carries it. */
    private static String tagId(String raw) {
        if (raw == null || raw.length() < 2 || raw.charAt(0) != TAG_MARKER) return null;
        String id = raw.substring(1);
        return namespacedId(id) ? id : null;
    }

    private static Integer weight(JsonValue value) {
        Long parsed = integral(value);
        if (parsed == null) return null;
        if (parsed < LootCatalog.MIN_WEIGHT || parsed > LootCatalog.MAX_WEIGHT) return null;
        return parsed.intValue();
    }

    private static String weightMessage() {
        return "weight must be an integer in " + LootCatalog.MIN_WEIGHT + ".." + LootCatalog.MAX_WEIGHT
                + "; fractions, exponents and quoted numbers are rejected";
    }

    private static String countMessage() {
        return "count must be an integer in " + CountRange.MIN_COUNT + ".." + CountRange.MAX_COUNT
                + " or [min,max] with min<=max, e.g. 1 or [16, 32]";
    }

    /* Count accepts both spellings: the integer n and the two-element array [min, max]. */
    private static CountRange count(JsonValue value) {
        if (value instanceof JNumber) {
            Long exact = integral(value);
            return exact == null ? null : range(exact, exact);
        }
        if (value instanceof JArray array && array.items().size() == 2) {
            Long min = integral(array.items().get(0));
            Long max = integral(array.items().get(1));
            if (min == null || max == null) return null;
            return range(min, max);
        }
        return null;
    }

    private static CountRange range(long min, long max) {
        if (min < CountRange.MIN_COUNT || min > CountRange.MAX_COUNT) return null;
        if (max < CountRange.MIN_COUNT || max > CountRange.MAX_COUNT) return null;
        if (min > max) return null;
        return new CountRange((int) min, (int) max);
    }

    /** Accepts only a plain JSON integer with no fraction or exponent; anything else is not a number here. */
    static Long integral(JsonValue value) {
        if (!(value instanceof JNumber number)) return null;
        String raw = number.raw();
        if (!raw.matches("-?(0|[1-9][0-9]*)")) return null;
        try {
            return Long.valueOf(raw);
        } catch (NumberFormatException tooLarge) {
            return null;
        }
    }

    private static boolean wellFormed(String value) {
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (Character.isHighSurrogate(ch)) {
                if (i + 1 >= value.length() || !Character.isLowSurrogate(value.charAt(i + 1))) return false;
                i++;
            } else if (Character.isLowSurrogate(ch)) {
                return false;
            }
        }
        return true;
    }
    sealed interface JsonValue permits JObject, JArray, JString, JNumber, JLiteral {
        int line();

        int column();
    }

    record JObject(Map<String, JsonValue> fields, int line, int column) implements JsonValue {}

    record JArray(List<JsonValue> items, int line, int column) implements JsonValue {}

    record JString(String value, int line, int column) implements JsonValue {}

    record JNumber(String raw, int line, int column) implements JsonValue {}

    /** {@code true}, {@code false} and {@code null}: values that are never valid at any position here. */
    record JLiteral(String raw, int line, int column) implements JsonValue {}

    static final class SyntaxError extends RuntimeException {
        final int line;
        final int column;
        final String code;

        SyntaxError(String code, int line, int column, String message) {
            super(message);
            this.code = code;
            this.line = line;
            this.column = column;
        }
    }

    static final class JsonReader {
        private final String input;
        private int position;
        private int line = 1;
        private int column = 1;

        JsonReader(String raw) {
            String text = raw.replace("\r\n", "\n").replace('\r', '\n');
            if (!text.isEmpty() && text.charAt(0) == '\ufeff') text = text.substring(1);
            this.input = text;
        }

        JsonValue readDocument() {
            skipWhitespace();
            if (atEnd()) fail("document is empty");
            JsonValue value = readValue(0);
            skipWhitespace();
            if (!atEnd()) fail("trailing content after the top-level value");
            return value;
        }

        private JsonValue readValue(int depth) {
            skipWhitespace();
            if (depth > MAX_NESTING) fail("JSON nesting exceeds " + MAX_NESTING);
            if (atEnd()) fail("unexpected end of input; expected a value");
            int l = line;
            int c = column;
            char ch = input.charAt(position);
            return switch (ch) {
                case '{' -> readObject(depth, l, c);
                case '[' -> readArray(depth, l, c);
                case '"' -> readString();
                case 't' -> { expectLiteral("true"); yield new JLiteral("true", l, c); }
                case 'f' -> { expectLiteral("false"); yield new JLiteral("false", l, c); }
                case 'n' -> { expectLiteral("null"); yield new JLiteral("null", l, c); }
                default -> {
                    if (ch == '-' || (ch >= '0' && ch <= '9')) yield readNumber(l, c);
                    fail("unexpected character '" + printable(ch) + "'; expected a JSON value");
                    yield null;
                }
            };
        }

        private JsonValue readObject(int depth, int l, int c) {
            advance();
            LinkedHashMap<String, JsonValue> fields = new LinkedHashMap<>();
            skipWhitespace();
            if (consume('}')) return new JObject(fields, l, c);
            while (true) {
                skipWhitespace();
                if (atEnd()) fail("unterminated object");
                if (peek() != '"') fail("expected a double-quoted object key");
                JString key = readString();
                skipWhitespace();
                if (!consume(':')) fail("expected ':' after object key");
                JsonValue value = readValue(depth + 1);
                if (fields.putIfAbsent(key.value(), value) != null) {
                    throw new SyntaxError("DUPLICATE_KEY", key.line(), key.column(),
                            "duplicate object key \"" + key.value() + "\"");
                }
                skipWhitespace();
                if (consume(',')) continue;
                if (consume('}')) break;
                fail("expected ',' or '}' in object");
            }
            return new JObject(fields, l, c);
        }

        private JsonValue readArray(int depth, int l, int c) {
            advance();
            List<JsonValue> items = new ArrayList<>();
            skipWhitespace();
            if (consume(']')) return new JArray(List.copyOf(items), l, c);
            while (true) {
                items.add(readValue(depth + 1));
                skipWhitespace();
                if (consume(',')) continue;
                if (consume(']')) break;
                fail("expected ',' or ']' in array");
            }
            return new JArray(List.copyOf(items), l, c);
        }

        private JString readString() {
            int l = line;
            int c = column;
            if (!consume('"')) fail("expected string");
            StringBuilder out = new StringBuilder();
            while (!atEnd()) {
                char ch = input.charAt(position);
                int charLine = line;
                int charColumn = column;
                advance();
                if (ch == '"') {
                    String value = out.toString();
                    if (!wellFormed(value)) {
                        throw new SyntaxError("INVALID_JSON", l, c, "string contains an unpaired UTF-16 surrogate");
                    }
                    return new JString(value, l, c);
                }
                if (ch < 0x20) {
                    throw new SyntaxError("INVALID_JSON", charLine, charColumn,
                            "raw control character in string; use an escape");
                }
                if (ch != '\\') {
                    out.append(ch);
                    continue;
                }
                if (atEnd()) fail("unterminated escape sequence");
                char escape = input.charAt(position);
                advance();
                switch (escape) {
                    case '"' -> out.append('"');
                    case '\\' -> out.append('\\');
                    case '/' -> out.append('/');
                    case 'b' -> out.append('\b');
                    case 'f' -> out.append('\f');
                    case 'n' -> out.append('\n');
                    case 'r' -> out.append('\r');
                    case 't' -> out.append('\t');
                    case 'u' -> {
                        if (position + 4 > input.length()) fail("\\u escape needs four hexadecimal digits");
                        int codeUnit = 0;
                        for (int i = 0; i < 4; i++) {
                            int digit = Character.digit(input.charAt(position), 16);
                            if (digit < 0) fail("\\u escape needs four hexadecimal digits");
                            codeUnit = codeUnit * 16 + digit;
                            advance();
                        }
                        out.append((char) codeUnit);
                    }
                    default -> fail("unsupported string escape");
                }
            }
            throw new SyntaxError("INVALID_JSON", l, c, "unterminated string");
        }

        private JsonValue readNumber(int l, int c) {
            int start = position;
            consume('-');
            if (atEnd()) fail("incomplete number");
            char ch = input.charAt(position);
            if (ch == '0') {
                advance();
            } else if (ch >= '1' && ch <= '9') {
                while (!atEnd() && isDigit(input.charAt(position))) advance();
            } else {
                fail("invalid number");
            }
            if (!atEnd() && input.charAt(position) == '.') {
                advance();
                if (atEnd() || !isDigit(input.charAt(position))) fail("number fraction needs at least one digit");
                while (!atEnd() && isDigit(input.charAt(position))) advance();
            }
            if (!atEnd() && (input.charAt(position) == 'e' || input.charAt(position) == 'E')) {
                advance();
                if (!atEnd() && (input.charAt(position) == '+' || input.charAt(position) == '-')) advance();
                if (atEnd() || !isDigit(input.charAt(position))) fail("number exponent needs at least one digit");
                while (!atEnd() && isDigit(input.charAt(position))) advance();
            }
            return new JNumber(input.substring(start, position), l, c);
        }

        private void expectLiteral(String literal) {
            if (!input.startsWith(literal, position)) fail("invalid literal; expected " + literal);
            for (int i = 0; i < literal.length(); i++) advance();
        }

        private void skipWhitespace() {
            while (!atEnd()) {
                char ch = input.charAt(position);
                if (ch == ' ' || ch == '\t' || ch == '\n' || ch == '\r') advance();
                else break;
            }
        }

        private boolean consume(char wanted) {
            if (!atEnd() && input.charAt(position) == wanted) {
                advance();
                return true;
            }
            return false;
        }

        private char peek() {
            return input.charAt(position);
        }

        private boolean atEnd() {
            return position >= input.length();
        }

        private void advance() {
            char ch = input.charAt(position++);
            if (ch == '\n') {
                line++;
                column = 1;
            } else {
                column++;
            }
        }

        private static boolean isDigit(char ch) {
            return ch >= '0' && ch <= '9';
        }

        private static String printable(char ch) {
            return ch < 0x20 || ch > 0x7e ? String.format("\\u%04x", (int) ch) : String.valueOf(ch);
        }

        private void fail(String message) {
            throw new SyntaxError("INVALID_JSON", line, column, message);
        }
    }
}