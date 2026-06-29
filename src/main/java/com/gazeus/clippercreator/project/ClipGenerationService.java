package com.gazeus.clippercreator.project;

import com.gazeus.clippercreator.media.MediaProcessingException;
import com.gazeus.clippercreator.media.MediaToolProperties;
import com.gazeus.clippercreator.media.ProcessRunner;
import com.gazeus.clippercreator.storage.StorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Service
public class ClipGenerationService {

    private static final int SOURCE_PADDING_BEFORE_SECONDS = 90;
    private static final int SOURCE_PADDING_AFTER_SECONDS = 60;

    private static final Logger log = LoggerFactory.getLogger(ClipGenerationService.class);

    private final ProjectRepository projectRepository;
    private final ClipRepository clipRepository;
    private final StorageService storageService;
    private final MediaToolProperties mediaToolProperties;
    private final ProcessRunner processRunner;

    public ClipGenerationService(ProjectRepository projectRepository,
                                 ClipRepository clipRepository,
                                 StorageService storageService,
                                 MediaToolProperties mediaToolProperties,
                                 ProcessRunner processRunner) {
        this.projectRepository = projectRepository;
        this.clipRepository = clipRepository;
        this.storageService = storageService;
        this.mediaToolProperties = mediaToolProperties;
        this.processRunner = processRunner;
    }

    @Transactional
    public void generate(Project project) {
        generate(project, GenerationProgressSink.noop());
    }

    @Transactional
    public void generate(Project project, GenerationProgressSink progressSink) {
        List<Clip> clips = clipRepository.findByProjectOrderByCreatedAtAsc(project);
        if (clips.isEmpty()) {
            throw new MediaProcessingException("Adicione ao menos um trecho antes de gerar clips.");
        }

        storageService.prepareProjectDirectories(project.getId());
        Path original = storageService.originalVideo(project.getId()).toAbsolutePath();
        progressSink.update("Preparando geracao de " + clips.size() + " clip(s)", null);
        log.info("[project:{}] starting clip generation. clips={} original={}",
                project.getId(), clips.size(), original);

        try {
            boolean fullOriginalAvailable = Files.exists(original);
            boolean usePartialSources = mediaToolProperties.isPartialSourceDownloadEnabled();
            if (fullOriginalAvailable) {
                progressSink.update("Reutilizando video original ja baixado", null);
                log.info("[project:{}] full original video already exists. reusing {}", project.getId(), original);
            } else if (usePartialSources) {
                progressSink.update("Na fila para baixar fontes parciais", null);
                log.info("[project:{}] full original video not found. partial sources will be downloaded per clip from {}",
                        project.getId(), project.getYoutubeUrl());
                project.markDownloading(storageService.projectDir(project.getId()).toAbsolutePath().toString());
                projectRepository.saveAndFlush(project);
            } else {
                progressSink.update("Baixando video original completo", null);
                log.info("[project:{}] full original video not found and partial source downloads are disabled. downloading {}",
                        project.getId(), original);
                project.markDownloading(original.toString());
                projectRepository.saveAndFlush(project);
                downloadOriginal(project, original);
                fullOriginalAvailable = true;
                progressSink.update("Video original completo baixado", null);
            }

            for (Clip clip : clips) {
                if (clip.getStatus() == ClipStatus.READY) {
                    progressSink.update("Clip " + clip.getId() + " ja estava pronto. Pulando.", clip.getId());
                    log.info("[project:{} clip:{}] already READY. skipping export", project.getId(), clip.getId());
                    continue;
                }
                if (fullOriginalAvailable) {
                    exportClip(project, clip, original, clip.getStartSeconds(), clip.getEndSeconds(), progressSink);
                } else {
                    SourceSegment sourceSegment = preparePartialSource(project, clip, progressSink);
                    exportClip(project, clip, sourceSegment.path(), sourceSegment.relativeStart(), sourceSegment.relativeEnd(), progressSink);
                }
            }
            progressSink.update("Finalizando geracao", null);
            project.markSourceDownloaded(fullOriginalAvailable
                    ? original.toString()
                    : storageService.projectDir(project.getId()).resolve("sources").toAbsolutePath().toString());
            project.markReadyForCleanup();
            projectRepository.save(project);
            log.info("[project:{}] clip generation finished. source files marked as eligible for cleanup", project.getId());
        } catch (MediaProcessingException e) {
            project.markFailed();
            projectRepository.save(project);
            log.error("[project:{}] clip generation failed: {}", project.getId(), e.getMessage());
            throw e;
        } catch (RuntimeException e) {
            project.markFailed();
            projectRepository.save(project);
            log.error("[project:{}] clip generation failed", project.getId(), e);
            throw e;
        }
    }

