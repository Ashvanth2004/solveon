package com.solveon.controller;

import com.solveon.ai.InternetResearchService;
import com.solveon.ai.InternetResearchService.WebSource;
import com.solveon.ai.LocalDomainIntelligenceEngine;
import com.solveon.ai.OllamaClient;
import com.solveon.dto.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/ai")
public class AiChatController {

    private final OllamaClient ollamaClient;
    private final LocalDomainIntelligenceEngine localEngine;
    private final InternetResearchService internetResearchService;

    public AiChatController(
            OllamaClient ollamaClient,
            LocalDomainIntelligenceEngine localEngine,
            InternetResearchService internetResearchService) {
        this.ollamaClient = ollamaClient;
        this.localEngine = localEngine;
        this.internetResearchService = internetResearchService;
    }

    @PostMapping("/chat")
    public ApiResponse<AiChatResponse> chat(@Valid @RequestBody AiChatRequest request) {
        String domain = (request.domainSlug() != null && !request.domainSlug().isBlank() && !"all".equalsIgnoreCase(request.domainSlug()))
                ? request.domainSlug().trim().toLowerCase()
                : localEngine.inferDomainSlug(request.message(), request.message());

        boolean useWeb = request.searchWeb() == null || Boolean.TRUE.equals(request.searchWeb());
        List<WebSource> sources = useWeb
                ? internetResearchService.searchInternet(request.message(), domain)
                : List.of();

        String webContext = sources.isEmpty()
                ? "No live external snippets fetched."
                : sources.stream()
                        .map(s -> "- [" + s.provider() + "] " + s.title() + ": " + s.snippet())
                        .collect(Collectors.joining("\n"));

        String prompt = String.format(
                "You are Solveon AI (domain: %s). Combine your own knowledge with these live internet findings to give a clear, practical solution:\n\nLive Internet Context:\n%s\n\nUser Question:\n%s",
                domain,
                webContext,
                request.message().trim()
        );

        Optional<String> ollamaReply = ollamaClient.generate(prompt);
        String reply = ollamaReply.orElseGet(() -> localEngine.synthesizeInternetAnswer(request.message(), domain, sources));
        String modelUsed = ollamaReply.isPresent()
                ? (sources.isEmpty() ? "ollama" : "ollama + live-web")
                : (sources.isEmpty() ? "solveon-knowledge" : "solveon-knowledge + live-web");

        return ApiResponse.ok(new AiChatResponse(
                reply,
                domain,
                modelUsed,
                sources.size(),
                sources,
                Instant.now()
        ));
    }

    public record AiChatRequest(
            @NotBlank(message = "Message cannot be empty")
            @Size(max = 4000, message = "Message cannot exceed 4000 characters")
            String message,
            String domainSlug,
            Boolean searchWeb
    ) {}

    public record AiChatResponse(
            String reply,
            String domainSlug,
            String modelUsed,
            int webAnalyzedCount,
            List<WebSource> sources,
            Instant timestamp
    ) {}
}
