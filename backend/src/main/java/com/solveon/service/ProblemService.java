package com.solveon.service;

import com.solveon.ai.AiCopilotService;
import com.solveon.ai.LocalDomainIntelligenceEngine;
import com.solveon.ai.SemanticSearchService;
import com.solveon.dto.PagedResponse;
import com.solveon.dto.problem.*;
import com.solveon.entity.*;
import com.solveon.exception.ForbiddenException;
import com.solveon.exception.ResourceNotFoundException;
import com.solveon.mapper.DtoMapper;
import com.solveon.repository.*;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ProblemService {

    private final ProblemRepository problemRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final DomainRepository domainRepository;
    private final TagRepository tagRepository;
    private final AttachmentRepository attachmentRepository;
    private final SemanticSearchService semanticSearchService;
    private final AiCopilotService aiCopilotService;
    private final LocalDomainIntelligenceEngine localEngine;

    public ProblemService(
            ProblemRepository problemRepository,
            UserRepository userRepository,
            CategoryRepository categoryRepository,
            DomainRepository domainRepository,
            TagRepository tagRepository,
            AttachmentRepository attachmentRepository,
            SemanticSearchService semanticSearchService,
            AiCopilotService aiCopilotService,
            LocalDomainIntelligenceEngine localEngine) {
        this.problemRepository = problemRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.domainRepository = domainRepository;
        this.tagRepository = tagRepository;
        this.attachmentRepository = attachmentRepository;
        this.semanticSearchService = semanticSearchService;
        this.aiCopilotService = aiCopilotService;
        this.localEngine = localEngine;
    }

    @Transactional(readOnly = true)
    public PagedResponse<ProblemDto> searchProblems(
            String q,
            String language,
            Long categoryId,
            String domainSlug,
            String tag,
            ProblemDifficulty difficulty,
            ProblemStatus status,
            String sortBy,
            int page,
            int size) {

        Sort sort = switch (sortBy != null ? sortBy.toLowerCase() : "newest") {
            case "oldest" -> Sort.by(Sort.Direction.ASC, "createdAt");
            case "popular", "views" -> Sort.by(Sort.Direction.DESC, "viewCount", "solutionCount");
            case "solutions" -> Sort.by(Sort.Direction.DESC, "solutionCount", "createdAt");
            case "urgent" -> Sort.by(Sort.Direction.DESC, "isUrgent", "createdAt");
            default -> Sort.by(Sort.Direction.DESC, "createdAt");
        };

        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), sort);

        Specification<Problem> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (q != null && !q.isBlank()) {
                String pattern = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }
            if (language != null && !language.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("programmingLanguage")), language.trim().toLowerCase()));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (domainSlug != null && !domainSlug.isBlank() && !"all".equalsIgnoreCase(domainSlug)) {
                predicates.add(cb.equal(cb.lower(root.get("domain").get("slug")), domainSlug.trim().toLowerCase()));
            }
            if (difficulty != null) {
                predicates.add(cb.equal(root.get("difficulty"), difficulty));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (tag != null && !tag.isBlank()) {
                query.distinct(true);
                Join<Problem, Tag> tagJoin = root.join("tags", JoinType.INNER);
                predicates.add(cb.equal(cb.lower(tagJoin.get("slug")), slugify(tag)));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Problem> result = problemRepository.findAll(spec, pageable);
        List<Long> ids = result.getContent().stream().map(Problem::getId).toList();
        Map<Long, Problem> detailedMap = ids.isEmpty()
                ? Map.of()
                : problemRepository.findAllWithDetailsByIdIn(ids).stream()
                        .collect(Collectors.toMap(Problem::getId, p -> p));

        List<ProblemDto> dtos = result.getContent().stream()
                .map(p -> DtoMapper.toProblemDto(detailedMap.getOrDefault(p.getId(), p), List.of()))
                .toList();

        return PagedResponse.from(result, dtos);
    }

    @Transactional
    public ProblemDto getProblem(Long id, boolean incrementView) {
        Problem problem = problemRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Problem not found with id: " + id));
        if (incrementView) {
            problem.setViewCount(problem.getViewCount() + 1);
            problemRepository.save(problem);
        }
        List<Attachment> attachments = attachmentRepository.findByProblemIdOrderByCreatedAtAsc(id);
        return DtoMapper.toProblemDto(problem, attachments);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ProblemDto> getMyProblems(Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        Page<Problem> result = problemRepository.findByAuthorIdOrderByCreatedAtDesc(userId, pageable);
        List<ProblemDto> dtos = result.getContent().stream()
                .map(p -> DtoMapper.toProblemDto(p, List.of()))
                .toList();
        return PagedResponse.from(result, dtos);
    }

    @Transactional
    public ProblemDto createProblem(Long userId, CreateProblemRequest req) {
        User author = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Problem problem = new Problem();
        problem.setTitle(req.title().trim());
        problem.setSlug(slugify(req.title()) + "-" + Long.toHexString(System.currentTimeMillis()));
        problem.setDescription(req.description().trim());
        problem.setCodeSnippet(req.codeSnippet() != null && !req.codeSnippet().isBlank() ? req.codeSnippet() : null);
        problem.setProgrammingLanguage(
                req.programmingLanguage() != null && !req.programmingLanguage().isBlank()
                        ? req.programmingLanguage().trim()
                        : null
        );
        problem.setContextType(req.contextType() != null ? req.contextType() : ContextType.CODE);
        problem.setDifficulty(req.difficulty() != null ? req.difficulty() : ProblemDifficulty.MEDIUM);
        problem.setStatus(ProblemStatus.OPEN);
        problem.setIsUrgent(Boolean.TRUE.equals(req.isUrgent()));
        problem.setAuthor(author);

        String targetDomainSlug = (req.domainSlug() != null && !req.domainSlug().isBlank())
                ? req.domainSlug().trim().toLowerCase()
                : localEngine.inferDomainSlug(req.title(), req.description());
        domainRepository.findBySlugIgnoreCase(targetDomainSlug).ifPresent(problem::setDomain);

        if (req.categoryId() != null) {
            Category category = categoryRepository.findById(req.categoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
            problem.setCategory(category);
        }

        if (req.tags() != null && !req.tags().isEmpty()) {
            problem.setTags(resolveTags(req.tags()));
        }

        Problem saved = problemRepository.save(problem);

        List<Attachment> linkedAttachments = new ArrayList<>();
        if (req.attachmentIds() != null && !req.attachmentIds().isEmpty()) {
            for (Long attId : req.attachmentIds()) {
                attachmentRepository.findById(attId).ifPresent(att -> {
                    if (att.getUploader().getId().equals(userId)) {
                        att.setProblem(saved);
                        linkedAttachments.add(attachmentRepository.save(att));
                    }
                });
            }
        }

        semanticSearchService.indexProblem(saved);

        boolean shouldTriage = req.triggerAiTriage() != null
                ? req.triggerAiTriage()
                : Boolean.TRUE.equals(author.getAiAutoTriage());
        if (shouldTriage) {
            aiCopilotService.triageProblem(saved.getId());
        }

        Problem reloaded = problemRepository.findWithDetailsById(saved.getId()).orElse(saved);
        return DtoMapper.toProblemDto(reloaded, linkedAttachments);
    }

    @Transactional
    public ProblemDto updateProblem(Long problemId, Long userId, boolean isAdmin, UpdateProblemRequest req) {
        Problem problem = problemRepository.findWithDetailsById(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Problem not found"));

        if (!problem.getAuthor().getId().equals(userId) && !isAdmin) {
            throw new ForbiddenException("Only the problem owner can edit this problem");
        }

        if (req.title() != null && !req.title().isBlank()) {
            problem.setTitle(req.title().trim());
        }
        if (req.description() != null && !req.description().isBlank()) {
            problem.setDescription(req.description().trim());
        }
        if (req.codeSnippet() != null) {
            problem.setCodeSnippet(req.codeSnippet().isBlank() ? null : req.codeSnippet());
        }
        if (req.programmingLanguage() != null) {
            problem.setProgrammingLanguage(req.programmingLanguage().isBlank() ? null : req.programmingLanguage().trim());
        }
        if (req.contextType() != null) {
            problem.setContextType(req.contextType());
        }
        if (req.domainSlug() != null && !req.domainSlug().isBlank()) {
            domainRepository.findBySlugIgnoreCase(req.domainSlug().trim()).ifPresent(problem::setDomain);
        }
        if (req.difficulty() != null) {
            problem.setDifficulty(req.difficulty());
        }
        if (req.status() != null) {
            problem.setStatus(req.status());
        }
        if (req.isUrgent() != null) {
            problem.setIsUrgent(req.isUrgent());
        }
        if (req.categoryId() != null) {
            Category category = categoryRepository.findById(req.categoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
            problem.setCategory(category);
        }
        if (req.tags() != null) {
            problem.setTags(resolveTags(req.tags()));
        }

        Problem saved = problemRepository.save(problem);
        semanticSearchService.indexProblem(saved);
        List<Attachment> attachments = attachmentRepository.findByProblemIdOrderByCreatedAtAsc(problemId);
        return DtoMapper.toProblemDto(saved, attachments);
    }

    @Transactional
    public void deleteProblem(Long problemId, Long userId, boolean isAdmin) {
        Problem problem = problemRepository.findById(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Problem not found"));
        if (!problem.getAuthor().getId().equals(userId) && !isAdmin) {
            throw new ForbiddenException("Only the problem owner or an admin can delete this problem");
        }
        problemRepository.delete(problem);
    }

    @Transactional(readOnly = true)
    public List<CategoryDto> getCategoriesWithCounts() {
        List<Category> categories = categoryRepository.findAll();
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : problemRepository.countProblemsByCategory()) {
            counts.put((Long) row[0], ((Number) row[1]).longValue());
        }
        return categories.stream()
                .map(c -> DtoMapper.toCategoryDto(c, counts.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DomainDto> getDomainsWithCounts() {
        List<Domain> domains = domainRepository.findAllByOrderByDisplayOrderAsc();
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : problemRepository.countProblemsByDomain()) {
            counts.put((Long) row[0], ((Number) row[1]).longValue());
        }
        return domains.stream()
                .map(d -> DtoMapper.toDomainDto(d, counts.getOrDefault(d.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<String> getAllTagNames() {
        return tagRepository.findAllByOrderByNameAsc().stream()
                .map(Tag::getName)
                .toList();
    }

    private Set<Tag> resolveTags(List<String> rawTags) {
        Set<Tag> tags = new HashSet<>();
        int count = 0;
        for (String raw : rawTags) {
            if (raw == null || raw.isBlank() || count >= 8) continue;
            String cleanName = raw.trim().toLowerCase();
            String slug = slugify(cleanName);
            if (slug.isBlank()) continue;
            Tag tag = tagRepository.findBySlug(slug)
                    .orElseGet(() -> tagRepository.save(new Tag(cleanName, slug)));
            tags.add(tag);
            count++;
        }
        return tags;
    }

    private String slugify(String input) {
        return input.toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
    }
}
