package com.solveon.ai;

import com.solveon.entity.ContextType;
import com.solveon.entity.Domain;
import com.solveon.entity.Problem;
import com.solveon.entity.ProblemDifficulty;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AiIntelligenceTest {

    private final LocalDomainIntelligenceEngine engine = new LocalDomainIntelligenceEngine();

    @Test
    void inferDomainSlug_classifiesAcrossMultiDomainPrompts() {
        assertThat(engine.inferDomainSlug("Spring Boot JPA N+1 SQL error", "Hibernate query bug"))
                .isEqualTo("tech");
        assertThat(engine.inferDomainSlug("SaaS LTV CAC unit economics", "Forecasting gross margin and budget"))
                .isEqualTo("finance");
        assertThat(engine.inferDomainSlug("ESP32 thermal voltage drop", "PCB sensor circuit overheating"))
                .isEqualTo("engineering");
        assertThat(engine.inferDomainSlug("Customer onboarding workflow", "Supply logistics vendor KPI"))
                .isEqualTo("business");
    }

    @Test
    void cosineSimilarity_ranksRelatedTextsHigher() {
        double[] q = engine.embedText("Spring Boot WebSocket JWT authentication");
        double[] related = engine.embedText("Securing STOMP WebSocket handshake with JWT token in Spring");
        double[] unrelated = engine.embedText("Outdoor garden irrigation pipe repair DIY");

        assertThat(engine.cosineSimilarity(q, related))
                .isGreaterThan(engine.cosineSimilarity(q, unrelated));
    }

    @Test
    void buildTriageAndRoomMention_produceDomainAwareOutput() {
        Domain finance = new Domain();
        finance.setSlug("finance");
        finance.setName("Finance & Economics");
        finance.setShortLabel("Finance");

        Problem p = new Problem();
        p.setTitle("SaaS Gross Margin Sensitivity Model");
        p.setDescription("Calculating payback period under variable AI inference costs.");
        p.setContextType(ContextType.FORMULA);
        p.setDifficulty(ProblemDifficulty.HARD);
        p.setDomain(finance);

        var triage = engine.buildTriage(p);
        assertThat(triage.triageSummary()).contains("Finance & Economics").contains("FORMULA");
        assertThat(triage.solutionContent()).contains("Finance");

        String factCheck = engine.answerRoomMention(p, "@solveon fact-check the margin formula", List.of());
        assertThat(factCheck).contains("@solveon Fact-Check");
    }
}
