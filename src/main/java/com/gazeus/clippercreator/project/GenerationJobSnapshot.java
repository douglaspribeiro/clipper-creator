package com.gazeus.clippercreator.project;

import java.time.Instant;

public record GenerationJobSnapshot(
        Long projectId,
        GenerationJobStatus status,
        String message,
        Long currentClipId,
        String error,
        Instant createdAt,
        Instant updatedAt
) {
}
