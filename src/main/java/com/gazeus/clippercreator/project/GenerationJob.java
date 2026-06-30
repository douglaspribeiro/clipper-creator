package com.gazeus.clippercreator.project;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "generation_jobs")
public class GenerationJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(name = "clip_id")
    private Long clipId;

    @Column(name = "user_email", nullable = false, length = 320)
    private String userEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private GenerationJobType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private GenerationJobStatus status;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(name = "current_clip_id")
    private Long currentClipId;

    @Column(columnDefinition = "TEXT")
    private String error;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected GenerationJob() {
    }

    public GenerationJob(Long projectId, Long clipId, String userEmail, GenerationJobType type, String message) {
        this.projectId = projectId;
        this.clipId = clipId;
        this.userEmail = userEmail;
        this.type = type;
        this.status = GenerationJobStatus.QUEUED;
        this.message = message;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getProjectId() {
        return projectId;
    }

    public Long getClipId() {
        return clipId;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public GenerationJobType getType() {
        return type;
    }

    public GenerationJobStatus getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    public Long getCurrentClipId() {
        return currentClipId;
    }

    public String getError() {
        return error;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void markQueued(String message) {
        this.status = GenerationJobStatus.QUEUED;
        this.message = message;
        this.currentClipId = null;
        this.error = null;
    }

    public void markRunning(String message, Long currentClipId) {
        this.status = GenerationJobStatus.RUNNING;
        this.message = message;
        this.currentClipId = currentClipId;
    }

    public void markCompleted(String message) {
        this.status = GenerationJobStatus.COMPLETED;
        this.message = message;
        this.currentClipId = null;
        this.error = null;
    }

    public void markFailed(String error) {
        this.status = GenerationJobStatus.FAILED;
        this.message = "Geracao falhou";
        this.currentClipId = null;
        this.error = error;
    }
}
