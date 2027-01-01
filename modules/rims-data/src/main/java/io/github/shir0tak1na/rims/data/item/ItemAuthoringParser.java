package io.github.shir0tak1na.rims.data.item;

import io.github.shir0tak1na.rims.api.item.RimsItemData;
import io.github.shir0tak1na.rims.api.item.RimsItemDefinition;
import io.github.shir0tak1na.rims.api.item.RimsItemId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Strict, dependency-free parser for one handwritten JSON item definition (authoring schema 1).
 * Syntax errors stop at the first problem; semantic checks collect all problems in that document.
 */
public final class ItemAuthoringParser {
    public static final int AUTHORING_SCHEMA = 1;
    private static final int MAX_NESTING = 32;
    private static final Pattern BEHAVIOR = Pattern.compile("[a-z][a-z0-9_.-]*");
    private static final Set<String> FIELDS = Set.of(
            "schemaVersion", "id", "carrier", "displayName", "lore", "itemModel",
            "maxStackSize", "behavior", "allowedAttributes", "attributes",
            "enchantments", "unbreakable", "maxDamage");

    private ItemAuthoringParser() {}

    public record ParseResult(Optional<RimsItemDefinition> definition, List<AuthoringProblem> problems) {
        public ParseResult {
            definition = Optional.ofNullable(definition).orElse(Optional.empty());
            problems = List.copyOf(problems);
        }

        public boolean valid() {
            return definition.isPresent() && problems.isEmpty();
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
            return invalid(file, new AuthoringProblem(file, "$", error.line, error.column, error.code, error.getMessage()));
        }
        if (!(root instanceof JObject object)) {
            return invalid(file, problem(file, "INVALID_ROOT", "$", root, "document root must be a JSON object"));
        }
        List<AuthoringProblem> problems = new ArrayList<>();
        for (Map.Entry<String, JsonValue> member : object.fields.entrySet()) {
            if (!FIELDS.contains(member.getKey())) {
                problems.add(problem(file, "UNKNOWN_FIELD", "$." + member.getKey(), member.getValue(),
                        "unknown field; allowed fields are " + new TreeSet<>(FIELDS)));
            }
        }
        for (String required : List.of("schemaVersion", "id", "carrier", "displayName")) {
            if (!object.fields.containsKey(required)) {
                problems.add(new AuthoringProblem(file, "$." + required, object.line, object.column,
                        "MISSING_FIELD", "required field is missing"));
            }
        }

        JsonValue schemaValue = object.fields.get("schemaVersion");
        if (schemaValue != null) {
            Long version = integral(schemaValue);
            if (version == null || version != AUTHORING_SCHEMA) {
                problems.add(problem(file, "INVALID_SCHEMA_VERSION", "$.schemaVersion", schemaValue,
                        "schemaVersion must be the integer " + AUTHORING_SCHEMA));
            }
        }

        RimsItemId id = null;
        JsonValue idValue = object.fields.get("id");
        if (idValue != null) {
            if (idValue instanceof JString text) {
                id = RimsItemId.parse(text.value).orElse(null);
            }
            if (id == null) {
                problems.add(problem(file, "INVALID_ITEM_ID", "$.id", idValue,
                        "id must be lowercase namespace:path, e.g. rims:demo/coin, at most 256 characters"));
            }
        }

        String carrier = null;
        JsonValue carrierValue = object.fields.get("carrier");
        if (carrierValue != null) {
            if (carrierValue instanceof JString text) {
                Optional<RimsItemId> parsed = RimsItemId.parse(text.value);
                if (parsed.isPresent() && "minecraft".equals(parsed.get().namespace())
                        && !"air".equals(parsed.get().path())) carrier = text.value;
            }
            if (carrier == null) {
                problems.add(problem(file, "INVALID_CARRIER_ID", "$.carrier", carrierValue,
                        "carrier must be a registered non-air vanilla item id such as minecraft:paper"));
            }
        }

        String displayName = null;
        JsonValue displayValue = object.fields.get("displayName");
        if (displayValue != null) {
            if (displayValue instanceof JString text && plainText(text.value, RimsItemDefinition.MAX_DISPLAY_NAME_LENGTH)) {
                displayName = text.value;
            } else {
                problems.add(problem(file, "INVALID_DISPLAY_NAME", "$.displayName", displayValue,
                        "displayName must be non-blank plain text, 1..128 UTF-16 units, without control characters or section sign"));
            }
        }

