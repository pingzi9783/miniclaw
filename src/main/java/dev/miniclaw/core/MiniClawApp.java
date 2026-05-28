package dev.miniclaw.core;

import dev.miniclaw.llm.AnthropicProvider;
import dev.miniclaw.llm.EchoLlmProvider;
import dev.miniclaw.llm.LlmProviderRegistry;
import dev.miniclaw.llm.OllamaProvider;
import dev.miniclaw.llm.OpenAiProvider;
import dev.miniclaw.skills.SkillDiscovery;
import dev.miniclaw.skills.SkillToolsPlugin;
import dev.miniclaw.tasks.TaskManager;
import dev.miniclaw.tools.BuiltinToolsPlugin;
import dev.miniclaw.tools.ToolRegistry;

import java.nio.file.Path;

public class MiniClawApp {
    private final AssistantCore assistant;
    private final LlmProviderRegistry providers;
    private final ToolRegistry tools;
    private final TaskManager taskManager;
    private final Path skillsDirectory;
    private String providerName;
    private String model;
    private String anthropicBaseUrl;
    private boolean anthropicTokenConfigured;

    public MiniClawApp(
            AssistantCore assistant,
            LlmProviderRegistry providers,
            ToolRegistry tools,
            TaskManager taskManager,
            Path skillsDirectory,
            String providerName,
            String model,
            String anthropicBaseUrl,
            boolean anthropicTokenConfigured
    ) {
        this.assistant = assistant;
        this.providers = providers;
        this.tools = tools;
        this.taskManager = taskManager;
        this.skillsDirectory = skillsDirectory;
        this.providerName = providerName;
        this.model = model;
        this.anthropicBaseUrl = anthropicBaseUrl;
        this.anthropicTokenConfigured = anthropicTokenConfigured;
    }

    public static MiniClawApp fromEnvironment() {
        String provider = envOrDefault("MINICLAW_PROVIDER", "echo");
        String model = modelFromEnvironment(provider);
        String anthropicBaseUrl = envOrDefault("ANTHROPIC_BASE_URL", "https://api.anthropic.com");
        String anthropicToken = envOrDefault("ANTHROPIC_AUTH_TOKEN", System.getenv("ANTHROPIC_API_KEY"));
        Path skillsDirectory = Path.of("skills");

        LlmProviderRegistry providers = new LlmProviderRegistry()
                .register(new EchoLlmProvider())
                .register(new OpenAiProvider(System.getenv("OPENAI_API_KEY")))
                .register(new AnthropicProvider(
                        anthropicBaseUrl,
                        anthropicToken))
                .register(new OllamaProvider(envOrDefault("OLLAMA_BASE_URL", "http://localhost:11434")));

        ToolRegistry tools = new ToolRegistry()
                .install(new BuiltinToolsPlugin())
                .install(new SkillToolsPlugin(skillsDirectory, providers.require(provider), model));
        TaskManager taskManager = new TaskManager();
        AssistantCore assistant = new AssistantCore(providers, tools, taskManager, provider, model, skillsDirectory);

        return new MiniClawApp(
                assistant,
                providers,
                tools,
                taskManager,
                skillsDirectory,
                provider,
                model,
                anthropicBaseUrl,
                anthropicToken != null && !anthropicToken.isBlank());
    }

    public AssistantCore assistant() {
        return assistant;
    }

    public LlmProviderRegistry providers() {
        return providers;
    }

    public ToolRegistry tools() {
        return tools;
    }

    public TaskManager taskManager() {
        return taskManager;
    }

    public SkillDiscovery skillDiscovery() {
        return new SkillDiscovery(skillsDirectory);
    }

    public String providerName() {
        return providerName;
    }

    public String model() {
        return model;
    }

    public String anthropicBaseUrl() {
        return anthropicBaseUrl;
    }

    public boolean anthropicTokenConfigured() {
        return anthropicTokenConfigured;
    }

    public void configureAnthropic(String baseUrl, String token, String model) {
        String nextBaseUrl = baseUrl == null || baseUrl.isBlank()
                ? "https://api.siliconflow.cn"
                : baseUrl;
        String nextModel = model == null || model.isBlank()
                ? "Qwen/Qwen2.5-72B-Instruct-128K"
                : model;
        if (token != null && !token.isBlank()) {
            providers.register(new AnthropicProvider(nextBaseUrl, token));
            anthropicTokenConfigured = true;
        }
        this.providerName = "anthropic";
        this.model = nextModel;
        this.anthropicBaseUrl = nextBaseUrl;
        assistant.configureModel(providerName, this.model);
    }

    private static String envOrDefault(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String modelFromEnvironment(String provider) {
        String providerSpecificModel = switch (provider) {
            case "anthropic" -> System.getenv("ANTHROPIC_MODEL");
            case "ollama" -> System.getenv("OLLAMA_MODEL");
            case "openai" -> System.getenv("OPENAI_MODEL");
            default -> null;
        };
        return envOrDefault("MINICLAW_MODEL", providerSpecificModel == null || providerSpecificModel.isBlank()
                ? defaultModel(provider)
                : providerSpecificModel);
    }

    private static String defaultModel(String provider) {
        return switch (provider) {
            case "openai" -> "gpt-4o-mini";
            case "anthropic" -> "claude-3-5-haiku-latest";
            case "ollama" -> "llama3.2";
            default -> "echo";
        };
    }
}
