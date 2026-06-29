package com.gazeus.clippercreator.settings;

public record LayerSettings(
        int mainX,
        int mainY,
        int mainWidth,
        int mainHeight,
        int cameraX,
        int cameraY,
        int cameraWidth,
        int cameraHeight
) {
    public static LayerSettings defaults() {
        return new LayerSettings(0, 0, 100, 100, 64, 68, 32, 18);
    }
}
