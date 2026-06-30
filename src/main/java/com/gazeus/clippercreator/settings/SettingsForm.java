package com.gazeus.clippercreator.settings;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class SettingsForm {

    @NotNull
    private DownloadQuality downloadQuality = DownloadQuality.P720;

    private boolean instagramEnabled;

    @Size(max = 120)
    private String instagramDisplayName;

    private boolean youtubeEnabled;

    @Size(max = 120)
    private String youtubeDisplayName;

    @Size(max = 512)
    private String youtubeClientId;

    @Size(max = 512)
    private String youtubeClientSecret;

    private boolean tiktokEnabled;

    @Size(max = 120)
    private String tiktokDisplayName;

    public DownloadQuality getDownloadQuality() {
        return downloadQuality;
    }

    public void setDownloadQuality(DownloadQuality downloadQuality) {
        this.downloadQuality = downloadQuality;
    }

    public boolean isInstagramEnabled() {
        return instagramEnabled;
    }

    public void setInstagramEnabled(boolean instagramEnabled) {
        this.instagramEnabled = instagramEnabled;
    }

    public String getInstagramDisplayName() {
        return instagramDisplayName;
    }

    public void setInstagramDisplayName(String instagramDisplayName) {
        this.instagramDisplayName = instagramDisplayName;
    }

    public boolean isYoutubeEnabled() {
        return youtubeEnabled;
    }

    public void setYoutubeEnabled(boolean youtubeEnabled) {
        this.youtubeEnabled = youtubeEnabled;
    }

    public String getYoutubeDisplayName() {
        return youtubeDisplayName;
    }

    public void setYoutubeDisplayName(String youtubeDisplayName) {
        this.youtubeDisplayName = youtubeDisplayName;
    }

    public String getYoutubeClientId() {
        return youtubeClientId;
    }

    public void setYoutubeClientId(String youtubeClientId) {
        this.youtubeClientId = youtubeClientId;
    }

    public String getYoutubeClientSecret() {
        return youtubeClientSecret;
    }

    public void setYoutubeClientSecret(String youtubeClientSecret) {
        this.youtubeClientSecret = youtubeClientSecret;
    }

    public boolean isTiktokEnabled() {
        return tiktokEnabled;
    }

    public void setTiktokEnabled(boolean tiktokEnabled) {
        this.tiktokEnabled = tiktokEnabled;
    }

    public String getTiktokDisplayName() {
        return tiktokDisplayName;
    }

    public void setTiktokDisplayName(String tiktokDisplayName) {
        this.tiktokDisplayName = tiktokDisplayName;
    }
}
