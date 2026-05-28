package dev.miniclaw.tasks;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

public class TaskManager {
    private final Map<UUID, Task> tasks = new LinkedHashMap<>();

    public Task create(String title, String input) {
        Task task = new Task(title, input);
        tasks.put(task.id(), task);
        return task;
    }

    public Task run(Task task, Function<Task, String> runner) {
        task.start();
        try {
            task.succeed(runner.apply(task));
        } catch (Exception e) {
            task.fail(e.getMessage());
        }
        return task;
    }

    public Optional<Task> find(UUID id) {
        return Optional.ofNullable(tasks.get(id));
    }

    public Collection<Task> all() {
        return tasks.values();
    }
}
