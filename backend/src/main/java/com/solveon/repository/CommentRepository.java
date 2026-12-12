package com.solveon.repository;

import com.solveon.entity.Comment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    @EntityGraph(attributePaths = {"author"})
    List<Comment> findByProblemIdOrderByCreatedAtAsc(Long problemId);

    @EntityGraph(attributePaths = {"author"})
    List<Comment> findBySolutionIdInOrderByCreatedAtAsc(List<Long> solutionIds);
}
