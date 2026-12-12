package com.solveon.config;

import com.solveon.ai.AiCopilotService;
import com.solveon.ai.SemanticSearchService;
import com.solveon.entity.*;
import com.solveon.repository.*;
import com.solveon.service.ReputationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

@Component
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final CategoryRepository categoryRepository;
    private final DomainRepository domainRepository;
    private final TagRepository tagRepository;
    private final ProblemRepository problemRepository;
    private final SolutionRepository solutionRepository;
    private final MessageRepository messageRepository;
    private final NotificationRepository notificationRepository;
    private final ReputationService reputationService;
    private final SemanticSearchService semanticSearchService;
    private final AiCopilotService aiCopilotService;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
            UserRepository userRepository,
            RoleRepository roleRepository,
            CategoryRepository categoryRepository,
            DomainRepository domainRepository,
            TagRepository tagRepository,
            ProblemRepository problemRepository,
            SolutionRepository solutionRepository,
            MessageRepository messageRepository,
            NotificationRepository notificationRepository,
            ReputationService reputationService,
            SemanticSearchService semanticSearchService,
            AiCopilotService aiCopilotService,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.categoryRepository = categoryRepository;
        this.domainRepository = domainRepository;
        this.tagRepository = tagRepository;
        this.problemRepository = problemRepository;
        this.solutionRepository = solutionRepository;
        this.messageRepository = messageRepository;
        this.notificationRepository = notificationRepository;
        this.reputationService = reputationService;
        this.semanticSearchService = semanticSearchService;
        this.aiCopilotService = aiCopilotService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        log.info("Seeding initial Solveon multi-domain development sample data...");

        Role userRole = roleRepository.findByName(RoleName.ROLE_USER)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.ROLE_USER, "Standard user")));
        Role expertRole = roleRepository.findByName(RoleName.ROLE_DOMAIN_EXPERT)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.ROLE_DOMAIN_EXPERT, "Domain Expert")));
        Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.ROLE_ADMIN, "Administrator")));

        User admin = createUser(
                "admin", "admin@solveon.dev", "Admin123!",
                "Solveon Moderator", "Platform engineering & community moderation.",
                "Java, Spring Boot, PostgreSQL, Security", "tech",
                Set.of(userRole, expertRole, adminRole)
        );
        User alex = createUser(
                "alex_dev", "alex@solveon.dev", "Solveon123!",
                "Alex Rivera", "Backend architect focused on Java 21, Hibernate, and distributed WebSockets.",
                "Java, Spring Boot, PostgreSQL, WebSocket", "tech",
                Set.of(userRole, expertRole)
        );
        User priya = createUser(
                "priya_sys", "priya@solveon.dev", "Solveon123!",
                "Priya Nair", "Database performance engineer & distributed systems mentor.",
                "PostgreSQL, Performance, Docker, Java", "tech",
                Set.of(userRole, expertRole)
        );
        User marcus = createUser(
                "marcus_ui", "marcus@solveon.dev", "Solveon123!",
                "Marcus Chen", "Product designer & operations strategist bridging UX and business metrics.",
                "React, Design Systems, Unit Economics, Operations", "design",
                Set.of(userRole)
        );

        aiCopilotService.getOrCreateAiAgentUser();

        Domain techDomain = domainRepository.findBySlugIgnoreCase("tech").orElse(null);
        Domain businessDomain = domainRepository.findBySlugIgnoreCase("business").orElse(null);
        Domain financeDomain = domainRepository.findBySlugIgnoreCase("finance").orElse(null);
        Domain engineeringDomain = domainRepository.findBySlugIgnoreCase("engineering").orElse(null);

        Category backendCat = categoryRepository.findBySlug("backend-apis").orElse(null);
        Category frontendCat = categoryRepository.findBySlug("frontend-ui").orElse(null);
        Category dbCat = categoryRepository.findBySlug("databases-sql").orElse(null);

        Tag javaTag = getOrCreateTag("java");
        Tag springTag = getOrCreateTag("spring-boot");
        Tag jpaTag = getOrCreateTag("jpa");
        Tag reactTag = getOrCreateTag("react");
        Tag tsTag = getOrCreateTag("typescript");
        Tag wsTag = getOrCreateTag("websocket");
        Tag pgTag = getOrCreateTag("postgresql");
        Tag opsTag = getOrCreateTag("operations");
        Tag unitEconTag = getOrCreateTag("unit-economics");

        // Problem 1 (Tech, Solved)
        Problem p1 = new Problem();
        p1.setTitle("Preventing N+1 Queries When Loading Problem Tags in Spring Data JPA");
        p1.setSlug("preventing-n-1-queries-spring-data-jpa");
        p1.setDescription("""
                When listing paginated problems in Spring Boot 3 with a @ManyToMany tags relationship, Hibernate triggers one extra SELECT per problem to fetch tags.
                How can we avoid both N+1 queries and Hibernate's HHH90003004 in-memory pagination warning when combining JOIN FETCH with Pageable?""");
        p1.setCodeSnippet("""
                @EntityGraph(attributePaths = {"author", "category"})
                Page<Problem> findAll(Specification<Problem> spec, Pageable pageable);""");
        p1.setProgrammingLanguage("Java");
        p1.setContextType(ContextType.CODE);
        p1.setDifficulty(ProblemDifficulty.HARD);
        p1.setStatus(ProblemStatus.SOLVED);
        p1.setIsUrgent(false);
        p1.setViewCount(148);
        p1.setSolutionCount(1);
        p1.setAuthor(alex);
        p1.setCategory(backendCat);
        p1.setDomain(techDomain);
        p1.setTags(new HashSet<>(Set.of(javaTag, springTag, jpaTag)));
        p1 = problemRepository.save(p1);

        Solution s1 = new Solution();
        s1.setProblem(p1);
        s1.setAuthor(priya);
        s1.setAuthorType(SolutionAuthorType.HUMAN);
        s1.setContent("""
                Fetch the paginated IDs first using your Specification, then issue a second query using `WHERE p.id IN :ids` with `@EntityGraph(attributePaths = {"author", "category", "domain", "tags"})`.
                Also configure `hibernate.default_batch_fetch_size=25` as a safety net.""");
        s1.setCodeSnippet("""
                @EntityGraph(attributePaths = {"author", "category", "domain", "tags"})
                @Query("SELECT p FROM Problem p WHERE p.id IN :ids")
                List<Problem> findAllWithDetailsByIdIn(@Param("ids") List<Long> ids);""");
        s1.setProgrammingLanguage("Java");
        s1.setUpvoteCount(6);
        s1.setIsAccepted(true);
        s1 = solutionRepository.save(s1);

        p1.setAcceptedSolutionId(s1.getId());
        p1.setSolvedRewardAwarded(true);
        problemRepository.save(p1);
        semanticSearchService.indexProblem(p1);

        reputationService.awardOnce(priya, ReputationReason.ACCEPTED_SOLUTION, "SOLUTION", s1.getId(),
                "Accepted solution for \"" + p1.getTitle() + "\"");
        reputationService.awardOnce(alex, ReputationReason.PROBLEM_SOLVED, "PROBLEM", p1.getId(),
                "Problem marked solved: \"" + p1.getTitle() + "\"");

        // Problem 2 (Tech, In Progress, Urgent)
        Problem p2 = new Problem();
        p2.setTitle("STOMP WebSocket Reconnect Duplicates Subscriptions in React StrictMode");
        p2.setSlug("stomp-websocket-reconnect-react-strictmode");
        p2.setDescription("""
                In React 18 development mode, useEffect mounts twice, which causes @stomp/stompjs to open two sockets or duplicate message handlers when navigating into a live room.
                What is the cleanest teardown pattern with SockJS and JWT headers?""");
        p2.setCodeSnippet("""
                useEffect(() => {
                  const client = new Client({ brokerURL: '/ws' });
                  client.activate();
                  return () => client.deactivate();
                }, [problemId]);""");
        p2.setProgrammingLanguage("TypeScript");
        p2.setContextType(ContextType.CODE);
        p2.setDifficulty(ProblemDifficulty.MEDIUM);
        p2.setStatus(ProblemStatus.IN_PROGRESS);
        p2.setIsUrgent(true);
        p2.setViewCount(94);
        p2.setSolutionCount(1);
        p2.setAuthor(marcus);
        p2.setCategory(frontendCat);
        p2.setDomain(techDomain);
        p2.setTags(new HashSet<>(Set.of(reactTag, tsTag, wsTag)));
        p2 = problemRepository.save(p2);
        semanticSearchService.indexProblem(p2);

        Solution s2 = new Solution();
        s2.setProblem(p2);
        s2.setAuthor(alex);
        s2.setAuthorType(SolutionAuthorType.HUMAN);
        s2.setContent("""
                Guard subscription state inside `useEffect` with an `active` boolean flag, unsubscribe cleanly, and deduplicate incoming messages by `id` in React state.""");
        s2.setProgrammingLanguage("TypeScript");
        s2.setUpvoteCount(3);
        s2.setIsAccepted(false);
        solutionRepository.save(s2);

        // Problem 3 (Business & Operations - AI Drafted)
        Problem p3 = new Problem();
        p3.setTitle("Reducing Customer Onboarding Cycle Time from 14 Days to 48 Hours");
        p3.setSlug("reducing-customer-onboarding-cycle-time");
        p3.setDescription("""
                Our B2B onboarding requires manual legal review, data import, and 3 separate kickoff calls, causing 18% drop-off before activation.
                How can we restructure the handoff workflow and self-serve milestones without losing compliance oversight?""");
        p3.setCodeSnippet("""
                Stage        | Current Time | Owner
                Kickoff      | 3 days       | CSM
                Data Import  | 6 days       | Solutions Eng
                Compliance   | 5 days       | Legal Ops""");
        p3.setProgrammingLanguage("Workflow / Ops");
        p3.setContextType(ContextType.DATA_TABLE);
        p3.setDifficulty(ProblemDifficulty.MEDIUM);
        p3.setStatus(ProblemStatus.OPEN);
        p3.setIsUrgent(false);
        p3.setViewCount(62);
        p3.setSolutionCount(0);
        p3.setAuthor(marcus);
        p3.setDomain(businessDomain);
        p3.setTags(new HashSet<>(Set.of(opsTag)));
        p3 = problemRepository.save(p3);
        aiCopilotService.triageProblem(p3.getId());

        // Problem 4 (Finance - AI Drafted)
        Problem p4 = new Problem();
        p4.setTitle("Modeling SaaS LTV:CAC Sensitivity Under Variable Cloud Inference Costs");
        p4.setSlug("modeling-saas-ltv-cac-inference-costs");
        p4.setDescription("""
                As active users adopt AI co-pilot features, variable inference costs eat into gross margin on lower tiers.
                What formula structure best captures blended gross margin and payback months across usage percentiles?""");
        p4.setCodeSnippet("LTV = (ARPA * GrossMargin_Adjusted) / MonthlyChurnRate");
        p4.setProgrammingLanguage("Financial Model");
        p4.setContextType(ContextType.FORMULA);
        p4.setDifficulty(ProblemDifficulty.HARD);
        p4.setStatus(ProblemStatus.OPEN);
        p4.setIsUrgent(true);
        p4.setViewCount(118);
        p4.setSolutionCount(0);
        p4.setAuthor(admin);
        p4.setDomain(financeDomain);
        p4.setTags(new HashSet<>(Set.of(unitEconTag)));
        p4 = problemRepository.save(p4);
        aiCopilotService.triageProblem(p4.getId());

        // Problem 5 (Engineering & Hardware - Open)
        Problem p5 = new Problem();
        p5.setTitle("Preventing Thermal Throttling on Compact ESP32 Sensor Enclosures");
        p5.setSlug("preventing-thermal-throttling-esp32-enclosure");
        p5.setDescription("""
                Inside an IP65 outdoor enclosure, our ESP32 + LoRa telemetry node drifts +14°C above ambient during 5-minute transmit bursts, skewing onboard BME280 temperature readings.""");
        p5.setProgrammingLanguage("Embedded / CAD");
        p5.setContextType(ContextType.SCENARIO);
        p5.setDifficulty(ProblemDifficulty.MEDIUM);
        p5.setStatus(ProblemStatus.OPEN);
        p5.setIsUrgent(false);
        p5.setViewCount(41);
        p5.setSolutionCount(0);
        p5.setAuthor(priya);
        p5.setDomain(engineeringDomain);
        p5.setCategory(dbCat);
        p5.setTags(new HashSet<>(Set.of(pgTag)));
        p5 = problemRepository.save(p5);
        semanticSearchService.indexProblem(p5);

        // Seed initial discussion messages
        Message m1 = new Message();
        m1.setProblem(p2);
        m1.setSender(marcus);
        m1.setContent("Anyone seeing duplicate messages in dev when StrictMode mounts twice?");
        m1.setMessageType(MessageType.CHAT);
        messageRepository.save(m1);

        Message m2 = new Message();
        m2.setProblem(p2);
        m2.setSender(alex);
        m2.setContent("Yes! Unsubscribe explicitly and return client.deactivate() from the effect cleanup.");
        m2.setMessageType(MessageType.CHAT);
        messageRepository.save(m2);

        Notification n = new Notification();
        n.setRecipient(alex);
        n.setActor(priya);
        n.setType(NotificationType.NEW_SOLUTION);
        n.setTitle("Welcome to Solveon Multi-Domain!");
        n.setMessage("Your JPA N+1 problem was solved by priya_sys (+5 reputation).");
        n.setLinkUrl("/problems/" + p1.getId());
        n.setReferenceId(p1.getId());
        n.setIsRead(false);
        notificationRepository.save(n);

        log.info("Sample multi-domain development data seeded successfully.");
    }

    private User createUser(
            String username, String email, String rawPassword,
            String fullName, String bio, String skills, String primaryDomainSlug, Set<Role> roles) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPassword));
        u.setFullName(fullName);
        u.setBio(bio);
        u.setSkills(skills);
        u.setPrimaryDomainSlug(primaryDomainSlug);
        u.setRoles(new HashSet<>(roles));
        return userRepository.save(u);
    }

    private Tag getOrCreateTag(String name) {
        String slug = name.toLowerCase().replaceAll("[^a-z0-9]+", "-");
        return tagRepository.findBySlug(slug).orElseGet(() -> tagRepository.save(new Tag(name, slug)));
    }
}
