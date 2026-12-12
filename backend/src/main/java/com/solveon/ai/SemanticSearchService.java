package com.solveon.ai;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.solveon.dto.problem.SimilarProblemDto;
import com.solveon.entity.Problem;
import com.solveon.entity.ProblemEmbedding;
import com.solveon.repository.ProblemEmbeddingRepository;
import com.solveon.repository.ProblemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SemanticSearchService {

    private final ProblemEmbeddingRepository embeddingRepository;
    private final ProblemRepository problemRepository;
    private final LocalDomainIntelligenceEngine localEngine;
    private final OllamaClient ollamaClient;
    private final ObjectMapper objectMapper;

    public SemanticSearchService(
            ProblemEmbeddingRepository embeddingRepository,
            ProblemRepository problemRepository,
            LocalDomainIntelligenceEngine localEngine,
            OllamaClient ollamaClient,
            ObjectMapper objectMapper) {
        this.embeddingRepository = embeddingRepository;
        this.problemRepository = problemRepository;
        this.localEngine = localEngine;
        this.ollamaClient = ollamaClient;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void indexProblem(Problem problem) {
        String text = (problem.getTitle() + " " + problem.getDescription()).trim();
        Optional<double[]> ollamaVec = ollamaClient.embed(text);
        double[] vec = ollamaVec.orElseGet(() -> localEngine.embedText(text));
        String modelName = ollamaVec.isPresent() ? "ollama-nomic-embed" : "local-tfidf-64";

        try {
            ProblemEmbedding entity = embeddingRepository.findById(problem.getId())
                    .orElseGet(ProblemEmbedding::new);
            entity.setProblemId(problem.getId());
            entity.setModelName(modelName);
            entity.setEmbeddingJson(objectMapper.writeValueAsString(vec));
            entity.setUpdatedAt(Instant.now());
            embeddingRepository.save(entity);
        } catch (Exception ignored) {
        }
    }

    @Transactional(readOnly = true)
    public List<SimilarProblemDto> findSimilar(String query, String domainSlug, int limit) {
        if (query == null || query.trim().length() < 3) {
            return List.of();
        }
        int safeLimit = Math.min(Math.max(limit, 1), 10);
        double[] queryVec = localEngine.embedText(query);

        // Compute similarity against indexed embeddings (and index missing problems on the fly in memory)
        List<Problem> allProblems = (domainSlug != null && !domainSlug.isBlank())
                ? problemRepository.findTop10ByDomainSlugIgnoreCaseOrderByCreatedAtDesc(domainSlug)
                : problemRepository.findAll();

        Map<Long, ProblemEmbedding> storedEmbeddings = embeddingRepository.findAll().stream()
                .collect(Collectors.toMap(ProblemEmbedding::getProblemId, e -> e));

        List<ScoredProblem> scored = new ArrayList<>();
        for (Problem p : allProblems) {
            double[] candidateVec = null;
            ProblemEmbedding stored = storedEmbeddings.get(p.getId());
            if (stored != null) {
                candidateVec = parseVector(stored.getEmbeddingJson());
            }
            if (candidateVec == null || candidateVec.length != queryVec.length) {
                candidateVec = localEngine.embedText(p.getTitle() + " " + p.getDescription());
            }
            double sim = localEngine.cosineSimilarity(queryVec, candidateVec);
            if (sim > 0.12) {
                scored.add(new ScoredProblem(p, sim));
            }
        }

        return scored.stream()
                .sorted(Comparator.comparingDouble(ScoredProblem::score).reversed())
                .limit(safeLimit)
                .map(sp -> new SimilarProblemDto(
                        sp.problem().getId(),
                        sp.problem().getTitle(),
                        sp.problem().getStatus(),
                        sp.problem().getDomain() != null ? sp.problem().getDomain().getShortLabel() : "General",
                        sp.problem().getSolutionCount(),
                        Math.round(sp.score() * 100.0) / 100.0
                ))
                .toList();
    }

    private double[] parseVector(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return null;
        }
    }

    private record ScoredProblem(Problem problem, double score) {}
}
