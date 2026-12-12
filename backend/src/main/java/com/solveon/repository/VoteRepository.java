package com.solveon.repository;

import com.solveon.entity.Vote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VoteRepository extends JpaRepository<Vote, Long> {
    Optional<Vote> findBySolutionIdAndUserId(Long solutionId, Long userId);
    List<Vote> findBySolutionIdInAndUserId(List<Long> solutionIds, Long userId);
}
