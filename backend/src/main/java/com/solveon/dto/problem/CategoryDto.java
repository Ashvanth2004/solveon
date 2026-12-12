package com.solveon.dto.problem;

public record CategoryDto(
        Long id,
        String name,
        String slug,
        String description,
        String icon,
        String color,
        Long problemCount
) {}
