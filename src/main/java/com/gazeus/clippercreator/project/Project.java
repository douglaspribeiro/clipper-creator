package com.gazeus.clippercreator.project;

import com.gazeus.clippercreator.model.User;
import com.gazeus.clippercreator.settings.LayerSettings;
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

    @Column(name = "source_video_id", length = 32)
    private String sourceVideoId;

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

    @Column(name = "vertical_enabled", nullable = false)
    private boolean verticalEnabled;

    @Column(name = "main_layer_x_percent", nullable = false)
    private int mainLayerXPercent = 0;

    @Column(name = "main_layer_y_percent", nullable = false)
    private int mainLayerYPercent = 0;

    @Column(name = "main_layer_width_percent", nullable = false)
    private int mainLayerWidthPercent = 100;

    @Column(name = "main_layer_height_percent", nullable = false)
    private int mainLayerHeightPercent = 100;

    @Column(name = "camera_layer_x_percent", nullable = false)
    private int cameraLayerXPercent = 64;

    @Column(name = "camera_layer_y_percent", nullable = false)
    private int cameraLayerYPercent = 68;

    @Column(name = "camera_layer_width_percent", nullable = false)
    private int cameraLayerWidthPercent = 32;

    @Column(name = "camera_layer_height_percent", nullable = false)
    private int cameraLayerHeightPercent = 18;

    @Column(name = "vertical_layers_json", columnDefinition = "TEXT")
    private String verticalLayersJson;

    @Column(name = "gemini_video_info_json", columnDefinition = "TEXT")
    private String geminiVideoInfoJson;

    @Column(name = "gemini_ranking_json", columnDefinition = "TEXT")
    private String geminiRankingJson;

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

    public boolean hasSourceForCurrentVideo() {
        return youtubeVideoId != null && youtubeVideoId.equals(sourceVideoId);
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

    public boolean isVerticalEnabled() {
        return verticalEnabled;
    }

    public int getMainLayerXPercent() {
        return mainLayerXPercent;
    }

    public int getMainLayerYPercent() {
        return mainLayerYPercent;
    }

    public int getMainLayerWidthPercent() {
        return mainLayerWidthPercent;
    }

    public int getMainLayerHeightPercent() {
        return mainLayerHeightPercent;
    }

    public int getCameraLayerXPercent() {
        return cameraLayerXPercent;
    }

    public int getCameraLayerYPercent() {
        return cameraLayerYPercent;
    }

    public int getCameraLayerWidthPercent() {
        return cameraLayerWidthPercent;
    }

    public int getCameraLayerHeightPercent() {
        return cameraLayerHeightPercent;
    }

    public String getVerticalLayersJson() {
        return verticalLayersJson;
    }

    public String getGeminiVideoInfoJson() {
        return geminiVideoInfoJson;
    }

    public String getGeminiRankingJson() {
        return geminiRankingJson;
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
        this.sourceVideoId = youtubeVideoId;
    }

    public void markReadyForCleanup() {
        this.status = ProjectStatus.READY;
        this.sourceFileStatus = SourceFileStatus.DELETE_ELIGIBLE;
        this.sourceFileDeleteEligible = true;
    }

    public void markSourceDeleted() {
        this.sourceFileStatus = SourceFileStatus.DELETED;
        this.sourceFileDeleteEligible = false;
        this.videoPath = null;
        this.sourceVideoId = null;
    }

    public void markFailed() {
        this.status = ProjectStatus.FAILED;
    }

    public void updateDetails(String title, String youtubeUrl, String youtubeVideoId) {
        this.title = title;
        this.youtubeUrl = youtubeUrl;
        this.youtubeVideoId = youtubeVideoId;
    }

    public void resetSourceForNewVideo() {
        this.status = ProjectStatus.PENDING;
        this.sourceFileStatus = SourceFileStatus.NOT_DOWNLOADED;
        this.sourceFileDeleteEligible = false;
        this.videoPath = null;
        this.sourceVideoId = null;
    }

    public void updateGeminiAnalysis(String videoInfoJson, String rankingJson) {
        this.geminiVideoInfoJson = videoInfoJson;
        this.geminiRankingJson = rankingJson;
    }

    public LayerSettings layerSettings() {
        return new LayerSettings(
                mainLayerXPercent,
                mainLayerYPercent,
                mainLayerWidthPercent,
                mainLayerHeightPercent,
                cameraLayerXPercent,
                cameraLayerYPercent,
                cameraLayerWidthPercent,
                cameraLayerHeightPercent
        );
    }

    public void updateVerticalSettings(boolean verticalEnabled, LayerSettings layers) {
        updateVerticalSettings(verticalEnabled, layers, null);
    }

    public void updateVerticalSettings(boolean verticalEnabled, LayerSettings layers, String verticalLayersJson) {
        this.verticalEnabled = verticalEnabled;
        this.mainLayerXPercent = layers.mainX();
        this.mainLayerYPercent = layers.mainY();
        this.mainLayerWidthPercent = layers.mainWidth();
        this.mainLayerHeightPercent = layers.mainHeight();
        this.cameraLayerXPercent = layers.cameraX();
        this.cameraLayerYPercent = layers.cameraY();
        this.cameraLayerWidthPercent = layers.cameraWidth();
        this.cameraLayerHeightPercent = layers.cameraHeight();
        this.verticalLayersJson = verticalLayersJson;
    }
}
