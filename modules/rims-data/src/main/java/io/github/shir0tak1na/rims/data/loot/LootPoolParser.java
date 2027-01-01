package io.github.shir0tak1na.rims.data.loot;

import io.github.shir0tak1na.rims.api.runtime.LootCatalog;
import io.github.shir0tak1na.rims.api.runtime.LootEntry;
import io.github.shir0tak1na.rims.api.runtime.LootPool;
import io.github.shir0tak1na.rims.data.item.AuthoringProblem;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Strict, dependency-free parser for one handwritten loot pool file (authoring schema 1).
 *
 * <p>Syntax errors stop at the first problem; semantic checks collect every problem in that
 * document. One file declares exactly one pool, so the file itself is the unit of atomicity: a
 * document with any problem never yields a pool. Cross-file concerns (duplicate ids, dangling
 * references and the frozen {@link LootCatalog} graph rules) belong to {@link LootPackLoader} and
 * {@code LootCatalog.compile} and are deliberately not checked here.
 */
public final class LootPoolParser {
    /** Authoring schema accepted by this parser. */
    public static final int AUTHORING_SCHEMA = 1;
    /** Maximum entries in one pool, shared with the frozen catalog contract. */
    public static final int MAX_ENTRIES = LootCatalog.MAX_ENTRIES_PER_POOL;
    private static final int MAX_NESTING = 16;
    private static final int MAX_ID_LENGTH = 256;
    private static final Pattern NAMESPACED_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final Set<String> POOL_FIELDS = Set.of("schemaVersion", "id", "entries");
    private static final Set<String> ENTRY_FIELDS = Set.of("item", "pool", "weight");

    private LootPoolParser() {}

    /** Parsed pool plus every diagnostic found in the document. A pool is offered only when problems is empty. */
    public record ParseResult(Optional<LootPool> pool, List<AuthoringProblem> problems) {
        public ParseResult {
            pool = Optional.ofNullable(pool).orElse(Optional.empty());
            problems = List.copyOf(problems);
        }

        public boolean valid() {
            return pool.isPresent() && problems.isEmpty();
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
        for (Map.Entry<String, JsonValue> member : object.fields().entrySet()) {
            if (!POOL_FIELDS.contains(member.getKey())) {
                problems.add(problem(file, "INVALID_POOL_FILE", "$." + member.getKey(), member.getValue(),
                        "unknown field; allowed fields are " + new TreeSet<>(POOL_FIELDS)));
            }
        }
        for (String required : List.of("schemaVersion", "id", "entries")) {
            if (!object.fields().containsKey(required)) {
                problems.add(new AuthoringProblem(file, "$." + required, object.line(), object.column(),
                        "MISSING_FIELD", "required field is missing"));
            }
        }

        JsonValue schemaValue = object.fields().get("schemaVersion");
        if (schemaValue != null) {
            Long version = integral(schemaValue);
            if (version == null || version != AUTHORING_SCHEMA) {
                problems.add(problem(file, "INVALID_SCHEMA_VERSION", "$.schemaVersion", schemaValue,
                        "schemaVersion must be the integer " + AUTHORING_SCHEMA));
            }
        }

        String id = null;
        JsonValue idValue = object.fields().get("id");
        if (idValue != null) {
            if (idValue instanceof JString text && namespacedId(text.value())) id = text.value();
            if (id == null) {
                problems.add(problem(file, "INVALID_POOL_ID", "$.id", idValue,
                        "id must be lowercase namespace:path, e.g. rims:pubb/weapon_roll, at most " + MAX_ID_LENGTH
                                + " characters"));
            }
        }

        List<LootEntry> entries = new ArrayList<>();
        JsonValue entriesValue = object.fields().get("entries");
        if (entriesValue != null) {
            if (!(entriesValue instanceof JArray array)) {
                problems.add(problem(file, "INVALID_POOL_FILE", "$.entries", entriesValue,
                        "entries must be an array of entry objects"));
            } else if (array.items().isEmpty()) {
                problems.add(problem(file, "EMPTY_POOL", "$.entries", entriesValue,
                        "entries must declare at least one item or pool reference"));
            } else if (array.items().size() > MAX_ENTRIES) {
                problems.add(problem(file, "TOO_MANY_ENTRIES", "$.entries", entriesValue,
                        "entry count " + array.items().size() + " exceeds " + MAX_ENTRIES));
            } else {
                for (int index = 0; index < array.items().size(); index++) {
                    LootEntry entry = parseEntry(file, "$.entries[" + index + "]", array.items().get(index), problems);
                    if (entry != null) entries.add(entry);
                }
            }
        }

        if (!problems.isEmpty()) return new ParseResult(Optional.empty(), problems);
        try {
            return new ParseResult(Optional.of(new LootPool(id, List.copyOf(entries))), List.of());
        } catch (RuntimeException unexpected) {
            return invalid(file, new AuthoringProblem(file, "$", object.line(), object.column(), "INVALID_POOL_FILE",
                    "pool could not be built: " + String.valueOf(unexpected.getMessage())));
        }
    }

