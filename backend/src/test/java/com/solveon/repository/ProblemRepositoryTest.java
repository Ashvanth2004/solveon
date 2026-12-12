package com.solveon.repository;

import com.solveon.entity.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class ProblemRepositoryTest {

    @Autowired
    private ProblemRepository problemRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    void saveAndFetchProblemWithDetails_succeeds() {
        User author = new User();
        author.setUsername("repo_tester");
        author.setEmail("repo@solveon.dev");
        author.setPasswordHash("hashed");
        author = userRepository.save(author);

        Category category = categoryRepository.findBySlug("backend-apis").orElseThrow();

        Problem problem = new Problem();
        problem.setTitle("Test JPA Query Optimization");
        problem.setSlug("test-jpa-query-optimization");
        problem.setDescription("Testing repository persistence and counts.");
        problem.setProgrammingLanguage("Java");
        problem.setDifficulty(ProblemDifficulty.MEDIUM);
        problem.setStatus(ProblemStatus.OPEN);
        problem.setAuthor(author);
        problem.setCategory(category);
        Problem saved = problemRepository.save(problem);

        Problem loaded = problemRepository.findWithDetailsById(saved.getId()).orElseThrow();
        assertThat(loaded.getAuthor().getUsername()).isEqualTo("repo_tester");
        assertThat(loaded.getCategory().getName()).isEqualTo("Backend & APIs");
        assertThat(problemRepository.countActiveDiscussions()).isGreaterThanOrEqualTo(1L);
    }
}
