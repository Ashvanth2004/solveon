package com.solveon.ai;

import com.solveon.entity.ContextType;
import com.solveon.entity.Problem;
import com.solveon.entity.ProblemDifficulty;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Deterministic, zero-cost local multi-domain intelligence and vector embedding engine.
 * Acts as an automatic fallback when local Ollama is offline or unconfigured.
 */
@Component
public class LocalDomainIntelligenceEngine {

    private static final int EMBEDDING_DIM = 64;

    private static final Map<String, List<String>> DOMAIN_KEYWORDS = Map.of(
            "tech", List.of("java", "spring", "react", "typescript", "sql", "postgres", "api", "docker", "websocket", "bug", "error", "code", "jwt", "jpa", "css"),
            "business", List.of("operations", "supply", "workflow", "revenue", "churn", "gtm", "sales", "kpi", "process", "logistics", "vendor", "onboarding"),
            "engineering", List.of("circuit", "cad", "torque", "thermal", "sensor", "pcb", "voltage", "iot", "embedded", "mechanical", "firmware", "pwm"),
            "finance", List.of("roi", "cashflow", "ebitda", "margin", "portfolio", "valuation", "pricing", "forecast", "budget", "npv", "irr", "tax"),
            "science", List.of("hypothesis", "experiment", "physics", "chemistry", "biology", "equation", "matrix", "integral", "regression", "assay", "p-value"),
            "design", List.of("ux", "ui", "figma", "typography", "accessibility", "contrast", "wireframe", "layout", "usability", "prototype", "spacing"),
            "general", List.of("home", "diy", "schedule", "habit", "repair", "travel", "organize", "cooking", "study", "plan")
    );

    public double[] embedText(String text) {
        double[] vec = new double[EMBEDDING_DIM];
        if (text == null || text.isBlank()) {
            return vec;
        }
        String normalized = text.toLowerCase().replaceAll("[^a-z0-9\\s]", " ");
        String[] tokens = normalized.trim().split("\\s+");

        for (String token : tokens) {
            if (token.length() < 2) continue;
            int idx1 = Math.floorMod(token.hashCode(), EMBEDDING_DIM);
            vec[idx1] += 1.0;

            // Character trigram hashing captures morphological similarity (e.g. websocket vs websockets)
            for (int i = 0; i <= token.length() - 3; i++) {
                String tri = token.substring(i, i + 3);
                int idx2 = Math.floorMod(tri.hashCode(), EMBEDDING_DIM);
                vec[idx2] += 0.35;
            }
        }

        double norm = 0.0;
        for (double v : vec) norm += v * v;
        norm = Math.sqrt(norm);
        if (norm > 0.0) {
            for (int i = 0; i < vec.length; i++) {
                vec[i] /= norm;
            }
        }
        return vec;
    }

