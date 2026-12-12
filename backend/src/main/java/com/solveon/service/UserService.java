package com.solveon.service;

import com.solveon.dto.user.*;
import com.solveon.entity.ProblemStatus;
import com.solveon.entity.ReputationTransaction;
import com.solveon.entity.User;
import com.solveon.exception.BadRequestException;
import com.solveon.exception.ResourceNotFoundException;
import com.solveon.mapper.DtoMapper;
import com.solveon.repository.ProblemRepository;
import com.solveon.repository.ReputationTransactionRepository;
import com.solveon.repository.SolutionRepository;
import com.solveon.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final ProblemRepository problemRepository;
    private final SolutionRepository solutionRepository;
    private final ReputationTransactionRepository reputationRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            ProblemRepository problemRepository,
            SolutionRepository solutionRepository,
            ReputationTransactionRepository reputationRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.problemRepository = problemRepository;
        this.solutionRepository = solutionRepository;
        this.reputationRepository = reputationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public UserProfileDto getProfileByUsername(String username, Long viewerId) {
        User user = userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResourceNotFoundException("User '" + username + "' not found"));
        boolean isOwner = viewerId != null && viewerId.equals(user.getId());
        return buildProfileDto(user, isOwner);
    }

    @Transactional
    public UserProfileDto updateProfile(Long userId, UpdateProfileRequest req) {
        User user = userRepository.findWithRolesById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (req.fullName() != null) {
            user.setFullName(req.fullName().trim());
        }
        if (req.bio() != null) {
            user.setBio(req.bio().trim());
        }
        if (req.avatarUrl() != null) {
            user.setAvatarUrl(req.avatarUrl().trim());
        }
        if (req.skills() != null) {
            user.setSkills(DtoMapper.joinSkills(req.skills()));
        }

        User saved = userRepository.save(user);
        return buildProfileDto(saved, true);
    }

    @Transactional
    public UserProfileDto updateSettings(Long userId, UpdateSettingsRequest req) {
        User user = userRepository.findWithRolesById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (req.themePreference() != null) user.setThemePreference(req.themePreference());
        if (req.notifySolutions() != null) user.setNotifySolutions(req.notifySolutions());
        if (req.notifyComments() != null) user.setNotifyComments(req.notifyComments());
        if (req.notifyMessages() != null) user.setNotifyMessages(req.notifyMessages());
        if (req.notifyUpvotes() != null) user.setNotifyUpvotes(req.notifyUpvotes());
        if (req.primaryDomainSlug() != null) user.setPrimaryDomainSlug(req.primaryDomainSlug().trim().toLowerCase());
        if (req.aiAutoTriage() != null) user.setAiAutoTriage(req.aiAutoTriage());

        User saved = userRepository.save(user);
        return buildProfileDto(saved, true);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (passwordEncoder.matches(req.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must differ from current password");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntryDto> getLeaderboard(String period, String domainSlug, int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 50);
        String cleanDomain = (domainSlug != null && !domainSlug.isBlank() && !"all".equalsIgnoreCase(domainSlug))
                ? domainSlug.trim().toLowerCase()
                : null;

        if ("weekly".equalsIgnoreCase(period)) {
            Instant weekAgo = Instant.now().minus(7, ChronoUnit.DAYS);
            List<Object[]> rows = reputationRepository.findTopUsersSince(weekAgo, PageRequest.of(0, safeLimit * 2));
            if (rows.isEmpty()) {
                return List.of();
            }
            List<Long> userIds = rows.stream().map(r -> (Long) r[0]).toList();
            Map<Long, User> userMap = userRepository.findAllById(userIds).stream()
                    .collect(Collectors.toMap(User::getId, u -> u));

            List<LeaderboardEntryDto> entries = new ArrayList<>();
            int rank = 1;
            for (Object[] row : rows) {
                if (entries.size() >= safeLimit) break;
                Long uid = (Long) row[0];
                long points = ((Number) row[1]).longValue();
                User u = userMap.get(uid);
                if (u != null && Boolean.TRUE.equals(u.getIsActive()) && !Boolean.TRUE.equals(u.getIsSuspended())
                        && !"solveon_ai".equalsIgnoreCase(u.getUsername())
                        && (cleanDomain == null || cleanDomain.equalsIgnoreCase(u.getPrimaryDomainSlug()))) {
                    entries.add(new LeaderboardEntryDto(
                            rank++,
                            DtoMapper.toUserSummary(u),
                            points,
                            solutionRepository.countByAuthorIdAndIsAcceptedTrue(uid),
                            solutionRepository.countByAuthorId(uid)
                    ));
                }
            }
            return entries;
        }

        List<User> topUsers = userRepository
                .findByIsActiveTrueAndIsSuspendedFalseOrderByReputationPointsDesc(PageRequest.of(0, safeLimit * 2))
                .getContent();

        List<LeaderboardEntryDto> entries = new ArrayList<>();
        int rank = 1;
        for (User u : topUsers) {
            if (entries.size() >= safeLimit) break;
            if ("solveon_ai".equalsIgnoreCase(u.getUsername())) continue;
            if (cleanDomain != null && !cleanDomain.equalsIgnoreCase(u.getPrimaryDomainSlug())) continue;
            entries.add(new LeaderboardEntryDto(
                    rank++,
                    DtoMapper.toUserSummary(u),
                    u.getReputationPoints(),
                    solutionRepository.countByAuthorIdAndIsAcceptedTrue(u.getId()),
                    solutionRepository.countByAuthorId(u.getId())
            ));
        }
        return entries;
    }

    public UserProfileDto buildProfileDto(User user, boolean includePrivateFields) {
        long posted = problemRepository.countByAuthorId(user.getId());
        long solved = problemRepository.countByAuthorIdAndStatus(user.getId(), ProblemStatus.SOLVED);
        long submitted = solutionRepository.countByAuthorId(user.getId());
        long accepted = solutionRepository.countByAuthorIdAndIsAcceptedTrue(user.getId());
        long aiVerified = solutionRepository.countByVerifiedById(user.getId());
        List<ReputationTransaction> recentTx = reputationRepository.findTop20ByUserIdOrderByCreatedAtDesc(user.getId());

        return DtoMapper.toUserProfile(
                user, includePrivateFields, posted, solved, submitted, accepted, aiVerified, recentTx);
    }
}