        List<String> lore = new ArrayList<>();
        JsonValue loreValue = object.fields.get("lore");
        if (loreValue != null) {
            if (!(loreValue instanceof JArray array)) {
                problems.add(problem(file, "INVALID_LORE", "$.lore", loreValue, "lore must be an array of strings"));
            } else {
                if (array.items.size() > RimsItemDefinition.MAX_LORE_LINES) {
                    problems.add(problem(file, "INVALID_LORE", "$.lore", loreValue,
                            "at most " + RimsItemDefinition.MAX_LORE_LINES + " lore lines are allowed"));
                }
                int total = 0;
                for (int i = 0; i < array.items.size(); i++) {
                    JsonValue entry = array.items.get(i);
                    if (entry instanceof JString text && plainText(text.value, RimsItemDefinition.MAX_LORE_LINE_LENGTH)) {
                        total += text.value.length();
                        lore.add(text.value);
                        if (total > RimsItemDefinition.MAX_LORE_TOTAL_LENGTH) {
                            problems.add(problem(file, "INVALID_LORE", "$.lore[" + i + "]", entry,
                                    "lore exceeds " + RimsItemDefinition.MAX_LORE_TOTAL_LENGTH + " UTF-16 units in total"));
                        }
                    } else {
                        problems.add(problem(file, "INVALID_LORE", "$.lore[" + i + "]", entry,
                                "each lore line must be non-blank plain text, at most 256 UTF-16 units, without control characters or section sign"));
                    }
                }
            }
        }

        Optional<String> itemModel = Optional.empty();
        JsonValue modelValue = object.fields.get("itemModel");
        if (modelValue != null) {
            boolean validModel = false;
            if (modelValue instanceof JString text) {
                Optional<RimsItemId> parsed = RimsItemId.parse(text.value);
                validModel = parsed.isPresent();
                if (validModel) itemModel = Optional.of(text.value);
            }
            if (!validModel) {
                problems.add(problem(file, "INVALID_ITEM_MODEL", "$.itemModel", modelValue,
                        "itemModel must be a lowercase namespaced model id such as minecraft:paper or rims:item/coin"));
            }
        }

        int maxStack = 0;
        boolean hasMaxStack = false;
        JsonValue maxValue = object.fields.get("maxStackSize");
        if (maxValue != null) {
            Long parsed = integral(maxValue);
            if (parsed != null && parsed >= 1 && parsed <= RimsItemDefinition.ABSOLUTE_MAX_STACK_SIZE) {
                maxStack = parsed.intValue();
                hasMaxStack = true;
            } else {
                problems.add(problem(file, "INVALID_MAX_STACK_SIZE", "$.maxStackSize", maxValue,
                        "maxStackSize must be an integer in 1.." + RimsItemDefinition.ABSOLUTE_MAX_STACK_SIZE
                                + "; the runtime also rejects values above the vanilla carrier default"));
            }
        }

        String behavior = RimsItemDefinition.BEHAVIOR_NONE;
        JsonValue behaviorValue = object.fields.get("behavior");
        if (behaviorValue != null) {
            if (!(behaviorValue instanceof JString text) || text.value.length() > 64 || !BEHAVIOR.matcher(text.value).matches()) {
                problems.add(problem(file, "INVALID_BEHAVIOR", "$.behavior", behaviorValue,
                        "behavior must be a lowercase token"));
            } else if (!RimsItemDefinition.BEHAVIOR_NONE.equals(text.value)) {
                problems.add(problem(file, "UNSUPPORTED_BEHAVIOR", "$.behavior", behaviorValue,
                        "authoring schema 1 supports only behavior \"none\"; gameplay behaviors are not implemented yet"));
            } else {
                behavior = text.value;
            }
        }

