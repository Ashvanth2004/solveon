package com.solveon.service;

import com.solveon.entity.PhoneSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.Map;

@Service
public class GoogleSheetsSyncService {

    private static final Logger log = LoggerFactory.getLogger(GoogleSheetsSyncService.class);

    private volatile String webhookUrl;
    private volatile String spreadsheetUrl;
    private final RestClient restClient;

    public GoogleSheetsSyncService(
            @Value("${app.google-sheets.webhook-url:}") String webhookUrl,
            @Value("${app.google-sheets.spreadsheet-url:}") String spreadsheetUrl) {
        this.webhookUrl = webhookUrl != null ? webhookUrl.trim() : "";
        this.spreadsheetUrl = spreadsheetUrl != null ? spreadsheetUrl.trim() : "";
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(4000);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    public boolean isConfigured() {
        return webhookUrl != null && !webhookUrl.isBlank();
    }

    public String getWebhookUrl() {
        return webhookUrl;
    }

    public String getSpreadsheetUrl() {
        return spreadsheetUrl;
    }

    public void updateConfig(String newWebhookUrl, String newSpreadsheetUrl) {
        if (newWebhookUrl != null) {
            this.webhookUrl = newWebhookUrl.trim();
        }
        if (newSpreadsheetUrl != null) {
            this.spreadsheetUrl = newSpreadsheetUrl.trim();
        }
    }

    public SyncResult syncPhoneEntry(PhoneSession session) {
        if (!isConfigured()) {
            return new SyncResult(false, "Saved locally (connect Google Sheet URL to sync rows automatically)");
        }
        try {
            restClient.post()
                    .uri(webhookUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "phoneNumber", session.getPhoneNumber(),
                            "displayName", session.getDisplayName() != null ? session.getDisplayName() : "",
                            "username", session.getUser() != null ? session.getUser().getUsername() : "",
                            "timestamp", Instant.now().toString(),
                            "source", "Solveon"
                    ))
                    .retrieve()
                    .toBodilessEntity();
            return new SyncResult(true, "Synced to Google Sheet at " + Instant.now());
        } catch (Exception ex) {
            log.warn("Google Sheet webhook sync failed: {}", ex.getMessage());
            return new SyncResult(false, "Saved locally (Google Sheet sync error: " + ex.getMessage() + ")");
        }
    }

    public record SyncResult(boolean synced, String statusMessage) {}
}
