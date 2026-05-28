package dev.miniclaw.tools;

import java.time.Instant;

public class BuiltinToolsPlugin implements ToolPlugin {
    @Override
    public String name() {
        return "builtin";
    }

    @Override
    public void register(ToolRegistry registry) {
        registry.register(new Tool() {
            @Override
            public String name() {
                return "builtin.echo";
            }

            @Override
            public String description() {
                return "Return the input unchanged.";
            }

            @Override
            public ToolResult execute(ToolContext context) {
                return ToolResult.ok(context.input());
            }
        });
        registry.register(new Tool() {
            @Override
            public String name() {
                return "builtin.now";
            }

            @Override
            public String description() {
                return "Return current UTC timestamp.";
            }

            @Override
            public ToolResult execute(ToolContext context) {
                return ToolResult.ok(Instant.now().toString());
            }
        });
    }
}
