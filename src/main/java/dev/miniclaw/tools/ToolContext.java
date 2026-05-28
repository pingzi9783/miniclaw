package dev.miniclaw.tools;

import java.util.Collections;
import java.util.Map;

public record ToolContext(String input, Map<String, String> metadata) {
    public ToolContext(String input) {
        this(input, Collections.emptyMap());
    }
}
