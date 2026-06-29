package com.gazeus.clippercreator.project;

import com.gazeus.clippercreator.media.MediaProcessingException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ClipGenerationJobService {

    private final ProjectService projectService;
    private final ThreadPoolTaskExecutor executor;
    private final Map<Long, MutableGenerationJob> jobs = new ConcurrentHashMap<>();

    public ClipGenerationJobService(ProjectService projectService,
                                    @Qualifier("clipGenerationExecutor") ThreadPoolTaskExecutor executor) {
        this.projectService = projectService;
        this.executor = executor;
    }

    public GenerationJobSnapshot enqueue(Long projectId, String email) {
        MutableGenerationJob existing = jobs.get(projectId);
        if (existing != null && (existing.status == GenerationJobStatus.QUEUED || existing.status == GenerationJobStatus.RUNNING)) {
            return existing.snapshot();
        }

        MutableGenerationJob job = new MutableGenerationJob(projectId);
        jobs.put(projectId, job);
        executor.execute(() -> run(projectId, email, job));
        return job.snapshot();
    }

    public GenerationJobSnapshot snapshot(Long projectId) {
        MutableGenerationJob job = jobs.get(projectId);
        return job == null ? null : job.snapshot();
    }

    private void run(Long projectId, String email, MutableGenerationJob job) {
        job.running("Iniciando geracao", null);
        try {
            projectService.generateClips(projectId, email, (message, clipId) -> job.running(message, clipId));
            job.completed("Geracao finalizada");
        } catch (MediaProcessingException e) {
            job.failed(e.getMessage());
        } catch (RuntimeException e) {
            job.failed("Falha inesperada ao gerar clips.");
        }
    }

    private static final class MutableGenerationJob {

        private final Long projectId;
        private final Instant createdAt;
        private GenerationJobStatus status;
        private String message;
        private Long currentClipId;
        private String error;
        private Instant updatedAt;

        private MutableGenerationJob(Long projectId) {
            Instant now = Instant.now();
            this.projectId = projectId;
            this.createdAt = now;
            this.updatedAt = now;
            this.status = GenerationJobStatus.QUEUED;
            this.message = "Na fila para geracao";
        }

        private synchronized void running(String message, Long currentClipId) {
            this.status = GenerationJobStatus.RUNNING;
            this.message = message;
            this.currentClipId = currentClipId;
            this.updatedAt = Instant.now();
        }

        private synchronized void completed(String message) {
            this.status = GenerationJobStatus.COMPLETED;
            this.message = message;
            this.currentClipId = null;
            this.error = null;
            this.updatedAt = Instant.now();
        }

        private synchronized void failed(String error) {
            this.status = GenerationJobStatus.FAILED;
            this.message = "Geracao falhou";
            this.currentClipId = null;
            this.error = error;
            this.updatedAt = Instant.now();
        }

        private synchronized GenerationJobSnapshot snapshot() {
            return new GenerationJobSnapshot(projectId, status, message, currentClipId, error, createdAt, updatedAt);
        }
    }
}
