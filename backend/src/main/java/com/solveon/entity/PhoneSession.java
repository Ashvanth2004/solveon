package com.solveon.entity;

import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

@Entity
@Table(name = "phone_sessions")
@EntityListeners(AuditingEntityListener.class)
public class PhoneSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "phone_number", nullable = false, unique = true, length = 30)
    private String phoneNumber;

    @Column(name = "display_name", length = 120)
    private String displayName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "synced_to_sheet", nullable = false)
    private Boolean syncedToSheet = false;

    @Column(name = "sheet_sync_status", length = 255)
    private String sheetSyncStatus;

    @Column(name = "last_seen_at", nullable = false)
    private Instant lastSeenAt = Instant.now();

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Boolean getSyncedToSheet() { return syncedToSheet; }
    public void setSyncedToSheet(Boolean syncedToSheet) { this.syncedToSheet = syncedToSheet; }
    public String getSheetSyncStatus() { return sheetSyncStatus; }
    public void setSheetSyncStatus(String sheetSyncStatus) { this.sheetSyncStatus = sheetSyncStatus; }
    public Instant getLastSeenAt() { return lastSeenAt; }
    public void setLastSeenAt(Instant lastSeenAt) { this.lastSeenAt = lastSeenAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
