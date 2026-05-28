package dev.miniclaw.llm;

import java.util.List;

public record ChatRequest(
        String model,
        List<ChatMessage> messages,
        double temperature
) {
    public static ChatRequest of(String model, List<ChatMessage> messages) {
        return new ChatRequest(model, List.copyOf(messages), 0.2);
    }
}