    public double cosineSimilarity(double[] a, double[] b) {
        if (a == null || b == null || a.length == 0 || a.length != b.length) return 0.0;
        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        if (normA == 0.0 || normB == 0.0) return 0.0;
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    public String inferDomainSlug(String title, String description) {
        String text = ((title != null ? title : "") + " " + (description != null ? description : "")).toLowerCase();
        String bestDomain = "tech";
        int bestScore = 0;

        for (Map.Entry<String, List<String>> entry : DOMAIN_KEYWORDS.entrySet()) {
            int score = 0;
            for (String kw : entry.getValue()) {
                if (text.contains(kw)) score++;
            }
            if (score > bestScore) {
                bestScore = score;
                bestDomain = entry.getKey();
            }
        }
        return bestDomain;
    }

    public TriageResult buildTriage(Problem problem) {
        String domainName = problem.getDomain() != null ? problem.getDomain().getName() : "Multi-Domain";
        String domainSlug = problem.getDomain() != null ? problem.getDomain().getSlug() : inferDomainSlug(problem.getTitle(), problem.getDescription());
        ContextType ctx = problem.getContextType() != null ? problem.getContextType() : ContextType.CODE;
        ProblemDifficulty diff = problem.getDifficulty() != null ? problem.getDifficulty() : ProblemDifficulty.MEDIUM;

        String summary = String.format(
                "AI Triage [%s • %s • %s]: Identified key constraints around \"%s\". Recommended human expert verification.",
                domainName, diff.name(), ctx.name(), shorten(problem.getTitle(), 90)
        );

        String draftContent = switch (domainSlug) {
            case "business" -> """
                    **Solveon AI Co-Pilot — Business & Operations Analysis**
                    1. **Root Bottleneck**: Isolate the primary constraint (handoff latency, ownership ambiguity, or unit cost leakage) described in this scenario.
                    2. **Action Plan**: Define 1 measurable leading indicator, pilot a 14-day workflow change with a small cohort, and establish an automated weekly review cadence.
                    3. **Verification Needed**: Have a Business domain expert validate assumptions against your team's current operational capacity.""";
            case "finance" -> """
                    **Solveon AI Co-Pilot — Finance & Economics Draft**
                    1. **Model Structure**: Separate fixed vs. variable drivers and run sensitivity bounds (±15%) on your primary assumption.
                    2. **Risk Check**: Validate gross margin, payback period, and working-capital timing before committing capital.
                    3. **Next Step**: Share target horizon or baseline figures in Live Collaboration for a precise formula check.""";
            case "engineering" -> """
                    **Solveon AI Co-Pilot — Engineering & Hardware Analysis**
                    1. **System Isolation**: Verify boundary conditions (power rail stability, thermal dissipation, tolerances, and signal integrity) before adjusting control logic.
                    2. **Diagnostic Step**: Capture baseline measurements under peak load and compare against rated datasheet limits.
                    3. **Safety Note**: Confirm fail-safe states before deploying hardware/firmware revisions.""";
            case "science" -> """
                    **Solveon AI Co-Pilot — Science & Methodology Draft**
                    1. **Experimental Control**: Check confounding variables, sample independence, and unit consistency across your equations/observations.
                    2. **Validation Path**: Test edge-case boundary conditions and confirm statistical power before drawing conclusions.""";
            case "design" -> """
                    **Solveon AI Co-Pilot — Design & Product Draft**
                    1. **Hierarchy & Clarity**: Anchor the user's primary action above the fold, maintain >=4.5:1 contrast, and reduce cognitive load on secondary controls.
                    2. **Validation**: Prototype two variants and run a quick 5-user task-completion check.""";
            case "general" -> """
                    **Solveon AI Co-Pilot — Practical Action Plan**
                    1. **Immediate Step**: Break the issue into reversible checkpoints, verify tools/inputs required, and eliminate the simplest failure mode first.
                    2. **Community Input**: Invite peers in the Live Collaboration panel to share alternative approaches.""";
            default -> """
                    **Solveon AI Co-Pilot — Technical Root-Cause & Draft Fix**
                    1. **Root-Cause Hypothesis**: Check resource lifecycle, boundary validation, and query/state synchronization around the reported component.
                    2. **Recommended Fix**: Isolate the failing unit with a minimal reproducible test, apply explicit bounds/transactional guards, and verify under concurrency.
                    3. **Human Verification**: A domain expert can review and verify this AI draft for +10 bonus reputation.""";
        };

        String draftCode = ctx == ContextType.CODE
                ? """
                  // AI Draft Checklist:
                  // 1. Add targeted logging/metrics around the failing boundary
                  // 2. Enforce idempotency & explicit error handling
                  // 3. Verify with an automated unit/integration test"""
                : null;

        return new TriageResult(summary, draftContent, draftCode);
    }

    public String answerRoomMention(Problem problem, String prompt, List<String> recentLines) {
        String domainLabel = problem.getDomain() != null ? problem.getDomain().getShortLabel() : "General";
        String cleanPrompt = prompt.replaceAll("(?i)@solveon", "").trim();
        String lower = cleanPrompt.toLowerCase();

        if (lower.contains("summar")) {
            return String.format(
                    "@solveon Summary [%s]: Discussion covers \"%s\" (%d recent messages). Key next move: align on the reproducible constraint and test the proposed fix.",
                    domainLabel, shorten(problem.getTitle(), 70), recentLines.size()
            );
        }
        if (lower.contains("plan") || lower.contains("step")) {
            return String.format(
                    "@solveon Action Plan [%s]: 1) Reproduce the core symptom in isolation; 2) Apply the top-voted hypothesis; 3) Confirm edge cases and mark the accepted solution to close the loop.",
                    domainLabel
            );
        }
        if (lower.contains("fact") || lower.contains("check") || lower.contains("verify")) {
            return String.format(
                    "@solveon Fact-Check [%s]: Cross-check assumptions in \"%s\" against measurable constraints, boundary conditions, and domain invariants before marking the solution verified.",
                    domainLabel, shorten(problem.getTitle(), 65)
            );
        }
        return String.format(
                "@solveon Co-Pilot [%s]: Regarding \"%s\" — focus on validating the core input assumptions, testing one change at a time, and documenting the verified outcome as a solution.",
                domainLabel, cleanPrompt.isBlank() ? shorten(problem.getTitle(), 60) : shorten(cleanPrompt, 80)
        );
    }

    public String chatDirectly(String userMessage, String domainSlug) {
        String effectiveDomain = (domainSlug != null && !domainSlug.isBlank() && !"all".equalsIgnoreCase(domainSlug))
                ? domainSlug.trim().toLowerCase()
                : inferDomainSlug(userMessage, userMessage);
        String msg = userMessage != null ? userMessage.trim() : "";
        String lower = msg.toLowerCase();

        if (lower.matches("^(hi|hello|hey|hii|yo|good\\s+(morning|afternoon|evening)).*")) {
            return """
                    Hello! I'm **Solveon AI**, your multi-domain problem-solving assistant.
                    Ask me anything across **Software & IT, Business, Engineering, Finance, Science, Design, or Everyday DIY**—or switch to **Room Chat** to collaborate live with human solvers.""";
        }

        return switch (effectiveDomain) {
            case "tech" -> String.format("""
                    **Solveon AI [Software & IT]** — Analysis for *"%s"*:
                    1. **Diagnose First**: Reproduce the issue in isolation, inspect logs/network status codes, and verify environment configuration & dependency versions.
                    2. **Clean Fix Pattern**: Guard null/async boundaries, enforce explicit timeouts/retries, and keep database queries batched (`@EntityGraph` or `JOIN FETCH`) to avoid N+1 bottlenecks.
                    3. **Verify**: Add a focused unit/integration test covering the failing edge case. Want me to draft code or turn this into a community problem?""", shorten(msg, 90));
            case "business" -> String.format("""
                    **Solveon AI [Business & Operations]** — Breakdown for *"%s"*:
                    1. **Identify the Constraint**: Map each handoff step and measure where cycle time or conversion drops off most sharply.
                    2. **Quick Win (14-Day Pilot)**: Automate repetitive intake checks, assign a single clear owner per stage, and track one leading KPI daily.
                    3. **Scale Safely**: Document the playbook before rolling out across teams.""", shorten(msg, 90));
            case "finance" -> String.format("""
                    **Solveon AI [Finance & Economics]** — Guidance for *"%s"*:
                    1. **Separate Drivers**: Split fixed overhead from variable unit costs and model best/base/worst-case sensitivity (±15%%).
                    2. **Key Ratios**: Verify gross margin, CAC payback period, and cash-conversion cycle timing before committing budget.
                    3. **Next Step**: Share your baseline numbers if you'd like a structured formula.""", shorten(msg, 90));
            case "engineering" -> String.format("""
                    **Solveon AI [Engineering & Hardware]** — Diagnostic for *"%s"*:
                    1. **Boundary Check**: Measure power rails, thermal rise, tolerances, and signal noise under peak load against component ratings.
                    2. **Isolation**: Test subsystem-by-subsystem before modifying control firmware or mechanical geometry.
                    3. **Safety**: Validate fail-safe defaults prior to continuous operation.""", shorten(msg, 90));
            case "science" -> String.format("""
                    **Solveon AI [Science & Education]** — Approach for *"%s"*:
                    1. **Control & Units**: Confirm dimensional consistency, baseline controls, and potential confounding variables.
                    2. **Validation**: Check edge cases and statistical significance before finalizing conclusions.""", shorten(msg, 90));
            case "design" -> String.format("""
                    **Solveon AI [Design & Product]** — UX Critique for *"%s"*:
                    1. **Hierarchy**: Keep the primary user goal visible above the fold with clear visual contrast (>=4.5:1) and minimal friction.
                    2. **Validation**: Test two lightweight variants with 3–5 target users and measure time-to-first-action.""", shorten(msg, 90));
            default -> String.format("""
                    **Solveon AI [Multi-Domain Assistant]** — Action Plan for *"%s"*:
                    1. **Clarify the Goal**: Break the problem into small, reversible steps and list the constraints you must satisfy.
                    2. **First Move**: Eliminate the simplest failure cause first, test one variable at a time, and log what changes.
                    3. **Collaborate**: If you'd like human specialists to chime in too, click **Post Problem** to publish this directly to the community feed.""", shorten(msg, 90));
        };
    }

    public String synthesizeInternetAnswer(
            String userMessage,
            String domainSlug,
            List<InternetResearchService.WebSource> webSources) {
        String baseSolution = chatDirectly(userMessage, domainSlug);
        if (webSources == null || webSources.isEmpty()) {
            return baseSolution;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("**Live Internet Findings** (analyzed ").append(webSources.size()).append(" web sources):\n");
        int idx = 1;
        for (InternetResearchService.WebSource src : webSources) {
            if (idx > 3) break;
            sb.append(idx++).append(". **").append(src.title()).append("** (").append(src.provider()).append("): ")
              .append(shorten(src.snippet(), 200)).append("\n");
        }
        sb.append("\n").append(baseSolution);
        return sb.toString();
    }

    public List<String> suggestSkillTags(String title, String description, String domainSlug) {
        String text = ((title != null ? title : "") + " " + (description != null ? description : "")).toLowerCase();
        List<String> suggested = new ArrayList<>();
        List<String> candidates = DOMAIN_KEYWORDS.getOrDefault(domainSlug != null ? domainSlug : "tech", List.of());
        for (String kw : candidates) {
            if (text.contains(kw) && !suggested.contains(kw)) {
                suggested.add(kw);
                if (suggested.size() >= 3) break;
            }
        }
        if (suggested.isEmpty() && domainSlug != null && !domainSlug.isBlank()) {
            suggested.add(domainSlug);
        }
        return suggested;
    }

    private String shorten(String text, int max) {
        if (text == null) return "";
        return text.length() <= max ? text : text.substring(0, max - 3) + "...";
    }

    public record TriageResult(String triageSummary, String solutionContent, String codeSnippet) {}
}
