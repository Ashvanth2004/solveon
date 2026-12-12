package com.solveon.service;

import com.solveon.dto.PagedResponse;
import com.solveon.dto.solution.CommentDto;
import com.solveon.dto.solution.CreateCommentRequest;
import com.solveon.dto.solution.CreateSolutionRequest;
import com.solveon.dto.solution.SolutionDto;
import com.solveon.entity.*;
import com.solveon.exception.BadRequestException;
import com.solveon.exception.ForbiddenException;
import com.solveon.exception.ResourceNotFoundException;
import com.solveon.mapper.DtoMapper;
import com.solveon.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class SolutionService {

    private final SolutionRepository solutionRepository;
    private final ProblemRepository problemRepository;
    private final UserRepository userRepository;
    private final VoteRepository voteRepository;
    private final CommentRepository commentRepository;
    private final ReputationService reputationService;
    private final NotificationService notificationService;
    private final SimpMessagingTemplate messagingTemplate;

    public SolutionService(
            SolutionRepository solutionRepository,
            ProblemRepository problemRepository,
            UserRepository userRepository,
            VoteRepository voteRepository,
            CommentRepository commentRepository,
            ReputationService reputationService,
            NotificationService notificationService,
            SimpMessagingTemplate messagingTemplate) {
        this.solutionRepository = solutionRepository;
        this.problemRepository = problemRepository;
        this.userRepository = userRepository;
        this.voteRepository = voteRepository;
        this.commentRepository = commentRepository;
        this.reputationService = reputationService;
        this.notificationService = notificationService;
        this.messagingTemplate = messagingTemplate;
    }

    @Transactional(readOnly = true)
    public List<SolutionDto> getSolutionsForProblem(Long problemId, Long currentUserId) {
        if (!problemRepository.existsById(problemId)) {
            throw new ResourceNotFoundException("Problem not found");
        }
        List<Solution> solutions = solutionRepository
                .findByProblemIdOrderByIsAcceptedDescUpvoteCountDescCreatedAtAsc(problemId);

        if (solutions.isEmpty()) {
            return List.of();
        }

        List<Long> solutionIds = solutions.stream().map(Solution::getId).toList();
        Set<Long> upvotedIds = currentUserId == null
                ? Set.of()
                : voteRepository.findBySolutionIdInAndUserId(solutionIds, currentUserId).stream()
                        .map(v -> v.getSolution().getId())
                        .collect(Collectors.toSet());

        Map<Long, List<Comment>> commentsBySolution = commentRepository
                .findBySolutionIdInOrderByCreatedAtAsc(solutionIds).stream()
                .collect(Collectors.groupingBy(c -> c.getSolution().getId()));

        return solutions.stream()
                .map(s -> DtoMapper.toSolutionDto(
                        s,
                        upvotedIds.contains(s.getId()),
                        commentsBySolution.getOrDefault(s.getId(), List.of())
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public PagedResponse<SolutionDto> getMySolutions(Long userId, int page, int size) {
        Page<Solution> result = solutionRepository.findByAuthorIdOrderByCreatedAtDesc(
                userId, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        List<SolutionDto> dtos = result.getContent().stream()
                .map(s -> DtoMapper.toSolutionDto(s, false, List.of()))
                .toList();
        return PagedResponse.from(result, dtos);
    }

    @Transactional
    public SolutionDto createSolution(Long problemId, Long userId, CreateSolutionRequest req) {
        Problem problem = problemRepository.findWithDetailsById(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Problem not found"));
        User author = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (problem.getStatus() == ProblemStatus.CLOSED) {
            throw new BadRequestException("Cannot submit solutions to a closed problem");
        }

        Solution solution = new Solution();
        solution.setProblem(problem);
        solution.setAuthor(author);
        solution.setContent(req.content().trim());
        solution.setCodeSnippet(req.codeSnippet() != null && !req.codeSnippet().isBlank() ? req.codeSnippet() : null);
        solution.setProgrammingLanguage(
                req.programmingLanguage() != null && !req.programmingLanguage().isBlank()
                        ? req.programmingLanguage().trim()
                        : problem.getProgrammingLanguage()
        );
        Solution saved = solutionRepository.save(solution);

        problem.setSolutionCount(problem.getSolutionCount() + 1);
        if (problem.getStatus() == ProblemStatus.OPEN || problem.getStatus() == ProblemStatus.AI_DRAFTED) {
            problem.setStatus(ProblemStatus.IN_PROGRESS);
        }
        problemRepository.save(problem);

        notificationService.sendNotification(
                problem.getAuthor(),
                author,
                NotificationType.NEW_SOLUTION,
                "New solution submitted",
                author.getUsername() + " proposed a solution to \"" + problem.getTitle() + "\"",
                "/problems/" + problemId,
                saved.getId()
        );

        SolutionDto dto = DtoMapper.toSolutionDto(saved, false, List.of());
        broadcastProblemUpdate(problemId, "SOLUTION_ADDED", dto);
        return dto;
    }

    @Transactional
    public SolutionDto updateSolution(Long solutionId, Long userId, CreateSolutionRequest req) {
        Solution solution = solutionRepository.findWithDetailsById(solutionId)
                .orElseThrow(() -> new ResourceNotFoundException("Solution not found"));
        if (!solution.getAuthor().getId().equals(userId)) {
            throw new ForbiddenException("Only the solution author can edit this solution");
        }
        solution.setContent(req.content().trim());
        solution.setCodeSnippet(req.codeSnippet() != null && !req.codeSnippet().isBlank() ? req.codeSnippet() : null);
        solution.setProgrammingLanguage(
                req.programmingLanguage() != null && !req.programmingLanguage().isBlank()
                        ? req.programmingLanguage().trim()
                        : null
        );
        Solution saved = solutionRepository.save(solution);
        boolean upvoted = voteRepository.findBySolutionIdAndUserId(solutionId, userId).isPresent();
        List<Comment> comments = commentRepository.findBySolutionIdInOrderByCreatedAtAsc(List.of(solutionId));
        return DtoMapper.toSolutionDto(saved, upvoted, comments);
    }

    @Transactional
    public void deleteSolution(Long solutionId, Long userId, boolean isAdmin) {
        Solution solution = solutionRepository.findWithDetailsById(solutionId)
                .orElseThrow(() -> new ResourceNotFoundException("Solution not found"));
        if (!solution.getAuthor().getId().equals(userId) && !isAdmin) {
            throw new ForbiddenException("Only the solution author or an admin can delete this solution");
        }
        Problem problem = solution.getProblem();
        if (Boolean.TRUE.equals(solution.getIsAccepted())) {
            problem.setAcceptedSolutionId(null);
            if (problem.getStatus() == ProblemStatus.SOLVED) {
                problem.setStatus(ProblemStatus.IN_PROGRESS);
            }
        }
        problem.setSolutionCount(Math.max(0, problem.getSolutionCount() - 1));
        problemRepository.save(problem);
        solutionRepository.delete(solution);
    }

    @Transactional
    public SolutionDto toggleUpvote(Long solutionId, Long voterId) {
        Solution solution = solutionRepository.findWithDetailsById(solutionId)
                .orElseThrow(() -> new ResourceNotFoundException("Solution not found"));
        User voter = userRepository.findById(voterId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (solution.getAuthor().getId().equals(voterId)) {
            throw new BadRequestException("You cannot upvote your own solution");
        }

        String sourceType = "VOTE_USER_" + voterId;
        Optional<Vote> existingVote = voteRepository.findBySolutionIdAndUserId(solutionId, voterId);
        boolean nowUpvoted;

        if (existingVote.isPresent()) {
            voteRepository.delete(existingVote.get());
            solution.setUpvoteCount(Math.max(0, solution.getUpvoteCount() - 1));
            reputationService.revokeIfExists(
                    solution.getAuthor(),
                    ReputationReason.SOLUTION_UPVOTE,
                    sourceType,
                    solutionId
            );
            nowUpvoted = false;
        } else {
            Vote vote = new Vote();
            vote.setSolution(solution);
            vote.setUser(voter);
            vote.setVoteType(VoteType.UPVOTE);
            voteRepository.save(vote);

            solution.setUpvoteCount(solution.getUpvoteCount() + 1);
            reputationService.awardOnce(
                    solution.getAuthor(),
                    ReputationReason.SOLUTION_UPVOTE,
                    sourceType,
                    solutionId,
                    "Upvote on solution #" + solutionId + " by " + voter.getUsername()
            );

            notificationService.sendNotification(
                    solution.getAuthor(),
                    voter,
                    NotificationType.UPVOTE,
                    "Your solution received an upvote",
                    voter.getUsername() + " upvoted your solution on \"" + solution.getProblem().getTitle() + "\"",
                    "/problems/" + solution.getProblem().getId(),
                    solutionId
            );
            nowUpvoted = true;
        }

        Solution saved = solutionRepository.save(solution);
        List<Comment> comments = commentRepository.findBySolutionIdInOrderByCreatedAtAsc(List.of(solutionId));
        SolutionDto dto = DtoMapper.toSolutionDto(saved, nowUpvoted, comments);
        broadcastProblemUpdate(solution.getProblem().getId(), "SOLUTION_VOTED", dto);
        return dto;
    }

    @Transactional
    public SolutionDto acceptSolution(Long solutionId, Long currentUserId) {
        Solution solution = solutionRepository.findWithDetailsById(solutionId)
                .orElseThrow(() -> new ResourceNotFoundException("Solution not found"));
        Problem problem = problemRepository.findWithDetailsById(solution.getProblem().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Problem not found"));

        if (!problem.getAuthor().getId().equals(currentUserId)) {
            throw new ForbiddenException("Only the problem owner can accept a solution");
        }

        // Unaccept previous accepted solution if any
        List<Solution> allSolutions = solutionRepository
                .findByProblemIdOrderByIsAcceptedDescUpvoteCountDescCreatedAtAsc(problem.getId());
        for (Solution other : allSolutions) {
            if (Boolean.TRUE.equals(other.getIsAccepted()) && !other.getId().equals(solutionId)) {
                other.setIsAccepted(false);
                solutionRepository.save(other);
            }
        }

        solution.setIsAccepted(true);
        Solution savedSolution = solutionRepository.save(solution);

        problem.setAcceptedSolutionId(savedSolution.getId());
        problem.setStatus(ProblemStatus.SOLVED);

        // Award reputation (+20 to solver, +5 to problem owner once)
        if (!savedSolution.getAuthor().getId().equals(problem.getAuthor().getId())) {
            reputationService.awardOnce(
                    savedSolution.getAuthor(),
                    ReputationReason.ACCEPTED_SOLUTION,
                    "SOLUTION",
                    savedSolution.getId(),
                    "Accepted solution for \"" + problem.getTitle() + "\""
            );
        }

        if (!Boolean.TRUE.equals(problem.getSolvedRewardAwarded())) {
            reputationService.awardOnce(
                    problem.getAuthor(),
                    ReputationReason.PROBLEM_SOLVED,
                    "PROBLEM",
                    problem.getId(),
                    "Problem marked solved: \"" + problem.getTitle() + "\""
            );
            problem.setSolvedRewardAwarded(true);
        }
        problemRepository.save(problem);

        notificationService.sendNotification(
                savedSolution.getAuthor(),
                problem.getAuthor(),
                NotificationType.ACCEPTED_SOLUTION,
                "Your solution was accepted!",
                problem.getAuthor().getUsername() + " accepted your solution for \"" + problem.getTitle() + "\" (+20 rep)",
                "/problems/" + problem.getId(),
                savedSolution.getId()
        );

        boolean upvoted = voteRepository.findBySolutionIdAndUserId(solutionId, currentUserId).isPresent();
        List<Comment> comments = commentRepository.findBySolutionIdInOrderByCreatedAtAsc(List.of(solutionId));
        SolutionDto dto = DtoMapper.toSolutionDto(savedSolution, upvoted, comments);
        broadcastProblemUpdate(problem.getId(), "PROBLEM_SOLVED", Map.of(
                "problemId", problem.getId(),
                "status", ProblemStatus.SOLVED.name(),
                "acceptedSolutionId", savedSolution.getId()
        ));
        return dto;
    }

    @Transactional
    public SolutionDto verifyAiDraft(Long solutionId, Long verifierId) {
        Solution solution = solutionRepository.findWithDetailsById(solutionId)
                .orElseThrow(() -> new ResourceNotFoundException("Solution not found"));
        if (solution.getAuthorType() != SolutionAuthorType.AI_AGENT) {
            throw new BadRequestException("Only AI-generated drafts can be expert-verified");
        }
        User verifier = userRepository.findById(verifierId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!Boolean.TRUE.equals(solution.getIsAiVerified())) {
            solution.setIsAiVerified(true);
            solution.setVerifiedBy(verifier);
            solution.setVerifiedAt(java.time.Instant.now());
            solution = solutionRepository.save(solution);

            reputationService.awardOnce(
                    verifier,
                    ReputationReason.AI_DRAFT_VERIFIED,
                    "AI_VERIFY",
                    solution.getId(),
                    "Verified AI draft solution on \"" + solution.getProblem().getTitle() + "\""
            );
        }

        boolean upvoted = voteRepository.findBySolutionIdAndUserId(solutionId, verifierId).isPresent();
        List<Comment> comments = commentRepository.findBySolutionIdInOrderByCreatedAtAsc(List.of(solutionId));
        SolutionDto dto = DtoMapper.toSolutionDto(solution, upvoted, comments);
        broadcastProblemUpdate(solution.getProblem().getId(), "AI_DRAFT_VERIFIED", dto);
        return dto;
    }

    @Transactional(readOnly = true)
    public List<CommentDto> getProblemComments(Long problemId) {
        return commentRepository.findByProblemIdOrderByCreatedAtAsc(problemId).stream()
                .map(DtoMapper::toCommentDto)
                .toList();
    }

    @Transactional
    public CommentDto addProblemComment(Long problemId, Long userId, CreateCommentRequest req) {
        Problem problem = problemRepository.findWithDetailsById(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Problem not found"));
        User author = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Comment comment = new Comment();
        comment.setProblem(problem);
        comment.setAuthor(author);
        comment.setContent(req.content().trim());
        Comment saved = commentRepository.save(comment);

        notificationService.sendNotification(
                problem.getAuthor(),
                author,
                NotificationType.NEW_COMMENT,
                "New comment on your problem",
                author.getUsername() + " commented on \"" + problem.getTitle() + "\"",
                "/problems/" + problemId,
                saved.getId()
        );

        CommentDto dto = DtoMapper.toCommentDto(saved);
        broadcastProblemUpdate(problemId, "COMMENT_ADDED", dto);
        return dto;
    }

    @Transactional
    public CommentDto addSolutionComment(Long solutionId, Long userId, CreateCommentRequest req) {
        Solution solution = solutionRepository.findWithDetailsById(solutionId)
                .orElseThrow(() -> new ResourceNotFoundException("Solution not found"));
        User author = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Comment comment = new Comment();
        comment.setSolution(solution);
        comment.setAuthor(author);
        comment.setContent(req.content().trim());
        Comment saved = commentRepository.save(comment);

        notificationService.sendNotification(
                solution.getAuthor(),
                author,
                NotificationType.NEW_COMMENT,
                "New comment on your solution",
                author.getUsername() + " commented on your solution",
                "/problems/" + solution.getProblem().getId(),
                saved.getId()
        );

        CommentDto dto = DtoMapper.toCommentDto(saved);
        broadcastProblemUpdate(solution.getProblem().getId(), "SOLUTION_COMMENT_ADDED", dto);
        return dto;
    }

    private void broadcastProblemUpdate(Long problemId, String eventType, Object payload) {
        messagingTemplate.convertAndSend("/topic/problems/" + problemId + "/updates", Map.of(
                "type", eventType,
                "payload", payload
        ));
    }
}
