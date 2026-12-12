package com.solveon.dto.problem;

public record DomainDto(
        Long id,
        String slug,
        String name,
        String shortLabel,
        String description,
        String icon,
        String color,
        Long problemCount
) {}
