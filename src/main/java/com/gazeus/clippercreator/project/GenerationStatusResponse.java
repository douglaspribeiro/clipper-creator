package com.gazeus.clippercreator.project;

import java.util.List;

public record GenerationStatusResponse(
        GenerationJobSnapshot job,
        String projectStatus,
        int totalClips,
        long readyClips,
        long failedClips,
        long processingClips,
        List<ClipStatusItem> clips
) {

    public record ClipStatusItem(
            Long id,
            String title,
            Integer startSeconds,
            Integer endSeconds,
            String status,
            boolean current
    ) {
    }
}
