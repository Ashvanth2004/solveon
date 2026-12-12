package com.solveon.controller;

import com.solveon.ai.AiCopilotService;
import com.solveon.ai.SemanticSearchService;
import com.solveon.dto.ApiResponse;
import com.solveon.dto.PagedResponse;
import com.solveon.dto.problem.*;
import com.solveon.dto.solution.SolutionDto;
import com.solveon.entity.ProblemDifficulty;
import com.solveon.entity.ProblemStatus;
import com.solveon.security.UserPrincipal;
import com.solveon.service.ProblemService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ProblemController {

    private final ProblemService problemService;
    private final SemanticSearchService semanticSearchService;
    private final AiCopilotService aiCopilotService;

    public ProblemController(
            ProblemService problemService,
            SemanticSearchService semanticSearchService,
            AiCopilotService aiCopilotService) {
        this.problemService = problemService;
        this.semanticSearchService = semanticSearchService;
        this.aiCopilotService = aiCopilotService;
    }

    @GetMapping("/problems")
    public ApiResponse<PagedResponse<ProblemDto>> searchProblems(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String domain,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) ProblemDifficulty difficulty,
            @RequestParam(required = false) ProblemStatus status,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ApiResponse.ok(problemService.searchProblems(
                q, language, categoryId, domain, tag, difficulty, status, sort, page, size));
    }

    @GetMapping("/problems/similar")
    public ApiResponse<List<SimilarProblemDto>> findSimilarProblems(
            @RequestParam String q,
            @RequestParam(required = false) String domain,
            @RequestParam(defaultValue = "5") int limit) {
        return ApiResponse.ok(semanticSearchService.findSimilar(q, domain, limit));
    }

    @GetMapping("/problems/my")
    public ApiResponse<PagedResponse<ProblemDto>> getMyProblems(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ApiResponse.ok(problemService.getMyProblems(principal.getId(), page, size));
    }

    @GetMapping("/problems/{id}")
    public ApiResponse<ProblemDto> getProblem(
            @PathVariable Long id,
            @RequestParam(defaultValue = "true") boolean incrementView) {
        return ApiResponse.ok(problemService.getProblem(id, incrementView));
    }

    @PostMapping("/problems")
    public ResponseEntity<ApiResponse<ProblemDto>> createProblem(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateProblemRequest request) {
        ProblemDto created = problemService.createProblem(principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Problem published successfully", created));
    }

    @PostMapping("/problems/{id}/ai-triage")
    public ApiResponse<SolutionDto> triggerAiTriage(@PathVariable Long id) {
        return ApiResponse.ok("AI Co-Pilot triage completed", aiCopilotService.triageProblem(id));
    }

    @PutMapping("/problems/{id}")
    public ApiResponse<ProblemDto> updateProblem(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateProblemRequest request) {
        boolean isAdmin = principal.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        return ApiResponse.ok("Problem updated", problemService.updateProblem(id, principal.getId(), isAdmin, request));
    }

    @DeleteMapping("/problems/{id}")
    public ApiResponse<Void> deleteProblem(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        boolean isAdmin = principal.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        problemService.deleteProblem(id, principal.getId(), isAdmin);
        return ApiResponse.ok("Problem deleted", null);
    }

    @GetMapping("/categories")
    public ApiResponse<List<CategoryDto>> getCategories() {
        return ApiResponse.ok(problemService.getCategoriesWithCounts());
    }

    @GetMapping("/domains")
    public ApiResponse<List<DomainDto>> getDomains() {
        return ApiResponse.ok(problemService.getDomainsWithCounts());
    }

    @GetMapping("/tags")
    public ApiResponse<List<String>> getTags() {
        return ApiResponse.ok(problemService.getAllTagNames());
    }
}
