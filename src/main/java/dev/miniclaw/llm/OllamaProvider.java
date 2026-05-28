package dev.miniclaw.llm;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class OllamaProvider implements LlmProvider {
    private final String baseUrl;
    private final HttpClient httpClient;

    public OllamaProvider(String baseUrl) {
        this(baseUrl, HttpClient.newHttpClient());
    }

    OllamaProvider(String baseUrl, HttpClient httpClient) {
        this.baseUrl = (baseUrl == null || baseUrl.isBlank()) ? "http://localhost:11434" : baseUrl;
        this.httpClient = httpClient;
    }

    @Override
    public String name() {
        return "ollama";
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        String body = """
                {"model":"%s","stream":false,"messages":%s}
                """.formatted(HttpJson.escape(request.model()), HttpJson.messagesJson(request.messages()));
        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/chat"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        try {
            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new LlmException("Ollama request failed: HTTP " + response.statusCode() + " " + response.body());
            }
            String content = HttpJson.extractFirstStringAfter(response.body(), "\"content\"");
            return new ChatResponse(name(), request.model(), content);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LlmException("Ollama request interrupted", e);
        } catch (Exception e) {
            throw e instanceof LlmException llmException ? llmException : new LlmException("Ollama request failed", e);
        }
    }
}
