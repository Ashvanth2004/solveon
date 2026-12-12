package com.solveon.service;

import com.solveon.dto.dashboard.DashboardDto;
import com.solveon.dto.problem.CategoryDto;
import com.solveon.dto.problem.DomainDto;
import com.solveon.dto.problem.ProblemDto;
import com.solveon.dto.user.UserSummaryDto;
import com.solveon.entity.Problem;
import com.solveon.entity.ProblemStatus;
import com.solveon.entity.Tag;
import com.solveon.mapper.DtoMapper;
import com.solveon.repository.ProblemRepository;
import com.solveon.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private final ProblemRepository problemRepository;
    private final UserRepository userRepository;
    private final ProblemService problemService;

    public DashboardService(
            ProblemRepository problemRepository,
            UserRepository userRepository,
            ProblemService problemService) {
        this.problemRepository = problemRepository;
        this.userRepository = userRepository;
        this.problemService = problemService;
    }

    @Transactional(readOnly = true)
    public DashboardDto getDashboard(Long currentUserId, String domainSlug) {
        String cleanDomain = (domainSlug != null && !domainSlug.isBlank() && !"all".equalsIgnoreCase(domainSlug))
                ? domainSlug.trim().toLowerCase()
                : null;

        long totalProblems = problemRepository.count();
        long activeDiscussions = problemRepository.countActiveDiscussions();
        long solvedProblems = problemRepository.countByStatus(ProblemStatus.SOLVED);
        long unansweredProblems = problemRepository.countBySolutionCount(0);
        long aiAssistedProblems = problemRepository.countAiAssistedProblems();

        List<DomainDto> domains = problemService.getDomainsWithCounts();

        List<ProblemDto> trending;
        List<ProblemDto> recent;
        List<Problem> openCandidates;

        if (cleanDomain != null) {
            List<Problem> domainProblems = problemRepository.findTop10ByDomainSlugIgnoreCaseOrderByCreatedAtDesc(cleanDomain);
            recent = domainProblems.stream().limit(5).map(p -> DtoMapper.toProblemDto(p, List.of())).toList();
            trending = domainProblems.stream()
                    .sorted(Comparator.comparingInt(Problem::getViewCount).reversed())
                    .limit(5)
                    .map(p -> DtoMapper.toProblemDto(p, List.of()))
                    .toList();
            openCandidates = domainProblems.stream()
                    .filter(p -> p.getStatus() == ProblemStatus.OPEN
                            || p.getStatus() == ProblemStatus.AI_DRAFTED
                            || p.getStatus() == ProblemStatus.IN_PROGRESS)
                    .toList();
        } else {
            trending = problemRepository.findTop5ByOrderByViewCountDescSolutionCountDesc().stream()
                    .map(p -> DtoMapper.toProblemDto(p, List.of()))
                    .toList();
            recent = problemRepository.findTop5ByOrderByCreatedAtDesc().stream()
                    .map(p -> DtoMapper.toProblemDto(p, List.of()))
                    .toList();
            openCandidates = problemRepository.findTop5ByStatusInOrderByIsUrgentDescCreatedAtDesc(
                    List.of(ProblemStatus.OPEN, ProblemStatus.AI_DRAFTED, ProblemStatus.IN_PROGRESS)
            );
        }

        List<ProblemDto> recommended;
        if (currentUserId != null) {
            Set<String> userSkills = userRepository.findById(currentUserId)
                    .map(u -> DtoMapper.parseSkills(u.getSkills()).stream()
                            .map(String::toLowerCase)
                            .collect(Collectors.toSet()))
                    .orElse(Set.of());

            recommended = openCandidates.stream()
                    .sorted(Comparator.comparingInt((Problem p) -> scoreMatch(p, userSkills)).reversed())
                    .limit(5)
                    .map(p -> DtoMapper.toProblemDto(p, List.of()))
                    .toList();
        } else {
            recommended = openCandidates.stream()
                    .limit(5)
                    .map(p -> DtoMapper.toProblemDto(p, List.of()))
                    .toList();
        }

        List<CategoryDto> popularCategories = problemService.getCategoriesWithCounts().stream()
                .sorted(Comparator.comparingLong((CategoryDto c) -> c.problemCount() != null ? c.problemCount() : 0L).reversed())
                .limit(6)
                .toList();

        List<UserSummaryDto> activeContributors = userRepository
                .findTop10ByIsActiveTrueAndIsSuspendedFalseOrderByReputationPointsDesc().stream()
                .filter(u -> !"solveon_ai".equalsIgnoreCase(u.getUsername()))
                .limit(6)
                .map(DtoMapper::toUserSummary)
                .toList();

        return new DashboardDto(
                totalProblems,
                activeDiscussions,
                solvedProblems,
                unansweredProblems,
                aiAssistedProblems,
                solvedProblems,
                domains,
                trending,
                recent,
                recommended,
                popularCategories,
                activeContributors
        );
    }

    private int scoreMatch(Problem p, Set<String> skills) {
        if (skills.isEmpty()) {
            return Boolean.TRUE.equals(p.getIsUrgent()) ? 1 : 0;
        }
        int score = Boolean.TRUE.equals(p.getIsUrgent()) ? 1 : 0;
        if (p.getProgrammingLanguage() != null && skills.contains(p.getProgrammingLanguage().toLowerCase())) {
            score += 3;
        }
        for (Tag t : p.getTags()) {
            if (skills.contains(t.getName().toLowerCase())) {
                score += 2;
            }
        }
        return score;
    }
}
