package dev.miniclaw.skills;

import dev.miniclaw.llm.ChatMessage;
import dev.miniclaw.llm.ChatRequest;
import dev.miniclaw.llm.LlmProvider;
import dev.miniclaw.tools.Tool;
import dev.miniclaw.tools.ToolContext;
import dev.miniclaw.tools.ToolResult;

import java.util.List;

public class SkillTool implements Tool {
    private final Skill skill;
    private final LlmProvider provider;
    private final String model;

    public SkillTool(Skill skill, LlmProvider provider, String model) {
        this.skill = skill;
        this.provider = provider;
        this.model = model;
    }

    @Override
    public String name() {
        return "skill." + skill.id();
    }

    @Override
    public String description() {
        return skill.description();
    }

    @Override
    public ToolResult execute(ToolContext context) {
        ChatRequest request = ChatRequest.of(model, List.of(
                ChatMessage.system("You are executing this MiniClaw skill:\n\n" + skill.body()),
                ChatMessage.user(context.input())
        ));
        return ToolResult.ok(provider.chat(request).content());
    }

    public Skill skill() {
        return skill;
    }
}
