package com.solveon.ai;

import com.solveon.ai.LocalDomainIntelligenceEngine.TriageResult;
import com.solveon.dto.discussion.ChatMessageDto;
import com.solveon.dto.solution.SolutionDto;
import com.solveon.entity.*;
import com.solveon.exception.ResourceNotFoundException;
import com.solveon.mapper.DtoMapper;
import com.solveon.repository.*;
import com.solveon.service.NotificationService;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class AiCopilotService {

    public static final String AI_AGENT_USERNAME = "solveon_ai";

    private final ProblemRepository problemRepository;
    private final SolutionRepository solutionRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final TagRepository tagRepository;
    private final MessageRepository messageRepository;
    private final PasswordEncoder passwordEncoder;
    private final OllamaClient ollamaClient;
    private final LocalDomainIntelligenceEngine localEngine;
    private final SemanticSearchService semanticSearchService;
    private final NotificationService notificationService;
    private final SimpMessagingTemplate messagingTemplate;
    private final AiProviderProperties aiProperties;

    public AiCopilotService(
            ProblemRepository problemRepository,
            SolutionRepository solutionRepository,
            UserRepository userRepository,
            RoleRepository roleRepository,
            TagRepository tagRepository,
            MessageRepository messageRepository,
            PasswordEncoder passwordEncoder,
            OllamaClient ollamaClient,
            LocalDomainIntelligenceEngine localEngine,
            SemanticSearchService semanticSearchService,
            NotificationService notificationService,
            SimpMessagingTemplate messagingTemplate,
            AiProviderProperties aiProperties) {
        this.problemRepository = problemRepository;
        this.solutionRepository = solutionRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.tagRepository = tagRepository;
        this.messageRepository = messageRepository;
        this.passwordEncoder = passwordEncoder;
        this.ollamaClient = ollamaClient;
        this.localEngine = localEngine;
        this.semanticSearchService = semanticSearchService;
        this.notificationService = notificationService;
        this.messagingTemplate = messagingTemplate;
        this.aiProperties = aiProperties;
    }

    @Transactional
    public User getOrCreateAiAgentUser() {
        return userRepository.findByUsernameIgnoreCase(AI_AGENT_USERNAME).orElseGet(() -> {
            User ai = new User();
            ai.setUsername(AI_AGENT_USERNAME);
            ai.setEmail("copilot@solveon.ai");
            ai.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
            ai.setFullName("Solveon AI Co-Pilot");
            ai.setBio("Multi-domain AI collaborator assisting human experts with triage, drafts, and synthesis.");
            ai.setSkills("Multi-Domain AI, Triage, Root-Cause Analysis, Verification");
            ai.setPrimaryDomainSlug("tech");
            roleRepository.findByName(RoleName.ROLE_USER).ifPresent(r -> ai.getRoles().add(r));
            return userRepository.save(ai);
        });
    }

    @Transactional
    public SolutionDto triageProblem(Long problemId) {
        Problem problem = problemRepository.findWithDetailsById(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Problem not found"));

        semanticSearchService.indexProblem(problem);

        if (!aiProperties.isEnabled()) {
            return null;
        }

        // Avoid duplicate AI drafts on the same problem
        List<Solution> existing = solutionRepository
                .findByProblemIdOrderByIsAcceptedDescUpvoteCountDescCreatedAtAsc(problemId);
        Optional<Solution> existingAi = existing.stream()
                .filter(s -> s.getAuthorType() == SolutionAuthorType.AI_AGENT)
                .findFirst();
        if (existingAi.isPresent()) {
            return DtoMapper.toSolutionDto(existingAi.get(), false, List.of());
        }

        User aiUser = getOrCreateAiAgentUser();
        TriageResult fallback = localEngine.buildTriage(problem);

        String prompt = String.format(
                "You are Solveon AI Co-Pilot for domain '%s' (context: %s). Provide a concise, structured root-cause analysis and practical draft solution for:\nTitle: %s\nDescription: %s",
                problem.getDomain() != null ? problem.getDomain().getName() : "General",
                problem.getContextType(),
                problem.getTitle(),
                problem.getDescription()
        );
        String aiContent = ollamaClient.generate(prompt).orElse(fallback.solutionContent());

        problem.setAiTriageSummary(fallback.triageSummary());
        if (problem.getStatus() == ProblemStatus.OPEN) {
            problem.setStatus(ProblemStatus.AI_DRAFTED);
        }
        if (problem.getTags().isEmpty()) {
            String dSlug = problem.getDomain() != null ? problem.getDomain().getSlug() : "tech";
            for (String kw : localEngine.suggestSkillTags(problem.getTitle(), problem.getDescription(), dSlug)) {
                String slug = kw.toLowerCase().replaceAll("[^a-z0-9]+", "-");
                Tag tag = tagRepository.findBySlug(slug).orElseGet(() -> tagRepository.save(new Tag(kw, slug)));
                problem.getTags().add(tag);
            }
        }
        problem.setSolutionCount(problem.getSolutionCount() + 1);
        problemRepository.save(problem);

        Solution aiSolution = new Solution();
        aiSolution.setProblem(problem);
        aiSolution.setAuthor(aiUser);
        aiSolution.setAuthorType(SolutionAuthorType.AI_AGENT);
        aiSolution.setContent(aiContent);
        aiSolution.setCodeSnippet(fallback.codeSnippet());
        aiSolution.setProgrammingLanguage(problem.getProgrammingLanguage());
        Solution saved = solutionRepository.save(aiSolution);

        notificationService.sendNotification(
                problem.getAuthor(),
                aiUser,
                NotificationType.AI_DRAFT_READY,
                "Solveon AI draft is ready",
                "AI Co-Pilot analyzed \"" + problem.getTitle() + "\" and posted an initial draft solution.",
                "/problems/" + problemId,
                saved.getId()
        );

        SolutionDto dto = DtoMapper.toSolutionDto(saved, false, List.of());
        messagingTemplate.convertAndSend("/topic/problems/" + problemId + "/updates", Map.of(
                "type", "AI_DRAFT_READY",
                "payload", dto
        ));
        return dto;
    }

    @Transactional
    public ChatMessageDto respondInRoom(Long problemId, String userPrompt) {
        Problem problem = problemRepository.findWithDetailsById(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Problem not found"));
        User aiUser = getOrCreateAiAgentUser();

        List<String> recent = messageRepository.findTop100ByProblemIdOrderByCreatedAtAsc(problemId)
                .stream()
                .map(m -> m.getSender().getUsername() + ": " + m.getContent())
                .toList();

        String ollamaPrompt = String.format(
                "You are @solveon AI Co-Pilot inside a live problem discussion room.\nProblem (%s): %s\nUser request: %s\nReply concisely in 2-4 sentences.",
                problem.getDomain() != null ? problem.getDomain().getName() : "General",
                problem.getTitle(),
                userPrompt
        );
        String replyText = ollamaClient.generate(ollamaPrompt)
                .orElseGet(() -> localEngine.answerRoomMention(problem, userPrompt, recent));

        Message aiMessage = new Message();
        aiMessage.setProblem(problem);
        aiMessage.setSender(aiUser);
        aiMessage.setContent(replyText);
        aiMessage.setMessageType(MessageType.AI_RESPONSE);

        Message saved = messageRepository.save(aiMessage);
        ChatMessageDto dto = DtoMapper.toChatMessageDto(saved);
        messagingTemplate.convertAndSend("/topic/problems/" + problemId, dto);
        return dto;
    }
}
