package web;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lightweight, dependency-free JSON parser and serializer for flat JSON objects and arrays.
 */
public final class JsonUtil {

    private JsonUtil() {
    }

    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }

    public static String quote(String value) {
        if (value == null) {
            return "null";
        }
        return "\"" + escape(value) + "\"";
    }

    public static String errorJson(String exceptionName, String message) {
        String full = (exceptionName != null && !exceptionName.isBlank())
                ? exceptionName + ": " + message
                : message;
        return "{"
                + "\"error\":" + quote(full) + ","
                + "\"exception\":" + quote(exceptionName == null ? "Error" : exceptionName) + ","
                + "\"message\":" + quote(message == null ? "Unknown error" : message)
                + "}";
    }

    /**
     * Parses a flat JSON object body (e.g. {"accountNumber":"ACC1001","amount":500}) into a String map.
     */
    public static Map<String, String> parseObject(String json) {
        Map<String, String> map = new LinkedHashMap<>();
        if (json == null || json.isBlank()) {
            return map;
        }
        Parser parser = new Parser(json);
        parser.skipWhitespace();
        if (!parser.consume('{')) {
            throw new IllegalArgumentException("Expected JSON object starting with '{'.");
        }
        parser.skipWhitespace();
        if (parser.peek('}')) {
            parser.consume('}');
            return map;
        }
        while (true) {
            parser.skipWhitespace();
            String key = parser.readString();
            parser.skipWhitespace();
            if (!parser.consume(':')) {
                throw new IllegalArgumentException("Expected ':' after JSON key '" + key + "'.");
            }
            parser.skipWhitespace();
            String value = parser.readValue();
            map.put(key, value);
            parser.skipWhitespace();
            if (parser.consume(',')) {
                continue;
            }
            if (parser.consume('}')) {
                break;
            }
            throw new IllegalArgumentException("Malformed JSON near key '" + key + "'.");
        }
        return map;
    }

    private static final class Parser {
        private final String src;
        private int pos = 0;

        Parser(String src) {
            this.src = src;
        }

        void skipWhitespace() {
            while (pos < src.length() && Character.isWhitespace(src.charAt(pos))) {
                pos++;
            }
        }

        boolean peek(char expected) {
            return pos < src.length() && src.charAt(pos) == expected;
        }

        boolean consume(char expected) {
            if (peek(expected)) {
                pos++;
                return true;
            }
            return false;
        }

        String readString() {
            if (!consume('"')) {
                throw new IllegalArgumentException("Expected string opening quote at position " + pos);
            }
            StringBuilder sb = new StringBuilder();
            while (pos < src.length()) {
                char c = src.charAt(pos++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    if (pos >= src.length()) {
                        throw new IllegalArgumentException("Unterminated escape sequence.");
                    }
                    char esc = src.charAt(pos++);
                    switch (esc) {
                        case '"', '\\', '/' -> sb.append(esc);
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'u' -> {
                            if (pos + 4 > src.length()) {
                                throw new IllegalArgumentException("Invalid unicode escape.");
                            }
                            int code = Integer.parseInt(src.substring(pos, pos + 4), 16);
                            sb.append((char) code);
                            pos += 4;
                        }
                        default -> throw new IllegalArgumentException("Invalid escape character: \\" + esc);
                    }
                } else {
                    sb.append(c);
                }
            }
            throw new IllegalArgumentException("Unterminated JSON string.");
        }

        String readValue() {
            if (pos >= src.length()) {
                throw new IllegalArgumentException("Unexpected end of JSON input.");
            }
            char c = src.charAt(pos);
            if (c == '"') {
                return readString();
            }
            int start = pos;
            while (pos < src.length()) {
                char cur = src.charAt(pos);
                if (cur == ',' || cur == '}' || Character.isWhitespace(cur)) {
                    break;
                }
                pos++;
            }
            String token = src.substring(start, pos);
            if (token.isEmpty()) {
                throw new IllegalArgumentException("Empty value at position " + pos);
            }
            return "null".equals(token) ? null : token;
        }
    }
}
