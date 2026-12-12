package com.solveon.dto.problem;

import com.solveon.entity.ProblemStatus;

public record SimilarProblemDto(
        Long id,
        String title,
        ProblemStatus status,
        String domainLabel,
        Integer solutionCount,
        double similarityScore
) {}
