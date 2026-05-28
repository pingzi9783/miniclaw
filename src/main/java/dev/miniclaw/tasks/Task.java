package dev.miniclaw.tasks;

import java.time.Instant;
import java.util.UUID;

public class Task {
    private final UUID id;
    private final String title;
    private final String input;
    private final Instant createdAt;
    private TaskStatus status;
    private String result;
    private String error;

    public Task(String title, String input) {
        this.id = UUID.randomUUID();
        this.title = title;
        this.input = input;
        this.createdAt = Instant.now();
        this.status = TaskStatus.PENDING;
    }

    public UUID id() {
        return id;
    }

    public String title() {
        return title;
    }

    public String input() {
        return input;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public TaskStatus status() {
        return status;
    }

    public String result() {
        return result;
    }

    public String error() {
        return error;
    }

    void start() {
        status = TaskStatus.RUNNING;
    }

    void succeed(String result) {
        this.result = result;
        this.status = TaskStatus.SUCCEEDED;
    }

    void fail(String error) {
        this.error = error;
        this.status = TaskStatus.FAILED;
    }
}
