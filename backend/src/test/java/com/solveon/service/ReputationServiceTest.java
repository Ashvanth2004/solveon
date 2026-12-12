package com.solveon.service;

import com.solveon.entity.ReputationReason;
import com.solveon.entity.ReputationTransaction;
import com.solveon.entity.User;
import com.solveon.repository.ReputationTransactionRepository;
import com.solveon.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReputationServiceTest {

    @Mock
    private ReputationTransactionRepository reputationRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ReputationService reputationService;

    @Test
    void awardOnce_grantsPointsAndPreventsDuplicates() {
        User solver = new User();
        solver.setId(10L);
        solver.setUsername("solver");
        solver.setReputationPoints(5);

        when(reputationRepository.existsByUserIdAndSourceTypeAndSourceIdAndReason(
                10L, "SOLUTION", 99L, ReputationReason.ACCEPTED_SOLUTION))
                .thenReturn(false)
                .thenReturn(true);

        boolean firstAward = reputationService.awardOnce(
                solver, ReputationReason.ACCEPTED_SOLUTION, "SOLUTION", 99L, "Accepted");
        boolean secondAward = reputationService.awardOnce(
                solver, ReputationReason.ACCEPTED_SOLUTION, "SOLUTION", 99L, "Accepted");

        assertThat(firstAward).isTrue();
        assertThat(secondAward).isFalse();
        assertThat(solver.getReputationPoints()).isEqualTo(25);
        verify(reputationRepository, times(1)).save(any(ReputationTransaction.class));
        verify(userRepository, times(1)).save(solver);
    }

    @Test
    void revokeIfExists_subtractsPointsSafely() {
        User solver = new User();
        solver.setId(10L);
        solver.setReputationPoints(2);

        ReputationTransaction tx = new ReputationTransaction();
        tx.setUser(solver);
        tx.setPoints(2);

        when(reputationRepository.findByUserIdAndSourceTypeAndSourceIdAndReason(
                10L, "VOTE_USER_1", 50L, ReputationReason.SOLUTION_UPVOTE))
                .thenReturn(Optional.of(tx));

        reputationService.revokeIfExists(
                solver, ReputationReason.SOLUTION_UPVOTE, "VOTE_USER_1", 50L);

        assertThat(solver.getReputationPoints()).isZero();
        verify(reputationRepository).delete(tx);
        verify(userRepository).save(solver);
    }
}
