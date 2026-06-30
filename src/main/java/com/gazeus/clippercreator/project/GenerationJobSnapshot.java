package com.gazeus.clippercreator.project;

import java.time.Instant;

public record GenerationJobSnapshot(
        Long projectId,
        GenerationJobStatus status,
        String message,
        Long currentClipId,
        String error,
        Integer queuePosition,
        Instant createdAt,
        Instant updatedAt
) {
}
