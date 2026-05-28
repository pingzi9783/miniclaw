package dev.miniclaw.llm;

public class EchoLlmProvider implements LlmProvider {
    @Override
    public String name() {
        return "echo";
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        String latestUserMessage = request.messages().stream()
                .filter(message -> message.role() == ChatMessage.Role.USER)
                .reduce((previous, current) -> current)
                .map(ChatMessage::content)
                .orElse("");
        return new ChatResponse(name(), request.model(), "Echo response: " + latestUserMessage);
    }
}
