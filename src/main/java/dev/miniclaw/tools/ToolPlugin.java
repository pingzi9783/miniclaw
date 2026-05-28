package dev.miniclaw.tools;

public interface ToolPlugin {
    String name();

    void register(ToolRegistry registry);
}
