package dev.miniclaw.llm;

import java.util.List;

final class HttpJson {
    private HttpJson() {
    }

    static String messagesJson(List<ChatMessage> messages) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < messages.size(); i++) {
            ChatMessage message = messages.get(i);
            if (i > 0) {
                json.append(',');
            }
            json.append("{\"role\":\"")
                    .append(role(message.role()))
                    .append("\",\"content\":\"")
                    .append(escape(message.content()))
                    .append("\"}");
        }
        return json.append(']').toString();
    }

    static String escape(String value) {
        return value == null ? "" : value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    static String extractFirstStringAfter(String json, String marker) {
        int markerIndex = json.indexOf(marker);
        if (markerIndex < 0) {
            return "";
        }
        int colon = json.indexOf(':', markerIndex + marker.length());
        if (colon < 0) {
            return "";
        }
        int firstQuote = json.indexOf('"', colon + 1);
        if (firstQuote < 0) {
            return "";
        }
        return readJsonString(json, firstQuote);
    }

    private static String readJsonString(String json, int quoteIndex) {
        StringBuilder value = new StringBuilder();
        boolean escaping = false;
        for (int i = quoteIndex + 1; i < json.length(); i++) {
            char current = json.charAt(i);
            if (escaping) {
                value.append(switch (current) {
                    case 'n' -> '\n';
                    case 'r' -> '\r';
                    case 't' -> '\t';
                    case '"' -> '"';
                    case '\\' -> '\\';
                    default -> current;
                });
                escaping = false;
            } else if (current == '\\') {
                escaping = true;
            } else if (current == '"') {
                return value.toString();
            } else {
                value.append(current);
            }
        }
        return value.toString();
    }

    private static String role(ChatMessage.Role role) {
        return switch (role) {
            case SYSTEM -> "system";
            case USER -> "user";
            case ASSISTANT -> "assistant";
            case TOOL -> "tool";
        };
    }
}
