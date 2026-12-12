-- Optional Native pgvector Migration for Production PostgreSQL Deployments
-- Run after V1-V3 when pgvector extension is installed on PostgreSQL 16+.

CREATE EXTENSION IF NOT EXISTS vector;

ALTER TABLE problem_embeddings
    ADD COLUMN IF NOT EXISTS embedding_vector vector(768);

CREATE INDEX IF NOT EXISTS idx_problem_embeddings_hnsw
    ON problem_embeddings USING hnsw (embedding_vector vector_cosine_ops);
