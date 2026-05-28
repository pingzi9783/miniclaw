package dev.miniclaw.skills;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SkillDiscovery {
    private final Path skillsDirectory;

    public SkillDiscovery(Path skillsDirectory) {
        this.skillsDirectory = skillsDirectory;
    }

    public List<Skill> discover() {
        if (!Files.isDirectory(skillsDirectory)) {
            return List.of();
        }
        List<Skill> skills = new ArrayList<>();
        try (var stream = Files.walk(skillsDirectory, 2)) {
            stream.filter(path -> Files.isRegularFile(path) && path.toString().endsWith(".md"))
                    .sorted()
                    .forEach(path -> skills.add(readSkill(path)));
        } catch (IOException e) {
            throw new SkillDiscoveryException("Failed to scan skills from " + skillsDirectory, e);
        }
        return skills;
    }

    private Skill readSkill(Path path) {
        try {
            String body = Files.readString(path, StandardCharsets.UTF_8);
            String name = extractName(path, body);
            String id = slug(name);
            String description = extractDescription(body);
            return new Skill(id, name, description, body, path);
        } catch (IOException e) {
            throw new SkillDiscoveryException("Failed to read skill " + path, e);
        }
    }

    private String extractName(Path path, String body) {
        return body.lines()
                .map(String::trim)
                .filter(line -> line.startsWith("# "))
                .map(line -> line.substring(2).trim())
                .findFirst()
                .orElseGet(() -> fileBaseName(path));
    }

    private String extractDescription(String body) {
        return body.lines()
                .map(String::trim)
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .findFirst()
                .orElse("Skill loaded from Markdown.");
    }

    private String fileBaseName(Path path) {
        String fileName = path.getFileName().toString();
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }

    private String slug(String value) {
        String slug = value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
        slug = slug.replaceAll("(^-+|-+$)", "");
        return slug.isBlank() ? "skill" : slug;
    }
}
