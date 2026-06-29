package com.gazeus.clippercreator.settings;

import java.util.List;

public record VerticalLayerConfig(
        String name,
        int sourceX,
        int sourceY,
        int sourceWidth,
        int sourceHeight,
        int targetX,
        int targetY,
        int targetWidth,
        int targetHeight,
        int zIndex
) {

    public static List<VerticalLayerConfig> defaults() {
        return List.of(
                new VerticalLayerConfig("Principal", 0, 0, 100, 100, 0, 0, 100, 100, 0),
                new VerticalLayerConfig("Camera", 64, 68, 32, 18, 64, 68, 32, 18, 1)
        );
    }
}