        TreeMap<String, String> defaults = new TreeMap<>();
        JsonValue attributesValue = object.fields.get("attributes");
        if (attributesValue != null) {
            if (!(attributesValue instanceof JObject attributes)) {
                problems.add(problem(file, "INVALID_ATTRIBUTES", "$.attributes", attributesValue,
                        "attributes must be an object mapping lowercase keys to plain JSON strings"));
            } else {
                if (attributes.fields.size() > RimsItemData.MAX_ATTRIBUTES) {
                    problems.add(problem(file, "INVALID_ATTRIBUTES", "$.attributes", attributesValue,
                            "at most " + RimsItemData.MAX_ATTRIBUTES + " attributes are allowed"));
                }
                for (Map.Entry<String, JsonValue> member : attributes.fields.entrySet()) {
                    String key = member.getKey();
                    JsonValue value = member.getValue();
                    String path = "$.attributes." + key;
                    if (!RimsItemData.validAttributeKey(key)) {
                        problems.add(problem(file, "INVALID_ATTRIBUTES", path, value,
                                "attribute key must match [a-z][a-z0-9_.-]* and be at most 64 characters"));
                    } else if (!(value instanceof JString text) || text.value.length() > RimsItemData.MAX_ATTRIBUTE_VALUE_LENGTH
                            || !RimsItemData.wellFormed(text.value)) {
                        problems.add(problem(file, "INVALID_ATTRIBUTES", path, value,
                                "attribute value must be a JSON string of at most 256 UTF-16 units; numbers and booleans need quotes"));
                    } else {
                        defaults.put(key, text.value);
                    }
                }
            }
        }

        TreeSet<String> allowed = new TreeSet<>(defaults.keySet());
        JsonValue allowedValue = object.fields.get("allowedAttributes");
        if (allowedValue != null) {
            if (!(allowedValue instanceof JArray array)) {
                problems.add(problem(file, "INVALID_ALLOWED_ATTRIBUTES", "$.allowedAttributes", allowedValue,
                        "allowedAttributes must be an array of attribute keys"));
            } else {
                Set<String> declared = new TreeSet<>();
                for (int i = 0; i < array.items.size(); i++) {
                    JsonValue entry = array.items.get(i);
                    String path = "$.allowedAttributes[" + i + "]";
                    if (!(entry instanceof JString text) || !RimsItemData.validAttributeKey(text.value)) {
                        problems.add(problem(file, "INVALID_ALLOWED_ATTRIBUTES", path, entry,
                                "allowed attribute keys must match [a-z][a-z0-9_.-]* and be at most 64 characters"));
                    } else if (!declared.add(text.value)) {
                        problems.add(problem(file, "INVALID_ALLOWED_ATTRIBUTES", path, entry,
                                "duplicate allowed attribute " + text.value));
                    } else {
                        allowed.add(text.value);
                    }
                }
            }
        }
        if (allowed.size() > RimsItemData.MAX_ATTRIBUTES) {
            problems.add(problem(file, "INVALID_ALLOWED_ATTRIBUTES", "$.allowedAttributes", allowedValue,
                    "defaults plus allowedAttributes exceed " + RimsItemData.MAX_ATTRIBUTES + " unique keys"));
        }

        TreeMap<String, Integer> enchantments = new TreeMap<>();
        JsonValue enchantmentsValue = object.fields.get("enchantments");
        if (enchantmentsValue != null) {
            if (!(enchantmentsValue instanceof JObject enchanted)) {
                problems.add(problem(file, "INVALID_ENCHANTMENTS", "$.enchantments", enchantmentsValue,
                        "enchantments must be an object mapping namespaced enchantment ids to integer levels "
                                + RimsItemDefinition.MIN_ENCHANTMENT_LEVEL + ".."
                                + RimsItemDefinition.MAX_ENCHANTMENT_LEVEL));
            } else {
                if (enchanted.fields.size() > RimsItemDefinition.MAX_ENCHANTMENTS) {
                    problems.add(problem(file, "INVALID_ENCHANTMENTS", "$.enchantments", enchantmentsValue,
                            "at most " + RimsItemDefinition.MAX_ENCHANTMENTS + " enchantments are allowed"));
                }
                for (Map.Entry<String, JsonValue> member : enchanted.fields.entrySet()) {
                    String key = member.getKey();
                    JsonValue value = member.getValue();
                    String path = "$.enchantments." + key;
                    if (RimsItemId.parse(key).isEmpty()) {
                        problems.add(problem(file, "INVALID_ENCHANTMENTS", path, value,
                                "enchantment id must be a lowercase namespaced id such as minecraft:sharpness"));
                        continue;
                    }
                    Long level = integral(value);
                    if (level == null || level < RimsItemDefinition.MIN_ENCHANTMENT_LEVEL
                            || level > RimsItemDefinition.MAX_ENCHANTMENT_LEVEL) {
                        problems.add(problem(file, "INVALID_ENCHANTMENTS", path, value,
                                "enchantment level must be an integer in " + RimsItemDefinition.MIN_ENCHANTMENT_LEVEL
                                        + ".." + RimsItemDefinition.MAX_ENCHANTMENT_LEVEL));
                    } else {
                        enchantments.put(key, level.intValue());
                    }
                }
            }
        }

