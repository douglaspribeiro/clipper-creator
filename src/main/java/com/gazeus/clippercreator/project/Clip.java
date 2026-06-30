package com.gazeus.clippercreator.project;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "clips")
public class Clip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "editing_tips", columnDefinition = "TEXT")
    private String editingTips;

    @Column(name = "start_seconds", nullable = false)
    private Integer startSeconds;

    @Column(name = "end_seconds", nullable = false)
    private Integer endSeconds;

    @Enumerated(EnumType.STRING)
    @Column(name = "clip_type", nullable = false, length = 32)
    private ClipType clipType = ClipType.INDIVIDUAL;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "collection_id")
    private ClipCollection collection;

    @Column(name = "collection_order")
    private Integer collectionOrder;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ClipStatus status;

    @Column(name = "output_path", length = 1024)
    private String outputPath;

    @Column(name = "vertical_output_path", length = 1024)
    private String verticalOutputPath;

    @Column(name = "vertical_enabled")
    private Boolean verticalEnabled;

    @Column(name = "vertical_layers_json", columnDefinition = "TEXT")
    private String verticalLayersJson;

    @Column(name = "generated_file_keep", nullable = false)
    private boolean generatedFileKeep = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Clip() {
    }

    public Clip(Project project, String title, String description, String editingTips,
                Integer startSeconds, Integer endSeconds) {
        this.project = project;
        this.title = title;
        this.description = description;
        this.editingTips = editingTips;
        this.startSeconds = startSeconds;
        this.endSeconds = endSeconds;
        this.status = ClipStatus.CREATED;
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

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getEditingTips() {
        return editingTips;
    }

    public Integer getStartSeconds() {
        return startSeconds;
    }

    public Integer getEndSeconds() {
        return endSeconds;
    }

    public ClipType getClipType() {
        return clipType;
    }

    public ClipCollection getCollection() {
        return collection;
    }

    public Integer getCollectionOrder() {
        return collectionOrder;
    }

    public boolean isCollectionItem() {
        return clipType == ClipType.COLLECTION_ITEM;
    }

    public ClipStatus getStatus() {
        return status;
    }

    public String getOutputPath() {
        return outputPath;
    }

    public String getVerticalOutputPath() {
        return verticalOutputPath;
    }

    public Boolean getVerticalEnabled() {
        return verticalEnabled;
    }

    public String getVerticalLayersJson() {
        return verticalLayersJson;
    }

    public boolean isGeneratedFileKeep() {
        return generatedFileKeep;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void markExporting() {
        this.status = ClipStatus.EXPORTING;
    }

    public void markReady(String outputPath) {
        this.status = ClipStatus.READY;
        this.outputPath = outputPath;
        this.generatedFileKeep = true;
    }

    public void markVerticalReady(String verticalOutputPath) {
        this.verticalOutputPath = verticalOutputPath;
    }

    public void updateVerticalLayout(Boolean verticalEnabled, String verticalLayersJson) {
        this.verticalEnabled = verticalEnabled;
        this.verticalLayersJson = verticalLayersJson;
        this.verticalOutputPath = null;
        if (this.outputPath != null) {
            this.status = ClipStatus.READY;
        }
    }

    public boolean hasVerticalLayoutOverride() {
        return verticalEnabled != null || verticalLayersJson != null;
    }

    public void markFailed() {
        this.status = ClipStatus.FAILED;
    }

    public void markGeneratedFileKept() {
        this.generatedFileKeep = true;
    }

    public void clearGeneratedFile() {
        this.status = ClipStatus.CREATED;
        this.outputPath = null;
        this.verticalOutputPath = null;
        this.generatedFileKeep = false;
    }

    public void updateDetails(String title, String description, String editingTips,
                              Integer startSeconds, Integer endSeconds) {
        updateDetails(title, description, editingTips, startSeconds, endSeconds, ClipType.INDIVIDUAL, null, null);
    }

    public void updateDetails(String title, String description, String editingTips,
                              Integer startSeconds, Integer endSeconds, ClipType clipType,
                              ClipCollection collection, Integer collectionOrder) {
        this.title = title;
        this.description = description;
        this.editingTips = editingTips;
        this.startSeconds = startSeconds;
        this.endSeconds = endSeconds;
        this.clipType = clipType;
        this.collection = collection;
        this.collectionOrder = collectionOrder;
        this.status = ClipStatus.CREATED;
        this.outputPath = null;
        this.verticalOutputPath = null;
        this.generatedFileKeep = true;
    }
}
