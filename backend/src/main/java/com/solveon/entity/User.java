package com.solveon.entity;

import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
@EntityListeners(AuditingEntityListener.class)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "full_name", length = 120)
    private String fullName;

    @Column(columnDefinition = "TEXT")
    private String bio;

    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;

    @Column(length = 500)
    private String skills;

    @Column(name = "reputation_points", nullable = false)
    private Integer reputationPoints = 0;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(name = "is_suspended", nullable = false)
    private Boolean isSuspended = false;

    @Column(name = "suspended_reason", length = 500)
    private String suspendedReason;

    @Column(name = "theme_preference", nullable = false, length = 20)
    private String themePreference = "dark";

    @Column(name = "notify_solutions", nullable = false)
    private Boolean notifySolutions = true;

    @Column(name = "notify_comments", nullable = false)
    private Boolean notifyComments = true;

    @Column(name = "notify_messages", nullable = false)
    private Boolean notifyMessages = true;

    @Column(name = "notify_upvotes", nullable = false)
    private Boolean notifyUpvotes = true;

    @Column(name = "primary_domain_slug", length = 50)
    private String primaryDomainSlug = "tech";

    @Column(name = "ai_auto_triage", nullable = false)
    private Boolean aiAutoTriage = true;

    @Column(name = "phone_number", unique = true, length = 30)
    private String phoneNumber;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "user_roles",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> roles = new HashSet<>();

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
    public String getSkills() { return skills; }
    public void setSkills(String skills) { this.skills = skills; }
    public Integer getReputationPoints() { return reputationPoints; }
    public void setReputationPoints(Integer reputationPoints) { this.reputationPoints = reputationPoints; }
    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }
    public Boolean getIsSuspended() { return isSuspended; }
    public void setIsSuspended(Boolean isSuspended) { this.isSuspended = isSuspended; }
    public String getSuspendedReason() { return suspendedReason; }
    public void setSuspendedReason(String suspendedReason) { this.suspendedReason = suspendedReason; }
    public String getThemePreference() { return themePreference; }
    public void setThemePreference(String themePreference) { this.themePreference = themePreference; }
    public Boolean getNotifySolutions() { return notifySolutions; }
    public void setNotifySolutions(Boolean notifySolutions) { this.notifySolutions = notifySolutions; }
    public Boolean getNotifyComments() { return notifyComments; }
    public void setNotifyComments(Boolean notifyComments) { this.notifyComments = notifyComments; }
    public Boolean getNotifyMessages() { return notifyMessages; }
    public void setNotifyMessages(Boolean notifyMessages) { this.notifyMessages = notifyMessages; }
    public Boolean getNotifyUpvotes() { return notifyUpvotes; }
    public void setNotifyUpvotes(Boolean notifyUpvotes) { this.notifyUpvotes = notifyUpvotes; }
    public String getPrimaryDomainSlug() { return primaryDomainSlug; }
    public void setPrimaryDomainSlug(String primaryDomainSlug) { this.primaryDomainSlug = primaryDomainSlug; }
    public Boolean getAiAutoTriage() { return aiAutoTriage; }
    public void setAiAutoTriage(Boolean aiAutoTriage) { this.aiAutoTriage = aiAutoTriage; }
    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
    public Set<Role> getRoles() { return roles; }
    public void setRoles(Set<Role> roles) { this.roles = roles; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
