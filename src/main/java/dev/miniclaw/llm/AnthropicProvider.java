package dev.miniclaw.llm;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.stream.Collectors;

public class AnthropicProvider implements LlmProvider {
    private final String baseUrl;
    private final String apiKey;
    private final HttpClient httpClient;

    public AnthropicProvider(String apiKey) {
        this("https://api.anthropic.com", apiKey);
    }

    public AnthropicProvider(String baseUrl, String apiKey) {
        this(baseUrl, apiKey, HttpClient.newHttpClient());
    }

    AnthropicProvider(String baseUrl, String apiKey, HttpClient httpClient) {
        this.baseUrl = normalizeBaseUrl(baseUrl);
        this.apiKey = apiKey;
        this.httpClient = httpClient;
    }

    @Override
    public String name() {
        return "anthropic";
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        requireKey();
        String system = request.messages().stream()
                .filter(message -> message.role() == ChatMessage.Role.SYSTEM)
                .map(ChatMessage::content)
                .collect(Collectors.joining("\n"));
        String body = """
                {"model":"%s","max_tokens":1024,"temperature":%s,"system":"%s","messages":%s}
                """.formatted(
                HttpJson.escape(request.model()),
                request.temperature(),
                HttpJson.escape(system),
                HttpJson.messagesJson(request.messages().stream()
                        .filter(message -> message.role() != ChatMessage.Role.SYSTEM)
                        .toList()));
        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/v1/messages"))
                .header("x-api-key", apiKey)
                .header("Authorization", "Bearer " + apiKey)
                .header("anthropic-version", "2023-06-01")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return send(request, httpRequest);
    }

    private ChatResponse send(ChatRequest request, HttpRequest httpRequest) {
        try {
            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new LlmException("Anthropic request failed: HTTP " + response.statusCode() + " " + response.body());
            }
            String content = HttpJson.extractFirstStringAfter(response.body(), "\"text\"");
            return new ChatResponse(name(), request.model(), content);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LlmException("Anthropic request interrupted", e);
        } catch (Exception e) {
            throw e instanceof LlmException llmException ? llmException : new LlmException("Anthropic request failed", e);
        }
    }

    private void requireKey() {
        if (apiKey == null || apiKey.isBlank()) {
            throw new LlmException("ANTHROPIC_API_KEY or ANTHROPIC_AUTH_TOKEN is not configured");
        }
    }

    private String normalizeBaseUrl(String value) {
        String url = (value == null || value.isBlank()) ? "https://api.anthropic.com" : value;
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
