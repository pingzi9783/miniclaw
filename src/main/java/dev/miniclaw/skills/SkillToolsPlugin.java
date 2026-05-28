package dev.miniclaw.skills;

import dev.miniclaw.llm.LlmProvider;
import dev.miniclaw.tools.ToolPlugin;
import dev.miniclaw.tools.ToolRegistry;

import java.nio.file.Path;

public class SkillToolsPlugin implements ToolPlugin {
    private final Path skillsDirectory;
    private final LlmProvider provider;
    private final String model;

    public SkillToolsPlugin(Path skillsDirectory, LlmProvider provider, String model) {
        this.skillsDirectory = skillsDirectory;
        this.provider = provider;
        this.model = model;
    }

    @Override
    public String name() {
        return "skills";
    }

    @Override
    public void register(ToolRegistry registry) {
        new SkillDiscovery(skillsDirectory).discover()
                .forEach(skill -> registry.register(new SkillTool(skill, provider, model)));
    }
}
