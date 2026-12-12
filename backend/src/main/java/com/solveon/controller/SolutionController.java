package com.solveon.controller;

import com.solveon.dto.ApiResponse;
import com.solveon.dto.PagedResponse;
import com.solveon.dto.solution.CommentDto;
import com.solveon.dto.solution.CreateCommentRequest;
import com.solveon.dto.solution.CreateSolutionRequest;
import com.solveon.dto.solution.SolutionDto;
import com.solveon.security.UserPrincipal;
import com.solveon.service.SolutionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class SolutionController {

    private final SolutionService solutionService;

    public SolutionController(SolutionService solutionService) {
        this.solutionService = solutionService;
    }

    @GetMapping("/problems/{problemId}/solutions")
    public ApiResponse<List<SolutionDto>> getSolutionsForProblem(
            @PathVariable Long problemId,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long userId = principal != null ? principal.getId() : null;
        return ApiResponse.ok(solutionService.getSolutionsForProblem(problemId, userId));
    }

    @GetMapping("/solutions/my")
    public ApiResponse<PagedResponse<SolutionDto>> getMySolutions(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ApiResponse.ok(solutionService.getMySolutions(principal.getId(), page, size));
    }

    @PostMapping("/problems/{problemId}/solutions")
    public ResponseEntity<ApiResponse<SolutionDto>> createSolution(
            @PathVariable Long problemId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateSolutionRequest request) {
        SolutionDto created = solutionService.createSolution(problemId, principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Solution submitted successfully", created));
    }

    @PutMapping("/solutions/{solutionId}")
    public ApiResponse<SolutionDto> updateSolution(
            @PathVariable Long solutionId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateSolutionRequest request) {
        return ApiResponse.ok("Solution updated",
                solutionService.updateSolution(solutionId, principal.getId(), request));
    }

    @DeleteMapping("/solutions/{solutionId}")
    public ApiResponse<Void> deleteSolution(
            @PathVariable Long solutionId,
            @AuthenticationPrincipal UserPrincipal principal) {
        boolean isAdmin = principal.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        solutionService.deleteSolution(solutionId, principal.getId(), isAdmin);
        return ApiResponse.ok("Solution deleted", null);
    }

    @PostMapping("/solutions/{solutionId}/vote")
    public ApiResponse<SolutionDto> toggleVote(
            @PathVariable Long solutionId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok("Vote updated", solutionService.toggleUpvote(solutionId, principal.getId()));
    }

    @PostMapping("/solutions/{solutionId}/accept")
    public ApiResponse<SolutionDto> acceptSolution(
            @PathVariable Long solutionId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok("Solution accepted! Problem marked as SOLVED.",
                solutionService.acceptSolution(solutionId, principal.getId()));
    }

    @PostMapping("/solutions/{solutionId}/verify")
    public ApiResponse<SolutionDto> verifyAiDraft(
            @PathVariable Long solutionId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok("AI draft verified (+10 reputation awarded)",
                solutionService.verifyAiDraft(solutionId, principal.getId()));
    }

    @GetMapping("/problems/{problemId}/comments")
    public ApiResponse<List<CommentDto>> getProblemComments(@PathVariable Long problemId) {
        return ApiResponse.ok(solutionService.getProblemComments(problemId));
    }

    @PostMapping("/problems/{problemId}/comments")
    public ResponseEntity<ApiResponse<CommentDto>> addProblemComment(
            @PathVariable Long problemId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateCommentRequest request) {
        CommentDto dto = solutionService.addProblemComment(problemId, principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Comment posted", dto));
    }

    @PostMapping("/solutions/{solutionId}/comments")
    public ResponseEntity<ApiResponse<CommentDto>> addSolutionComment(
            @PathVariable Long solutionId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateCommentRequest request) {
        CommentDto dto = solutionService.addSolutionComment(solutionId, principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Comment posted", dto));
    }
}
