package dev.miniclaw.llm;

public interface LlmProvider {
    String name();

    ChatResponse chat(ChatRequest request);
}
