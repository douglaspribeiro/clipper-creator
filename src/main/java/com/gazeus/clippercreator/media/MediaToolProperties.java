package com.gazeus.clippercreator.media;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "clipper.media")
public class MediaToolProperties {

    private String ytDlp = "yt-dlp";
    private String ffmpeg = "ffmpeg";
    private boolean partialSourceDownloadEnabled = true;

    public String getYtDlp() {
        return ytDlp;
    }

    public void setYtDlp(String ytDlp) {
        this.ytDlp = ytDlp;
    }

    public String getFfmpeg() {
        return ffmpeg;
    }

    public void setFfmpeg(String ffmpeg) {
        this.ffmpeg = ffmpeg;
    }

    public boolean isPartialSourceDownloadEnabled() {
        return partialSourceDownloadEnabled;
    }

    public void setPartialSourceDownloadEnabled(boolean partialSourceDownloadEnabled) {
        this.partialSourceDownloadEnabled = partialSourceDownloadEnabled;
    }
}
