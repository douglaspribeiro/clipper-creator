package com.gazeus.clippercreator.settings;

public enum DownloadQuality {
    P720(720, "720p"),
    P1080(1080, "1080p");

    private final int maxHeight;
    private final String label;

    DownloadQuality(int maxHeight, String label) {
        this.maxHeight = maxHeight;
        this.label = label;
    }

    public int getMaxHeight() {
        return maxHeight;
    }

    public String getLabel() {
        return label;
    }

    public String ytDlpFormat() {
        return "bv*[height<=" + maxHeight + "]+ba/b[height<=" + maxHeight + "]/b";
    }
}
