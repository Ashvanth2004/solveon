package com.solveon.service;

import com.solveon.ai.AiCopilotService;
import com.solveon.ai.LocalDomainIntelligenceEngine;
import com.solveon.ai.SemanticSearchService;
import com.solveon.dto.problem.CreateProblemRequest;
import com.solveon.dto.problem.ProblemDto;
import com.solveon.dto.problem.UpdateProblemRequest;
import com.solveon.entity.*;
import com.solveon.exception.ForbiddenException;
import com.solveon.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProblemServiceTest {

    @Mock
    private ProblemRepository problemRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private DomainRepository domainRepository;
    @Mock
    private TagRepository tagRepository;
    @Mock
    private AttachmentRepository attachmentRepository;
    @Mock
    private SemanticSearchService semanticSearchService;
    @Mock
    private AiCopilotService aiCopilotService;
    @Mock
    private LocalDomainIntelligenceEngine localEngine;

    @InjectMocks
    private ProblemService problemService;

    @Test
    void updateProblem_throwsForbiddenForNonOwnerNonAdmin() {
        User owner = new User();
        owner.setId(1L);
        owner.setUsername("owner");

        Problem problem = new Problem();
        problem.setId(10L);
        problem.setAuthor(owner);

        when(problemRepository.findWithDetailsById(10L)).thenReturn(Optional.of(problem));

        UpdateProblemRequest req = new UpdateProblemRequest(
                "Updated Title", null, null, null, null, null, null, ProblemStatus.CLOSED, null, null, null
        );

        assertThatThrownBy(() -> problemService.updateProblem(10L, 2L, false, req))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("owner");
    }

    @Test
    void updateProblem_allowsAdminOverride() {
        User owner = new User();
        owner.setId(1L);
        owner.setUsername("owner");

        Problem problem = new Problem();
        problem.setId(10L);
        problem.setTitle("Old Title");
        problem.setDescription("Original description that is long enough.");
        problem.setDifficulty(ProblemDifficulty.MEDIUM);
        problem.setStatus(ProblemStatus.OPEN);
        problem.setAuthor(owner);

        when(problemRepository.findWithDetailsById(10L)).thenReturn(Optional.of(problem));
        when(problemRepository.save(any(Problem.class))).thenAnswer(inv -> inv.getArgument(0));
        when(attachmentRepository.findByProblemIdOrderByCreatedAtAsc(10L)).thenReturn(List.of());

        UpdateProblemRequest req = new UpdateProblemRequest(
                "Moderated Title", null, null, null, null, null, null, ProblemStatus.CLOSED, null, null, null
        );

        ProblemDto updated = problemService.updateProblem(10L, 99L, true, req);
        assertThat(updated.title()).isEqualTo("Moderated Title");
        assertThat(updated.status()).isEqualTo(ProblemStatus.CLOSED);
    }

    @Test
    void deleteProblem_throwsForbiddenForNonOwnerNonAdmin() {
        User owner = new User();
        owner.setId(1L);
        Problem problem = new Problem();
        problem.setId(15L);
        problem.setAuthor(owner);

        when(problemRepository.findById(15L)).thenReturn(Optional.of(problem));

        assertThatThrownBy(() -> problemService.deleteProblem(15L, 2L, false))
                .isInstanceOf(ForbiddenException.class);
        verify(problemRepository, never()).delete(any(Problem.class));
    }

    @Test
    void createProblem_onlyLinksAttachmentsOwnedByCreator() {
        User creator = new User();
        creator.setId(5L);
        creator.setUsername("creator");

        User stranger = new User();
        stranger.setId(9L);

        Attachment ownAtt = new Attachment();
        ownAtt.setId(100L);
        ownAtt.setUploader(creator);
        ownAtt.setFileName("screen.png");
        ownAtt.setUrl("/uploads/screen.png");
        ownAtt.setContentType("image/png");
        ownAtt.setFileSize(1024L);

        Attachment foreignAtt = new Attachment();
        foreignAtt.setId(101L);
        foreignAtt.setUploader(stranger);

        when(userRepository.findById(5L)).thenReturn(Optional.of(creator));
        when(problemRepository.save(any(Problem.class))).thenAnswer(inv -> {
            Problem p = inv.getArgument(0);
            p.setId(50L);
            return p;
        });
        when(attachmentRepository.findById(100L)).thenReturn(Optional.of(ownAtt));
        when(attachmentRepository.findById(101L)).thenReturn(Optional.of(foreignAtt));
        when(attachmentRepository.save(ownAtt)).thenReturn(ownAtt);

        CreateProblemRequest req = new CreateProblemRequest(
                "Attach Only Owned Images",
                "Detailed description with enough characters for validation.",
                null,
                "Java",
                ContextType.CODE,
                "tech",
                ProblemDifficulty.EASY,
                null,
                List.of(),
                false,
                List.of(100L, 101L),
                false
        );

        ProblemDto created = problemService.createProblem(5L, req);
        assertThat(created.attachments()).hasSize(1);
        assertThat(created.attachments().get(0).id()).isEqualTo(100L);
        verify(attachmentRepository, never()).save(foreignAtt);
    }
}
