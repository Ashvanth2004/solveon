package com.solveon.repository;

import com.solveon.entity.Solution;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SolutionRepository extends JpaRepository<Solution, Long> {

    @EntityGraph(attributePaths = {"author", "verifiedBy"})
    List<Solution> findByProblemIdOrderByIsAcceptedDescUpvoteCountDescCreatedAtAsc(Long problemId);

    @EntityGraph(attributePaths = {"author", "problem", "verifiedBy"})
    Optional<Solution> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"author", "problem", "verifiedBy"})
    Page<Solution> findByAuthorIdOrderByCreatedAtDesc(Long authorId, Pageable pageable);

    long countByVerifiedById(Long verifiedById);

    long countByAuthorId(Long authorId);

    long countByAuthorIdAndIsAcceptedTrue(Long authorId);

    long countByProblemId(Long problemId);
}
