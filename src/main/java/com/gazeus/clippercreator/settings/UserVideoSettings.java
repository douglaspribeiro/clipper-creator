package com.gazeus.clippercreator.settings;

import com.gazeus.clippercreator.model.User;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "user_video_settings",
        uniqueConstraints = @UniqueConstraint(columnNames = "user_id"))
public class UserVideoSettings {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "download_quality", nullable = false, length = 16)
    private DownloadQuality downloadQuality = DownloadQuality.P720;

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

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected UserVideoSettings() {
    }

    public UserVideoSettings(User user) {
        this.user = user;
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

    public DownloadQuality getDownloadQuality() {
        return downloadQuality;
    }

    public boolean isVerticalEnabled() {
        return verticalEnabled;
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

    public String getVerticalLayersJson() {
        return verticalLayersJson;
    }

    public void updateDownloadQuality(DownloadQuality downloadQuality) {
        this.downloadQuality = downloadQuality;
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
