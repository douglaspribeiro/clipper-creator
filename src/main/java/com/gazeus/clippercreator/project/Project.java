package com.gazeus.clippercreator.project;

import com.gazeus.clippercreator.model.User;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "projects")
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String title;

    @Column(name = "youtube_url", nullable = false, length = 2048)
    private String youtubeUrl;

    @Column(name = "youtube_video_id", length = 32)
    private String youtubeVideoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ProjectStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_file_status", nullable = false, length = 32)
    private SourceFileStatus sourceFileStatus;

    @Column(name = "source_file_delete_eligible", nullable = false)
    private boolean sourceFileDeleteEligible;

    @Column(name = "video_path", length = 1024)
    private String videoPath;

    @Column(name = "thumbnail_path", length = 1024)
    private String thumbnailPath;

    @Column(name = "duration_seconds")
    private Long durationSeconds;

    @Column(length = 32)
    private String resolution;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Project() {
    }

    public Project(User user, String title, String youtubeUrl, String youtubeVideoId) {
        this.user = user;
        this.title = title;
        this.youtubeUrl = youtubeUrl;
        this.youtubeVideoId = youtubeVideoId;
        this.status = ProjectStatus.PENDING;
        this.sourceFileStatus = SourceFileStatus.NOT_DOWNLOADED;
        this.sourceFileDeleteEligible = false;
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

    public User getUser() {
        return user;
    }

    public String getTitle() {
        return title;
    }

    public String getYoutubeUrl() {
        return youtubeUrl;
    }

    public String getYoutubeVideoId() {
        return youtubeVideoId;
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public SourceFileStatus getSourceFileStatus() {
        return sourceFileStatus;
    }

    public boolean isSourceFileDeleteEligible() {
        return sourceFileDeleteEligible;
    }

    public String getVideoPath() {
        return videoPath;
    }

    public String getThumbnailPath() {
        return thumbnailPath;
    }

    public Long getDurationSeconds() {
        return durationSeconds;
    }

    public String getResolution() {
        return resolution;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void markDownloading(String videoPath) {
        this.status = ProjectStatus.DOWNLOADING;
        this.sourceFileStatus = SourceFileStatus.DOWNLOADING;
        this.sourceFileDeleteEligible = false;
        this.videoPath = videoPath;
    }

    public void markSourceDownloaded(String videoPath) {
        this.sourceFileStatus = SourceFileStatus.DOWNLOADED;
        this.sourceFileDeleteEligible = false;
        this.videoPath = videoPath;
    }

    public void markReadyForCleanup() {
        this.status = ProjectStatus.READY;
        this.sourceFileStatus = SourceFileStatus.DELETE_ELIGIBLE;
        this.sourceFileDeleteEligible = true;
    }

    public void markFailed() {
        this.status = ProjectStatus.FAILED;
    }

    public void updateDetails(String title, String youtubeUrl, String youtubeVideoId) {
        this.title = title;
        this.youtubeUrl = youtubeUrl;
        this.youtubeVideoId = youtubeVideoId;
    }
}