    private void downloadOriginal(Project project, Path output) {
        Path logFile = storageService.logFile(project.getId(), "yt-dlp.log");
        log.info("[project:{}] downloading original video. output={} log={}",
                project.getId(), output, logFile.toAbsolutePath());
        try {
            runYtDlp(project, output, logFile, "bv*[height<=720]+ba/b[height<=720]/b");
        } catch (MediaProcessingException e) {
            String logOutput = readLogFile(logFile);
            if (youtubeHasOnlyImages(logOutput)) {
                throw youtubeVideoUnavailable(project, logFile, e);
            }
            log.warn("[project:{}] preferred format failed. Retrying with broader format selector. log={}",
                    project.getId(), logFile.toAbsolutePath());
            try {
                runYtDlp(project, output, logFile, "bv*+ba/b");
            } catch (MediaProcessingException retryException) {
                if (youtubeHasOnlyImages(readLogFile(logFile))) {
                    throw youtubeVideoUnavailable(project, logFile, retryException);
                }
                throw retryException;
            }
        }
    }

    private SourceSegment preparePartialSource(Project project, Clip clip, GenerationProgressSink progressSink) {
        int sourceStart = floorToMinute(Math.max(0, clip.getStartSeconds() - SOURCE_PADDING_BEFORE_SECONDS));
        int sourceEnd = ceilToMinute(clip.getEndSeconds() + SOURCE_PADDING_AFTER_SECONDS);
        Path source = storageService.clipSourceFile(project.getId(), clip.getId(), sourceStart, sourceEnd).toAbsolutePath();
        if (fileExistsWithContent(source)) {
            progressSink.update("Reutilizando fonte parcial do clip " + clip.getId(), clip.getId());
            log.info("[project:{} clip:{}] partial source already exists. reusing {}", project.getId(), clip.getId(), source);
        } else {
            progressSink.update("Baixando trecho fonte do clip " + clip.getId()
                    + " (" + formatTimestamp(sourceStart) + " ate " + formatTimestamp(sourceEnd) + ")", clip.getId());
            downloadPartialSource(project, clip, source, sourceStart, sourceEnd);
        }
        return new SourceSegment(
                source,
                clip.getStartSeconds() - sourceStart,
                clip.getEndSeconds() - sourceStart
        );
    }

    private void downloadPartialSource(Project project, Clip clip, Path output, int startSeconds, int endSeconds) {
        Path logFile = storageService.logFile(project.getId(), "yt-dlp-clip-" + clip.getId() + ".log");
        String section = "*" + formatTimestamp(startSeconds) + "-" + formatTimestamp(endSeconds);
        log.info("[project:{} clip:{}] downloading partial source. section={} output={} log={}",
                project.getId(), clip.getId(), section, output, logFile.toAbsolutePath());
        deleteIncompleteOutput(output);
        try {
            runYtDlpSection(project, output, logFile, "bv*[height<=720]+ba/b[height<=720]/b", section,
                    "project:" + project.getId() + " clip:" + clip.getId() + " yt-dlp");
        } catch (MediaProcessingException e) {
            String logOutput = readLogFile(logFile);
            if (youtubeHasOnlyImages(logOutput)) {
                throw youtubeVideoUnavailable(project, logFile, e);
            }
            log.warn("[project:{} clip:{}] preferred partial format failed. Retrying with broader format selector. log={}",
                    project.getId(), clip.getId(), logFile.toAbsolutePath());
            try {
                runYtDlpSection(project, output, logFile, "bv*+ba/b", section,
                        "project:" + project.getId() + " clip:" + clip.getId() + " yt-dlp");
            } catch (MediaProcessingException retryException) {
                if (youtubeHasOnlyImages(readLogFile(logFile))) {
                    throw youtubeVideoUnavailable(project, logFile, retryException);
                }
                throw retryException;
            }
        }
    }

    private void runYtDlp(Project project, Path output, Path logFile, String format) {
        processRunner.run(List.of(
                mediaToolProperties.getYtDlp(),
                "-f", format,
                "--merge-output-format", "mp4",
                "-o", output.toString(),
                project.getYoutubeUrl()
        ), logFile, "project:" + project.getId() + " yt-dlp");
    }

