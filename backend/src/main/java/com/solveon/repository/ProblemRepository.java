package com.solveon.repository;

import com.solveon.entity.Problem;
import com.solveon.entity.ProblemStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProblemRepository extends JpaRepository<Problem, Long>, JpaSpecificationExecutor<Problem> {

    @EntityGraph(attributePaths = {"author", "category", "domain", "tags"})
    Optional<Problem> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"author", "category", "domain", "tags"})
    Page<Problem> findByAuthorIdOrderByCreatedAtDesc(Long authorId, Pageable pageable);

    long countByStatus(ProblemStatus status);

    long countBySolutionCount(int solutionCount);

    long countByAuthorId(Long authorId);

    long countByAuthorIdAndStatus(Long authorId, ProblemStatus status);

    @EntityGraph(attributePaths = {"author", "category", "domain", "tags"})
    List<Problem> findTop5ByOrderByViewCountDescSolutionCountDesc();

    @EntityGraph(attributePaths = {"author", "category", "domain", "tags"})
    List<Problem> findTop5ByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"author", "category", "domain", "tags"})
    List<Problem> findTop5ByStatusInOrderByIsUrgentDescCreatedAtDesc(List<ProblemStatus> statuses);

    @Query("SELECT p.category.id, COUNT(p.id) FROM Problem p WHERE p.category IS NOT NULL GROUP BY p.category.id")
    List<Object[]> countProblemsByCategory();

    @Query("SELECT p.domain.id, COUNT(p.id) FROM Problem p WHERE p.domain IS NOT NULL GROUP BY p.domain.id")
    List<Object[]> countProblemsByDomain();

    @Query("SELECT COUNT(DISTINCT p.id) FROM Problem p WHERE p.status IN ('OPEN', 'AI_DRAFTED', 'IN_PROGRESS')")
    long countActiveDiscussions();

    @Query("SELECT COUNT(DISTINCT s.problem.id) FROM Solution s WHERE s.authorType = 'AI_AGENT'")
    long countAiAssistedProblems();

    @EntityGraph(attributePaths = {"author", "category", "domain", "tags"})
    @Query("SELECT p FROM Problem p WHERE p.id IN :ids")
    List<Problem> findAllWithDetailsByIdIn(@Param("ids") List<Long> ids);

    @EntityGraph(attributePaths = {"author", "category", "domain", "tags"})
    List<Problem> findTop10ByDomainSlugIgnoreCaseOrderByCreatedAtDesc(String domainSlug);
}
