package com.solveon.repository;

import com.solveon.entity.ReputationReason;
import com.solveon.entity.ReputationTransaction;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ReputationTransactionRepository extends JpaRepository<ReputationTransaction, Long> {

    boolean existsByUserIdAndSourceTypeAndSourceIdAndReason(
            Long userId, String sourceType, Long sourceId, ReputationReason reason);

    Optional<ReputationTransaction> findByUserIdAndSourceTypeAndSourceIdAndReason(
            Long userId, String sourceType, Long sourceId, ReputationReason reason);

    List<ReputationTransaction> findTop20ByUserIdOrderByCreatedAtDesc(Long userId);

    @Query("""
        SELECT rt.user.id, SUM(rt.points)
        FROM ReputationTransaction rt
        WHERE rt.createdAt >= :since
        GROUP BY rt.user.id
        ORDER BY SUM(rt.points) DESC
        """)
    List<Object[]> findTopUsersSince(@Param("since") Instant since, Pageable pageable);
}