        boolean unbreakable = false;
        JsonValue unbreakableValue = object.fields.get("unbreakable");
        if (unbreakableValue != null) {
            if (unbreakableValue instanceof JBool flag) {
                unbreakable = flag.value;
            } else {
                problems.add(problem(file, "INVALID_UNBREAKABLE", "$.unbreakable", unbreakableValue,
                        "unbreakable must be the JSON boolean true or false"));
            }
        }

        Integer maxDamage = null;
        JsonValue maxDamageValue = object.fields.get("maxDamage");
        if (maxDamageValue != null) {
            Long parsedMaxDamage = integral(maxDamageValue);
            if (parsedMaxDamage != null && parsedMaxDamage >= 1 && parsedMaxDamage <= RimsItemDefinition.MAX_DAMAGE_LIMIT) {
                maxDamage = parsedMaxDamage.intValue();
            } else {
                problems.add(problem(file, "INVALID_MAX_DAMAGE", "$.maxDamage", maxDamageValue,
                        "maxDamage must be an integer in 1.." + RimsItemDefinition.MAX_DAMAGE_LIMIT));
            }
        }

        if (!problems.isEmpty()) return new ParseResult(Optional.empty(), problems);
        try {
            RimsItemDefinition definition = new RimsItemDefinition(id, carrier, AUTHORING_SCHEMA, displayName,
                    List.copyOf(lore), itemModel, hasMaxStack ? OptionalInt.of(maxStack) : OptionalInt.empty(),
                    behavior, allowed, defaults, enchantments, unbreakable, maxDamage);
            return new ParseResult(Optional.of(definition), List.of());
        } catch (RuntimeException unexpected) {
            return invalid(file, new AuthoringProblem(file, "$", 1, 1, "INVALID_DEFINITION",
                    String.valueOf(unexpected.getMessage())));
        }
    }

    private static ParseResult invalid(String file, AuthoringProblem problem) {
        return new ParseResult(Optional.empty(), List.of(problem));
    }

    private static AuthoringProblem problem(String file, String code, String path, JsonValue at, String message) {
        return new AuthoringProblem(file, path, at.line(), at.column(), code, message);
    }

    private static boolean plainText(String value, int maxLength) {
        if (value == null || value.isBlank() || value.length() > maxLength || !RimsItemData.wellFormed(value)) return false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c < 0x20 || (c >= 0x7f && c <= 0x9f) || c == 0xa7) return false;
        }
        return true;
    }

    private static Long integral(JsonValue value) {
        if (!(value instanceof JNumber number)) return null;
        String raw = number.raw;
        if (!raw.matches("-?(0|[1-9][0-9]*)")) return null;
        try {
            return Long.valueOf(raw);
        } catch (NumberFormatException tooLarge) {
            return null;
        }
    }

    private sealed interface JsonValue permits JObject, JArray, JString, JNumber, JBool, JNull {
        int line();
        int column();
    }

    private record JObject(Map<String, JsonValue> fields, int line, int column) implements JsonValue {}
    private record JArray(List<JsonValue> items, int line, int column) implements JsonValue {}
    private record JString(String value, int line, int column) implements JsonValue {}
    private record JNumber(String raw, int line, int column) implements JsonValue {}
    private record JBool(boolean value, int line, int column) implements JsonValue {}
    private record JNull(int line, int column) implements JsonValue {}

    private static final class SyntaxError extends RuntimeException {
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
                case 't' -> { expectLiteral("true"); yield new JBool(true, l, c); }
                case 'f' -> { expectLiteral("false"); yield new JBool(false, l, c); }
                case 'n' -> { expectLiteral("null"); yield new JNull(l, c); }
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
                if (fields.putIfAbsent(key.value, value) != null) {
                    throw new SyntaxError("DUPLICATE_KEY", key.line, key.column, "duplicate object key \"" + key.value + "\"");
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
            if (consume(']')) return new JArray(items, l, c);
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
                    if (!RimsItemData.wellFormed(value)) {
                        throw new SyntaxError("INVALID_JSON", l, c, "string contains an unpaired UTF-16 surrogate");
                    }
                    return new JString(value, l, c);
                }
                if (ch < 0x20) {
                    throw new SyntaxError("INVALID_JSON", charLine, charColumn, "raw control character in string; use an escape");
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

        private JNumber readNumber(int l, int c) {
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
