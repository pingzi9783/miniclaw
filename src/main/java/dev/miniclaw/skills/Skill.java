package dev.miniclaw.skills;

import java.nio.file.Path;

public record Skill(String id, String name, String description, String body, Path path) {
}
