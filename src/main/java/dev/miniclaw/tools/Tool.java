package dev.miniclaw.tools;

public interface Tool {
    String name();

    String description();

    ToolResult execute(ToolContext context);
}
