package com.gazeus.clippercreator.settings;

public enum SocialPlatform {
    INSTAGRAM("Instagram"),
    YOUTUBE("YouTube"),
    TIKTOK("TikTok");

    private final String label;

    SocialPlatform(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
