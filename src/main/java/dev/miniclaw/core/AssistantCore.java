package dev.miniclaw.core;

import dev.miniclaw.llm.ChatMessage;
import dev.miniclaw.llm.ChatRequest;
import dev.miniclaw.llm.ChatResponse;
import dev.miniclaw.llm.LlmProvider;
import dev.miniclaw.llm.LlmProviderRegistry;
import dev.miniclaw.skills.SkillDiscovery;
import dev.miniclaw.skills.SkillTool;
import dev.miniclaw.tasks.Task;
import dev.miniclaw.tasks.TaskManager;
import dev.miniclaw.tools.Tool;
import dev.miniclaw.tools.ToolContext;
import dev.miniclaw.tools.ToolRegistry;
import dev.miniclaw.tools.ToolResult;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class AssistantCore {
    private final LlmProviderRegistry providers;
    private final ToolRegistry tools;
    private final TaskManager taskManager;
    private String providerName;
    private String model;
    private final Path skillsDirectory;

    public AssistantCore(
            LlmProviderRegistry providers,
            ToolRegistry tools,
            TaskManager taskManager,
            String providerName,
            String model
    ) {
        this(providers, tools, taskManager, providerName, model, null);
    }

    public AssistantCore(
            LlmProviderRegistry providers,
            ToolRegistry tools,
            TaskManager taskManager,
            String providerName,
            String model,
            Path skillsDirectory
    ) {
        this.providers = providers;
        this.tools = tools;
        this.taskManager = taskManager;
        this.providerName = providerName;
        this.model = model;
        this.skillsDirectory = skillsDirectory;
    }

    public Task runTask(String title, String input) {
        Task task = taskManager.create(title, input);
        return taskManager.run(task, ignored -> respond(input));
    }

    public String respond(String input) {
        ToolInvocation invocation = ToolInvocation.tryParse(input);
        if (invocation != null) {
            Tool tool = resolveTool(invocation.toolName());
            ToolResult result = tool.execute(new ToolContext(invocation.input()));
            if (!result.success()) {
                throw new IllegalStateException(result.output());
            }
            return result.output();
        }

        LlmProvider provider = providers.require(providerName);
        String toolCatalog = toolCatalog();
        ChatRequest request = ChatRequest.of(model, List.of(
                ChatMessage.system("""
                        You are MiniClaw, a minimal AI assistant.
                        Available tools can be invoked by asking the runtime with:
                        /tool <tool-name> <input>

                        Tool catalog:
                        %s
                        """.formatted(toolCatalog)),
                ChatMessage.user(input)
        ));
        ChatResponse response = provider.chat(request);
        return response.content();
    }

    public ToolRegistry tools() {
        return tools;
    }

    public TaskManager taskManager() {
        return taskManager;
    }

    public void configureModel(String providerName, String model) {
        this.providerName = providerName;
        this.model = model;
    }

    private Tool resolveTool(String toolName) {
        if (toolName.startsWith("skill.")) {
            return resolveDynamicSkillTool(toolName)
                    .orElseGet(() -> tools.require(toolName));
        }
        return tools.require(toolName);
    }

    private Optional<Tool> resolveDynamicSkillTool(String toolName) {
        if (skillsDirectory == null) {
            return Optional.empty();
        }
        String skillId = toolName.substring("skill.".length());
        LlmProvider provider = providers.require(providerName);
        return new SkillDiscovery(skillsDirectory).discover().stream()
                .filter(skill -> skill.id().equals(skillId))
                .findFirst()
                .map(skill -> new SkillTool(skill, provider, model));
    }

    private String toolCatalog() {
        String staticTools = tools.all().stream()
                .filter(tool -> !tool.name().startsWith("skill."))
                .map(tool -> "- " + tool.name() + ": " + tool.description())
                .collect(Collectors.joining("\n"));
        if (skillsDirectory == null) {
            return staticTools;
        }
        String skillTools = new SkillDiscovery(skillsDirectory).discover().stream()
                .map(skill -> "- skill." + skill.id() + ": " + skill.description())
                .collect(Collectors.joining("\n"));
        if (staticTools.isBlank()) {
            return skillTools;
        }
        if (skillTools.isBlank()) {
            return staticTools;
        }
        return staticTools + "\n" + skillTools;
    }

    private record ToolInvocation(String toolName, String input) {
        static ToolInvocation tryParse(String rawInput) {
            String input = rawInput == null ? "" : rawInput.trim();
            if (!input.startsWith("/tool ")) {
                return null;
            }
            String rest = input.substring("/tool ".length()).trim();
            int split = rest.indexOf(' ');
            if (split < 0) {
                return new ToolInvocation(rest, "");
            }
            return new ToolInvocation(rest.substring(0, split), rest.substring(split + 1).trim());
        }
    }
}
