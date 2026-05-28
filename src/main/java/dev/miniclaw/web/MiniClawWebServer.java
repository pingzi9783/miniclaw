package dev.miniclaw.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dev.miniclaw.core.MiniClawApp;
import dev.miniclaw.skills.Skill;
import dev.miniclaw.tasks.Task;
import dev.miniclaw.tools.Tool;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;

public class MiniClawWebServer {
    private final MiniClawApp app;
    private final Path webRoot;
    private final HttpServer server;

    public MiniClawWebServer(MiniClawApp app, Path webRoot, int port) throws IOException {
        this.app = app;
        this.webRoot = webRoot;
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/state", this::handleState);
        server.createContext("/api/config", this::handleConfig);
        server.createContext("/api/tasks", this::handleTasks);
        server.createContext("/", this::handleStatic);
    }

    public void start() {
        server.start();
    }

    private void handleState(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            send(exchange, 405, "application/json", "{\"error\":\"Method not allowed\"}");
            return;
        }
        send(exchange, 200, "application/json", stateJson());
    }

    private void handleTasks(HttpExchange exchange) throws IOException {
        if ("GET".equals(exchange.getRequestMethod())) {
            send(exchange, 200, "application/json", tasksJson());
            return;
        }
        if (!"POST".equals(exchange.getRequestMethod())) {
            send(exchange, 405, "application/json", "{\"error\":\"Method not allowed\"}");
            return;
        }

        String body = readBody(exchange);
        String title = JsonUtil.stringField(body, "title");
        String input = JsonUtil.stringField(body, "input");
        if (title.isBlank()) {
            title = "web-request";
        }
        if (input.isBlank()) {
            send(exchange, 400, "application/json", "{\"error\":\"Input is required\"}");
            return;
        }

        Task task = app.assistant().runTask(title, input);
        send(exchange, 200, "application/json", taskJson(task));
    }

    private void handleConfig(HttpExchange exchange) throws IOException {
        if ("GET".equals(exchange.getRequestMethod())) {
            send(exchange, 200, "application/json", configJson());
            return;
        }
        if (!"POST".equals(exchange.getRequestMethod())) {
            send(exchange, 405, "application/json", "{\"error\":\"Method not allowed\"}");
            return;
        }

        String body = readBody(exchange);
        String provider = JsonUtil.stringField(body, "provider");
        String model = JsonUtil.stringField(body, "model");
        String baseUrl = JsonUtil.stringField(body, "baseUrl");
        String token = JsonUtil.stringField(body, "token");

        if (!provider.isBlank() && !"anthropic".equals(provider)) {
            send(exchange, 400, "application/json", "{\"error\":\"Only anthropic runtime config is supported\"}");
            return;
        }

        app.configureAnthropic(baseUrl, token, model);
        send(exchange, 200, "application/json", configJson());
    }

    private void handleStatic(HttpExchange exchange) throws IOException {
        String requestPath = exchange.getRequestURI().getPath();
        String cleanPath = requestPath.equals("/") ? "/index.html" : requestPath;
        Path file = webRoot.resolve(cleanPath.substring(1)).normalize();
        if (!file.startsWith(webRoot.normalize()) || !Files.isRegularFile(file)) {
            send(exchange, 404, "text/plain; charset=utf-8", "Not found");
            return;
        }
        byte[] bytes = Files.readAllBytes(file);
        send(exchange, 200, contentType(file), bytes);
    }

    private String stateJson() {
        String providers = app.providers().all().stream()
                .map(provider -> "{\"name\":" + JsonUtil.quote(provider.name())
                        + ",\"active\":" + provider.name().equals(app.providerName()) + "}")
                .collect(Collectors.joining(","));
        String staticTools = app.tools().all().stream()
                .filter(tool -> !tool.name().startsWith("skill."))
                .map(this::toolJson)
                .collect(Collectors.joining(","));
        String dynamicSkillTools = app.skillDiscovery().discover().stream()
                .map(skill -> "{\"name\":" + JsonUtil.quote("skill." + skill.id())
                        + ",\"description\":" + JsonUtil.quote(skill.description()) + "}")
                .collect(Collectors.joining(","));
        String tools = joinJsonArrays(staticTools, dynamicSkillTools);
        String skills = app.skillDiscovery().discover().stream()
                .map(this::skillJson)
                .collect(Collectors.joining(","));
        return "{"
                + "\"provider\":" + JsonUtil.quote(app.providerName()) + ","
                + "\"model\":" + JsonUtil.quote(app.model()) + ","
                + "\"config\":" + configJson() + ","
                + "\"providers\":[" + providers + "],"
                + "\"tools\":[" + tools + "],"
                + "\"skills\":[" + skills + "],"
                + "\"tasks\":" + tasksJson()
                + "}";
    }

    private String configJson() {
        return "{"
                + "\"provider\":" + JsonUtil.quote(app.providerName()) + ","
                + "\"model\":" + JsonUtil.quote(app.model()) + ","
                + "\"anthropicBaseUrl\":" + JsonUtil.quote(app.anthropicBaseUrl()) + ","
                + "\"anthropicTokenConfigured\":" + app.anthropicTokenConfigured()
                + "}";
    }

    private String joinJsonArrays(String first, String second) {
        if (first.isBlank()) {
            return second;
        }
        if (second.isBlank()) {
            return first;
        }
        return first + "," + second;
    }

    private String tasksJson() {
        return "[" + app.taskManager().all().stream()
                .map(this::taskJson)
                .collect(Collectors.joining(",")) + "]";
    }

    private String toolJson(Tool tool) {
        return "{"
                + "\"name\":" + JsonUtil.quote(tool.name()) + ","
                + "\"description\":" + JsonUtil.quote(tool.description())
                + "}";
    }

    private String skillJson(Skill skill) {
        return "{"
                + "\"id\":" + JsonUtil.quote(skill.id()) + ","
                + "\"name\":" + JsonUtil.quote(skill.name()) + ","
                + "\"description\":" + JsonUtil.quote(skill.description()) + ","
                + "\"path\":" + JsonUtil.quote(skill.path().toString())
                + "}";
    }

    private String taskJson(Task task) {
        return "{"
                + "\"id\":" + JsonUtil.quote(task.id().toString()) + ","
                + "\"title\":" + JsonUtil.quote(task.title()) + ","
                + "\"input\":" + JsonUtil.quote(task.input()) + ","
                + "\"status\":" + JsonUtil.quote(task.status().name()) + ","
                + "\"createdAt\":" + JsonUtil.quote(task.createdAt().toString()) + ","
                + "\"result\":" + JsonUtil.quote(task.result()) + ","
                + "\"error\":" + JsonUtil.quote(task.error())
                + "}";
    }

    private String readBody(HttpExchange exchange) throws IOException {
        try (InputStream input = exchange.getRequestBody()) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private String contentType(Path file) {
        String name = file.getFileName().toString();
        if (name.endsWith(".html")) {
            return "text/html; charset=utf-8";
        }
        if (name.endsWith(".css")) {
            return "text/css; charset=utf-8";
        }
        if (name.endsWith(".js")) {
            return "application/javascript; charset=utf-8";
        }
        return "application/octet-stream";
    }

    private void send(HttpExchange exchange, int status, String contentType, String body) throws IOException {
        send(exchange, status, contentType, body.getBytes(StandardCharsets.UTF_8));
    }

    private void send(HttpExchange exchange, int status, String contentType, byte[] body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(body);
        }
    }
}
