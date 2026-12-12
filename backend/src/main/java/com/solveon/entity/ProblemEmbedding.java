package com.solveon.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "problem_embeddings")
public class ProblemEmbedding {

    @Id
    @Column(name = "problem_id")
    private Long problemId;

    @Column(name = "model_name", nullable = false, length = 100)
    private String modelName = "local-tfidf-64";

    @Column(name = "embedding_json", nullable = false, columnDefinition = "TEXT")
    private String embeddingJson;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public Long getProblemId() { return problemId; }
    public void setProblemId(Long problemId) { this.problemId = problemId; }
    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }
    public String getEmbeddingJson() { return embeddingJson; }
    public void setEmbeddingJson(String embeddingJson) { this.embeddingJson = embeddingJson; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
