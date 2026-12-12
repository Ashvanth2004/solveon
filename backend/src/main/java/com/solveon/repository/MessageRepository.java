package com.solveon.repository;

import com.solveon.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {

    @EntityGraph(attributePaths = {"sender"})
    List<Message> findTop100ByProblemIdOrderByCreatedAtAsc(Long problemId);

    @EntityGraph(attributePaths = {"sender"})
    Page<Message> findByProblemIdOrderByCreatedAtDesc(Long problemId, Pageable pageable);
}
