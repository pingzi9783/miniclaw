package dev.miniclaw;

import dev.miniclaw.core.AssistantCore;
import dev.miniclaw.core.MiniClawApp;
import dev.miniclaw.tasks.Task;
import dev.miniclaw.tools.Tool;
import dev.miniclaw.tools.ToolRegistry;
import dev.miniclaw.web.MiniClawWebServer;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.CountDownLatch;

public class Main {
    public static void main(String[] args) throws Exception {
        MiniClawApp app = MiniClawApp.fromEnvironment();
        AssistantCore assistant = app.assistant();
        ToolRegistry tools = app.tools();

        if (args.length > 0 && "serve".equals(args[0])) {
            int port = args.length > 1 ? Integer.parseInt(args[1]) : 7070;
            MiniClawWebServer server = new MiniClawWebServer(app, Path.of("web"), port);
            server.start();
            System.out.println("MiniClaw Web Console");
            System.out.println("URL: http://localhost:" + port);
            System.out.println("Provider: " + app.providerName());
            System.out.println("Model: " + app.model());
            new CountDownLatch(1).await();
            return;
        }

        if (args.length > 0 && "list-tools".equals(args[0])) {
            printTools(tools);
            return;
        }

        String input = args.length == 0
                ? "/tool skill.summarize MiniClaw supports providers, tools, skill discovery, and task management."
                : String.join(" ", Arrays.asList(args));

        Task task = assistant.runTask("cli-request", input);
        System.out.println("MiniClaw");
        System.out.println("Task: " + task.id());
        System.out.println("Status: " + task.status());
        if (task.error() != null) {
            System.out.println("Error: " + task.error());
        } else {
            System.out.println("Result:");
            System.out.println(task.result());
        }
    }

    private static void printTools(ToolRegistry tools) {
        System.out.println("Tools:");
        for (Tool tool : tools.all()) {
            System.out.println("- " + tool.name() + " :: " + tool.description());
        }
    }
}
