package com.gazeus.clippercreator.project;

import com.gazeus.clippercreator.media.MediaProcessingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ClipGenerationJobService {

    private static final List<GenerationJobStatus> ACTIVE_STATUSES = List.of(
            GenerationJobStatus.QUEUED,
            GenerationJobStatus.RUNNING
    );
    private static final Logger log = LoggerFactory.getLogger(ClipGenerationJobService.class);

    private final ProjectService projectService;
    private final GenerationJobRepository jobRepository;
    private final ThreadPoolTaskExecutor executor;
    private final Set<Long> submittedJobIds = ConcurrentHashMap.newKeySet();

    public ClipGenerationJobService(ProjectService projectService,
                                    GenerationJobRepository jobRepository,
                                    @Qualifier("clipGenerationExecutor") ThreadPoolTaskExecutor executor) {
        this.projectService = projectService;
        this.jobRepository = jobRepository;
        this.executor = executor;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void resumeInterruptedJobs() {
        jobRepository.findByStatusInOrderByCreatedAtAscIdAsc(List.of(GenerationJobStatus.RUNNING))
                .forEach(job -> {
                    job.markQueued("Retomando processamento interrompido");
                    jobRepository.save(job);
                });
        submitQueuedJobs();
    }

    public GenerationJobSnapshot enqueue(Long projectId, String email) {
        return enqueueJob(projectId, null, email, GenerationJobType.FULL_PROJECT, "Na fila para geracao");
    }

    public GenerationJobSnapshot enqueueVerticalRegeneration(Long projectId, Long clipId, String email) {
        return enqueueJob(projectId, clipId, email, GenerationJobType.VERTICAL_CLIP,
                "Na fila para regerar vertical do clip " + clipId);
    }

    public GenerationJobSnapshot enqueueClip(Long projectId, Long clipId, String email) {
        return enqueueJob(projectId, clipId, email, GenerationJobType.SINGLE_CLIP,
                "Na fila para baixar e gerar o clip " + clipId);
    }

    public GenerationJobSnapshot snapshot(Long projectId) {
        return jobRepository.findFirstByProjectIdAndStatusInOrderByCreatedAtAscIdAsc(projectId, ACTIVE_STATUSES)
                .or(() -> jobRepository.findFirstByProjectIdOrderByCreatedAtDescIdDesc(projectId))
                .map(this::snapshot)
                .orElse(null);
    }

    private GenerationJobSnapshot enqueueJob(Long projectId, Long clipId, String email,
                                             GenerationJobType type, String message) {
        GenerationJob existing = jobRepository
                .findFirstByProjectIdAndStatusInOrderByCreatedAtAscIdAsc(projectId, ACTIVE_STATUSES)
                .orElse(null);
        if (existing != null) {
            submitQueuedJobs();
            return snapshot(existing);
        }

        GenerationJob job = jobRepository.save(new GenerationJob(projectId, clipId, email, type, message));
        submitQueuedJobs();
        return snapshot(job);
    }

    private void submitQueuedJobs() {
        jobRepository.findByStatusOrderByCreatedAtAscIdAsc(GenerationJobStatus.QUEUED)
                .forEach(this::submitJob);
    }

    private void submitJob(GenerationJob job) {
        Long jobId = job.getId();
        if (!submittedJobIds.add(jobId)) {
            return;
        }
        try {
            executor.execute(() -> run(jobId));
        } catch (RuntimeException e) {
            submittedJobIds.remove(jobId);
            log.warn("[generation-job:{}] executor queue is full. job will remain queued", jobId);
        }
    }

    private void run(Long jobId) {
        try {
            GenerationJob job = jobRepository.findById(jobId).orElse(null);
            if (job == null || job.getStatus() != GenerationJobStatus.QUEUED) {
                return;
            }
            switch (job.getType()) {
                case FULL_PROJECT -> runFullProject(job);
                case SINGLE_CLIP -> runSingleClip(job);
                case VERTICAL_CLIP -> runVerticalRegeneration(job);
            }
        } finally {
            submittedJobIds.remove(jobId);
            submitQueuedJobs();
        }
    }

    private void runFullProject(GenerationJob job) {
        markRunning(job, "Iniciando geracao", null);
        try {
            projectService.generateClips(job.getProjectId(), job.getUserEmail(), (message, clipId) -> {
                GenerationJob current = jobRepository.findById(job.getId()).orElseThrow();
                current.markRunning(message, clipId);
                jobRepository.save(current);
            });
            markCompleted(job.getId(), "Geracao finalizada");
        } catch (MediaProcessingException e) {
            markFailed(job.getId(), e.getMessage());
        } catch (RuntimeException e) {
            log.error("[generation-job:{}] full project generation failed", job.getId(), e);
            markFailed(job.getId(), "Falha inesperada ao gerar clips.");
        }
    }

    private void runVerticalRegeneration(GenerationJob job) {
        markRunning(job, "Regerando vertical do clip " + job.getClipId(), job.getClipId());
        try {
            projectService.regenerateClipVertical(job.getProjectId(), job.getClipId(), job.getUserEmail());
            markCompleted(job.getId(), "Vertical do clip " + job.getClipId() + " finalizado");
        } catch (MediaProcessingException e) {
            markFailed(job.getId(), e.getMessage());
        } catch (RuntimeException e) {
            log.error("[generation-job:{}] vertical regeneration failed", job.getId(), e);
            markFailed(job.getId(), "Falha inesperada ao regerar vertical.");
        }
    }

    private void runSingleClip(GenerationJob job) {
        markRunning(job, "Baixando e gerando o clip " + job.getClipId(), job.getClipId());
        try {
            projectService.generateClip(job.getProjectId(), job.getClipId(), job.getUserEmail(), (message, clipId) -> {
                GenerationJob current = jobRepository.findById(job.getId()).orElseThrow();
                current.markRunning(message, clipId);
                jobRepository.save(current);
            });
            markCompleted(job.getId(), "Clip " + job.getClipId() + " finalizado");
        } catch (MediaProcessingException e) {
            markFailed(job.getId(), e.getMessage());
        } catch (RuntimeException e) {
            log.error("[generation-job:{}] single clip generation failed", job.getId(), e);
            markFailed(job.getId(), "Falha inesperada ao gerar o clip.");
        }
    }

    private void markRunning(GenerationJob job, String message, Long currentClipId) {
        GenerationJob current = jobRepository.findById(job.getId()).orElseThrow();
        current.markRunning(message, currentClipId);
        jobRepository.save(current);
    }

    private void markCompleted(Long jobId, String message) {
        GenerationJob current = jobRepository.findById(jobId).orElseThrow();
        current.markCompleted(message);
        jobRepository.save(current);
    }

    private void markFailed(Long jobId, String error) {
        GenerationJob current = jobRepository.findById(jobId).orElseThrow();
        current.markFailed(error);
        jobRepository.save(current);
    }

    private GenerationJobSnapshot snapshot(GenerationJob job) {
        return new GenerationJobSnapshot(
                job.getProjectId(),
                job.getStatus(),
                job.getMessage(),
                job.getCurrentClipId(),
                job.getError(),
                queuePosition(job),
                job.getCreatedAt(),
                job.getUpdatedAt()
        );
    }

    private Integer queuePosition(GenerationJob job) {
        if (job.getStatus() != GenerationJobStatus.QUEUED) {
            return null;
        }
        List<Long> queuedIds = jobRepository.findByStatusOrderByCreatedAtAscIdAsc(GenerationJobStatus.QUEUED)
                .stream()
                .map(GenerationJob::getId)
                .toList();
        int index = queuedIds.indexOf(job.getId());
        return index < 0 ? null : index + 1;
    }
}