    private static LootEntry parseEntry(String file, String path, JsonValue value, List<AuthoringProblem> problems) {
        if (!(value instanceof JObject entry)) {
            problems.add(problem(file, "INVALID_POOL_FILE", path, value,
                    "entry must be an object with exactly one of item or pool and an integer weight"));
            return null;
        }
        for (Map.Entry<String, JsonValue> member : entry.fields().entrySet()) {
            if (!ENTRY_FIELDS.contains(member.getKey())) {
                problems.add(problem(file, "INVALID_POOL_FILE", path + "." + member.getKey(), member.getValue(),
                        "unknown field; allowed fields are " + new TreeSet<>(ENTRY_FIELDS)));
            }
        }
        JsonValue itemValue = entry.fields().get("item");
        JsonValue poolValue = entry.fields().get("pool");
        boolean leaf = itemValue != null;
        boolean nested = poolValue != null;
        boolean rejected = false;
        if (leaf == nested) {
            problems.add(problem(file, "INVALID_ENTRY_BINDING", path, entry, leaf
                    ? "entry must declare only one of item or pool, not both"
                    : "entry must declare exactly one of item or pool"));
            rejected = true;
        }
        Integer weight = null;
        JsonValue weightValue = entry.fields().get("weight");
        if (weightValue == null) {
            problems.add(new AuthoringProblem(file, path + ".weight", entry.line(), entry.column(),
                    "MISSING_FIELD", "weight is required"));
            rejected = true;
        } else {
            weight = weight(weightValue);
            if (weight == null) {
                problems.add(problem(file, "INVALID_WEIGHT", path + ".weight", weightValue,
                        "weight must be an integer in " + LootCatalog.MIN_WEIGHT + ".." + LootCatalog.MAX_WEIGHT
                                + "; fractions, exponents and quoted numbers are rejected"));
                rejected = true;
            }
        }
        if (leaf) {
            String itemId = null;
            if (itemValue instanceof JString text && namespacedId(text.value())) itemId = text.value();
            if (itemId == null) {
                problems.add(problem(file, "INVALID_ITEM_ID", path + ".item", itemValue,
                        "item must be a lowercase namespaced item id such as rims:pubb/emt_launcher"));
            } else if (!rejected) {
                return new LootEntry.ItemEntry(itemId, weight);
            }
        } else if (nested) {
            String poolId = null;
            if (poolValue instanceof JString text && namespacedId(text.value())) poolId = text.value();
            if (poolId == null) {
                problems.add(problem(file, "INVALID_REFERENCE_ID", path + ".pool", poolValue,
                        "pool must be a lowercase namespaced pool id declared in another loot file"));
            } else if (!rejected) {
                return new LootEntry.PoolReference(poolId, weight);
            }
        }
        return null;
    }

    private static ParseResult invalid(String file, AuthoringProblem problem) {
        return new ParseResult(Optional.empty(), List.of(problem));
    }

    private static AuthoringProblem problem(String file, String code, String path, JsonValue at, String message) {
        return new AuthoringProblem(file, path, at.line(), at.column(), code, message);
    }

    private static boolean namespacedId(String value) {
        return value != null && !value.isEmpty() && value.length() <= MAX_ID_LENGTH
                && NAMESPACED_ID.matcher(value).matches();
    }

    private static Integer weight(JsonValue value) {
        Long parsed = integral(value);
        if (parsed == null) return null;
        if (parsed < LootCatalog.MIN_WEIGHT || parsed > LootCatalog.MAX_WEIGHT) return null;
        return parsed.intValue();
    }

    /** Accepts only a plain JSON integer with no fraction or exponent; anything else is not a weight. */
    private static Long integral(JsonValue value) {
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

    private sealed interface JsonValue permits JObject, JArray, JString, JNumber, JLiteral {
        int line();

        int column();
    }

    private record JObject(Map<String, JsonValue> fields, int line, int column) implements JsonValue {}

    private record JArray(List<JsonValue> items, int line, int column) implements JsonValue {}

    private record JString(String value, int line, int column) implements JsonValue {}

    private record JNumber(String raw, int line, int column) implements JsonValue {}

    /** {@code true}, {@code false} and {@code null}: values that are never valid at any position here. */
    private record JLiteral(String raw, int line, int column) implements JsonValue {}

    private static final class SyntaxError extends RuntimeException {
        private final int line;
        private final int column;
        private final String code;

        SyntaxError(String code, int line, int column, String message) {
            super(message);
            this.code = code;
            this.line = line;
            this.column = column;
        }
    }

    private static final class JsonReader {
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
