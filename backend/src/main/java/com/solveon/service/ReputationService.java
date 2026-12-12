package com.solveon.service;

import com.solveon.entity.ReputationReason;
import com.solveon.entity.ReputationTransaction;
import com.solveon.entity.User;
import com.solveon.repository.ReputationTransactionRepository;
import com.solveon.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class ReputationService {

    private final ReputationTransactionRepository reputationRepository;
    private final UserRepository userRepository;

    public ReputationService(
            ReputationTransactionRepository reputationRepository,
            UserRepository userRepository) {
        this.reputationRepository = reputationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public boolean awardOnce(
            User user,
            ReputationReason reason,
            String sourceType,
            Long sourceId,
            String description) {

        if (reputationRepository.existsByUserIdAndSourceTypeAndSourceIdAndReason(
                user.getId(), sourceType, sourceId, reason)) {
            return false;
        }

        ReputationTransaction tx = new ReputationTransaction();
        tx.setUser(user);
        tx.setPoints(reason.getPoints());
        tx.setReason(reason);
        tx.setSourceType(sourceType);
        tx.setSourceId(sourceId);
        tx.setDescription(description);
        reputationRepository.save(tx);

        user.setReputationPoints(user.getReputationPoints() + reason.getPoints());
        userRepository.save(user);
        return true;
    }

    @Transactional
    public void revokeIfExists(
            User user,
            ReputationReason reason,
            String sourceType,
            Long sourceId) {

        Optional<ReputationTransaction> existing = reputationRepository
                .findByUserIdAndSourceTypeAndSourceIdAndReason(user.getId(), sourceType, sourceId, reason);
        if (existing.isPresent()) {
            ReputationTransaction tx = existing.get();
            reputationRepository.delete(tx);
            int updated = Math.max(0, user.getReputationPoints() - tx.getPoints());
            user.setReputationPoints(updated);
            userRepository.save(user);
        }
    }
}
