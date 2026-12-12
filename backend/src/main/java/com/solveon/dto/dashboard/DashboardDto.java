package com.solveon.dto.dashboard;

import com.solveon.dto.problem.CategoryDto;
import com.solveon.dto.problem.DomainDto;
import com.solveon.dto.problem.ProblemDto;
import com.solveon.dto.user.UserSummaryDto;

import java.util.List;

public record DashboardDto(
        long totalProblems,
        long activeDiscussions,
        long solvedProblems,
        long unansweredProblems,
        long aiAssistedProblems,
        long humanSolvedProblems,
        List<DomainDto> domains,
        List<ProblemDto> trendingProblems,
        List<ProblemDto> recentProblems,
        List<ProblemDto> recommendedProblems,
        List<CategoryDto> popularCategories,
        List<UserSummaryDto> activeContributors
) {}
