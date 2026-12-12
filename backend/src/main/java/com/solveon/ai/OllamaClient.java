package com.solveon.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.Optional;

/**
 * Lightweight Spring RestClient adapter for local Ollama (/api/generate & /api/embeddings).
 * Fails fast and returns Optional.empty() when Ollama is not running so Solveon remains 100% functional offline.
 */
@Component
public class OllamaClient {

    private static final Logger log = LoggerFactory.getLogger(OllamaClient.class);

    private final AiProviderProperties properties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public OllamaClient(AiProviderProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Math.min(properties.getTimeoutMs(), 1500));
        factory.setReadTimeout(properties.getTimeoutMs());
        this.restClient = RestClient.builder()
                .baseUrl(properties.getOllamaUrl())
                .requestFactory(factory)
                .build();
    }

    public Optional<String> generate(String prompt) {
        if (!properties.isEnabled() || !"ollama".equalsIgnoreCase(properties.getProvider())) {
            return Optional.empty();
        }
        try {
            String raw = restClient.post()
                    .uri("/api/generate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "model", properties.getChatModel(),
                            "prompt", prompt,
                            "stream", false
                    ))
                    .retrieve()
                    .body(String.class);
            if (raw == null || raw.isBlank()) return Optional.empty();
            JsonNode node = objectMapper.readTree(raw);
            String text = node.path("response").asText("");
            return text.isBlank() ? Optional.empty() : Optional.of(text.trim());
        } catch (Exception ex) {
            log.debug("Ollama unavailable ({}), using local Solveon intelligence fallback", ex.getMessage());
            return Optional.empty();
        }
    }

    public Optional<double[]> embed(String input) {
        if (!properties.isEnabled() || !"ollama".equalsIgnoreCase(properties.getProvider())) {
            return Optional.empty();
        }
        try {
            String raw = restClient.post()
                    .uri("/api/embeddings")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "model", properties.getEmbeddingModel(),
                            "prompt", input
                    ))
                    .retrieve()
                    .body(String.class);
            if (raw == null || raw.isBlank()) return Optional.empty();
            JsonNode arr = objectMapper.readTree(raw).path("embedding");
            if (!arr.isArray() || arr.isEmpty()) return Optional.empty();
            double[] vec = new double[arr.size()];
            for (int i = 0; i < arr.size(); i++) {
                vec[i] = arr.get(i).asDouble();
            }
            return Optional.of(vec);
        } catch (Exception ex) {
            log.debug("Ollama embeddings unavailable ({}), using local semantic embedding fallback", ex.getMessage());
            return Optional.empty();
        }
    }
}