    private void runYtDlpSection(Project project, Path output, Path logFile, String format,
                                 String section, String logPrefix) {
        processRunner.run(List.of(
                mediaToolProperties.getYtDlp(),
                "-f", format,
                "--merge-output-format", "mp4",
                "--download-sections", section,
                "--force-keyframes-at-cuts",
                "-o", output.toString(),
                project.getYoutubeUrl()
        ), logFile, logPrefix);
    }

    private boolean youtubeHasOnlyImages(String output) {
        return output.contains("Only images are available for download");
    }

    private MediaProcessingException youtubeVideoUnavailable(Project project, Path logFile, RuntimeException cause) {
        return new MediaProcessingException(
                "O YouTube nao disponibilizou nenhum formato de video para download deste link agora. "
                        + "Isso costuma acontecer quando a live ainda nao virou arquivo processado, esta restrita, "
                        + "ou o YouTube entregou apenas imagens/thumbnail para o yt-dlp. "
                        + "Projeto " + project.getId() + ". Log: " + logFile.toAbsolutePath(),
                cause
        );
    }

    private String readLogFile(Path logFile) {
        try {
            if (!Files.exists(logFile)) {
                return "";
            }
            return Files.readString(logFile);
        } catch (IOException e) {
            log.warn("Could not read process log {}", logFile.toAbsolutePath(), e);
            return "";
        }
    }

    private void exportClip(Project project, Clip clip, Path original, int startSeconds, int endSeconds,
                            GenerationProgressSink progressSink) {
        Path output = storageService.clipFile(project.getId(), clip.getId()).toAbsolutePath();
        Path logFile = storageService.logFile(project.getId(), "ffmpeg-clip-" + clip.getId() + ".log");
        progressSink.update("Gerando clip " + clip.getId() + ": " + clip.getTitle(), clip.getId());
        log.info("[project:{} clip:{}] exporting clip. range={}s-{}s input={} output={} log={}",
                project.getId(), clip.getId(), startSeconds, endSeconds,
                original, output, logFile.toAbsolutePath());
        clip.markExporting();
        clipRepository.saveAndFlush(clip);
        try {
            processRunner.run(List.of(
                    mediaToolProperties.getFfmpeg(),
                    "-y",
                    "-ss", String.valueOf(startSeconds),
                    "-to", String.valueOf(endSeconds),
                    "-i", original.toString(),
                    "-c", "copy",
                    output.toString()
            ), logFile, "project:" + project.getId() + " clip:" + clip.getId() + " ffmpeg");
            clip.markReady(output.toString());
            progressSink.update("Clip " + clip.getId() + " finalizado", clip.getId());
            log.info("[project:{} clip:{}] export finished. output={}", project.getId(), clip.getId(), output);
        } catch (RuntimeException e) {
            clip.markFailed();
            progressSink.update("Falha ao gerar clip " + clip.getId(), clip.getId());
            if (e instanceof MediaProcessingException) {
                log.error("[project:{} clip:{}] export failed: {} log={}", project.getId(), clip.getId(),
                        e.getMessage(), logFile.toAbsolutePath());
            } else {
                log.error("[project:{} clip:{}] export failed. log={}", project.getId(), clip.getId(),
                        logFile.toAbsolutePath(), e);
            }
            throw e;
        } finally {
            clipRepository.save(clip);
        }
    }

    private String formatTimestamp(int totalSeconds) {
        int hours = totalSeconds / 3600;
        int minutes = (totalSeconds % 3600) / 60;
        int seconds = totalSeconds % 60;
        return "%02d:%02d:%02d".formatted(hours, minutes, seconds);
    }

    private int floorToMinute(int seconds) {
        return (seconds / 60) * 60;
    }

    private int ceilToMinute(int seconds) {
        return ((seconds + 59) / 60) * 60;
    }

    private boolean fileExistsWithContent(Path path) {
        try {
            return Files.exists(path) && Files.size(path) > 0;
        } catch (IOException e) {
            return false;
        }
    }

    private void deleteIncompleteOutput(Path output) {
        try {
            Files.deleteIfExists(output);
        } catch (IOException e) {
            throw new MediaProcessingException("Nao foi possivel preparar o arquivo de origem parcial: " + output, e);
        }
    }

    private record SourceSegment(Path path, int relativeStart, int relativeEnd) {
    }
}
