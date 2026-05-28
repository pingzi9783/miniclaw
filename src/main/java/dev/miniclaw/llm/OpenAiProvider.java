package dev.miniclaw.llm;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class OpenAiProvider implements LlmProvider {
    private final String apiKey;
    private final HttpClient httpClient;

    public OpenAiProvider(String apiKey) {
        this(apiKey, HttpClient.newHttpClient());
    }

    OpenAiProvider(String apiKey, HttpClient httpClient) {
        this.apiKey = apiKey;
        this.httpClient = httpClient;
    }

    @Override
    public String name() {
        return "openai";
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        requireKey();
        String body = """
                {"model":"%s","temperature":%s,"messages":%s}
                """.formatted(
                HttpJson.escape(request.model()),
                request.temperature(),
                HttpJson.messagesJson(request.messages()));
        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create("https://api.openai.com/v1/chat/completions"))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return send(request, httpRequest);
    }

    private ChatResponse send(ChatRequest request, HttpRequest httpRequest) {
        try {
            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new LlmException("OpenAI request failed: HTTP " + response.statusCode() + " " + response.body());
            }
            String content = HttpJson.extractFirstStringAfter(response.body(), "\"content\"");
            return new ChatResponse(name(), request.model(), content);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LlmException("OpenAI request interrupted", e);
        } catch (Exception e) {
            throw e instanceof LlmException llmException ? llmException : new LlmException("OpenAI request failed", e);
        }
    }

    private void requireKey() {
        if (apiKey == null || apiKey.isBlank()) {
            throw new LlmException("OPENAI_API_KEY is not configured");
        }
    }
}
