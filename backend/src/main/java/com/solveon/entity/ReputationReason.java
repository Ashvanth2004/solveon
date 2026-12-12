package com.solveon.entity;

public enum ReputationReason {
    ACCEPTED_SOLUTION(20),
    AI_DRAFT_VERIFIED(10),
    SOLUTION_UPVOTE(2),
    PROBLEM_SOLVED(5);

    private final int points;

    ReputationReason(int points) {
        this.points = points;
    }

    public int getPoints() {
        return points;
    }
}
