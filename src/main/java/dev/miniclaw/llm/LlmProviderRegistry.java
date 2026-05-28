package dev.miniclaw.llm;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public class LlmProviderRegistry {
    private final Map<String, LlmProvider> providers = new LinkedHashMap<>();

    public LlmProviderRegistry register(LlmProvider provider) {
        providers.put(provider.name(), provider);
        return this;
    }

    public Optional<LlmProvider> find(String name) {
        return Optional.ofNullable(providers.get(name));
    }

    public LlmProvider require(String name) {
        return find(name).orElseThrow(() -> new LlmException("Unknown provider: " + name));
    }

    public Collection<LlmProvider> all() {
        return providers.values();
    }
}
