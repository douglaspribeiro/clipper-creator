package com.gazeus.clippercreator.project;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "clip_collections")
public class ClipCollection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "output_path", length = 1024)
    private String outputPath;

    @Column(name = "thumbnail_text", length = 120)
    private String thumbnailText;

    @Column(length = 255)
    private String theme;

    @Column(name = "video_format", length = 20)
    private String videoFormat;

    @Column(name = "duration_total_seconds")
    private Integer durationTotalSeconds;

    @Column(name = "objective_video", columnDefinition = "TEXT")
    private String objectiveVideo;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "initial_hook", columnDefinition = "TEXT")
    private String initialHook;

    @Column(name = "editing_tips", columnDefinition = "TEXT")
    private String editingTips;

    @Column(name = "suggested_caption", columnDefinition = "TEXT")
    private String suggestedCaption;

    @Column(name = "suggested_tags", columnDefinition = "TEXT")
    private String suggestedTags;

    @Column(name = "viral_score")
    private Integer viralScore;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ClipCollection() {
    }

    public ClipCollection(Project project, String name) {
        this.project = project;
        this.name = name;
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

    public Project getProject() {
        return project;
    }

    public String getName() {
        return name;
    }

    public String getOutputPath() {
        return outputPath;
    }

    public String getThumbnailText() {
        return thumbnailText;
    }

    public String getTheme() {
        return theme;
    }

    public String getVideoFormat() {
        return videoFormat;
    }

    public Integer getDurationTotalSeconds() {
        return durationTotalSeconds;
    }

    public String getObjectiveVideo() {
        return objectiveVideo;
    }

    public String getDescription() {
        return description;
    }

    public String getInitialHook() {
        return initialHook;
    }

    public String getEditingTips() {
        return editingTips;
    }

    public String getSuggestedCaption() {
        return suggestedCaption;
    }

    public String getSuggestedTags() {
        return suggestedTags;
    }

    public Integer getViralScore() {
        return viralScore;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void markReady(String outputPath) {
        this.outputPath = outputPath;
    }

    public void clearOutput() {
        this.outputPath = null;
    }

    public void updateGeminiMetadata(String thumbnailText, String theme, String videoFormat,
                                     Integer durationTotalSeconds, String objectiveVideo,
                                     String description, String initialHook, String editingTips,
                                     String suggestedCaption, String suggestedTags, Integer viralScore) {
        this.thumbnailText = thumbnailText;
        this.theme = theme;
        this.videoFormat = videoFormat;
        this.durationTotalSeconds = durationTotalSeconds;
        this.objectiveVideo = objectiveVideo;
        this.description = description;
        this.initialHook = initialHook;
        this.editingTips = editingTips;
        this.suggestedCaption = suggestedCaption;
        this.suggestedTags = suggestedTags;
        this.viralScore = viralScore;
    }
}
