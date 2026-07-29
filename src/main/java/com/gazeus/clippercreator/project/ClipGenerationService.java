package com.gazeus.clippercreator.project;

import com.gazeus.clippercreator.media.MediaProcessingException;
import com.gazeus.clippercreator.media.MediaToolProperties;
import com.gazeus.clippercreator.media.ProcessRunner;
import com.gazeus.clippercreator.settings.DownloadQuality;
import com.gazeus.clippercreator.settings.LayerSettings;
import com.gazeus.clippercreator.settings.SettingsService;
import com.gazeus.clippercreator.settings.VerticalLayerConfig;
import com.gazeus.clippercreator.storage.StorageService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

@Service
public class ClipGenerationService {

    private static final int SOURCE_PADDING_BEFORE_SECONDS = 90;
    private static final int SOURCE_PADDING_AFTER_SECONDS = 60;

    private static final Logger log = LoggerFactory.getLogger(ClipGenerationService.class);

    private final ProjectRepository projectRepository;
    private final ClipRepository clipRepository;
    private final ClipCollectionRepository clipCollectionRepository;
    private final StorageService storageService;
    private final MediaToolProperties mediaToolProperties;
    private final ProcessRunner processRunner;
    private final SettingsService settingsService;
    private final ObjectMapper objectMapper;

    public ClipGenerationService(ProjectRepository projectRepository,
                                 ClipRepository clipRepository,
                                 ClipCollectionRepository clipCollectionRepository,
                                 StorageService storageService,
                                 MediaToolProperties mediaToolProperties,
                                 ProcessRunner processRunner,
                                 SettingsService settingsService,
                                 ObjectMapper objectMapper) {
        this.projectRepository = projectRepository;
        this.clipRepository = clipRepository;
        this.clipCollectionRepository = clipCollectionRepository;
        this.storageService = storageService;
        this.mediaToolProperties = mediaToolProperties;
        this.processRunner = processRunner;
        this.settingsService = settingsService;
        this.objectMapper = objectMapper;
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
        invalidateStaleSource(project);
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
            exportCollections(project, progressSink);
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

    @Transactional
    public void generateSingleClip(Project project, Clip clip, GenerationProgressSink progressSink) {
        storageService.prepareProjectDirectories(project.getId());
        invalidateStaleSource(project);
        Path original = storageService.originalVideo(project.getId()).toAbsolutePath();

        progressSink.update("Preparando o clip " + clip.getId(), clip.getId());
        try {
            if (Files.exists(original) && project.hasSourceForCurrentVideo()) {
                progressSink.update("Reutilizando video original ja baixado", clip.getId());
                exportClip(project, clip, original, clip.getStartSeconds(), clip.getEndSeconds(), progressSink);
                project.markSourceDownloaded(original.toString());
            } else {
                progressSink.update("Baixando somente a fonte do clip " + clip.getId(), clip.getId());
                SourceSegment sourceSegment = preparePartialSource(project, clip, progressSink);
                exportClip(project, clip, sourceSegment.path(), sourceSegment.relativeStart(), sourceSegment.relativeEnd(), progressSink);
                project.markSourceDownloaded(sourceSegment.path().toString());
            }
            project.markReadyForCleanup();
            projectRepository.save(project);
        } catch (MediaProcessingException e) {
            project.markFailed();
            projectRepository.save(project);
            throw e;
        }
    }

    private void invalidateStaleSource(Project project) {
        if (project.getVideoPath() == null || project.hasSourceForCurrentVideo()) {
            return;
        }
        log.info("[project:{}] discarding media from a different YouTube video", project.getId());
        storageService.clearProjectMedia(project.getId());
        clipRepository.findByProjectOrderByCreatedAtAsc(project).forEach(Clip::clearGeneratedFile);
        clipCollectionRepository.findByProjectOrderByCreatedAtAsc(project).forEach(ClipCollection::clearOutput);
        project.resetSourceForNewVideo();
        projectRepository.saveAndFlush(project);
        storageService.prepareProjectDirectories(project.getId());
    }

    private void exportCollections(Project project, GenerationProgressSink progressSink) {
        for (ClipCollection collection : clipCollectionRepository.findByProjectOrderByCreatedAtAsc(project)) {
            List<Clip> items = clipRepository.findByCollectionOrderByCollectionOrderAscCreatedAtAsc(collection);
            List<Clip> readyItems = items.stream()
                    .filter(clip -> collectionItemPath(project, clip) != null
                            && fileExistsWithContent(Path.of(collectionItemPath(project, clip))))
                    .toList();
            if (readyItems.isEmpty()) {
                continue;
            }
            progressSink.update("Gerando colecao: " + collection.getName(), readyItems.getFirst().getId());
            Path output = storageService.collectionFile(project.getId(), collection.getId()).toAbsolutePath();
            Path listFile = storageService.collectionConcatListFile(project.getId(), collection.getId()).toAbsolutePath();
            Path logFile = storageService.logFile(project.getId(), "ffmpeg-collection-" + collection.getId() + ".log");
            writeConcatList(project, listFile, readyItems);
            processRunner.run(collectionConcatCommand(listFile, output),
                    logFile, "project:" + project.getId() + " collection:" + collection.getId() + " ffmpeg");
            collection.markReady(output.toString());
            clipCollectionRepository.save(collection);
        }
    }

    private void writeConcatList(Project project, Path listFile, List<Clip> clips) {
        try {
            Files.createDirectories(listFile.getParent());
            StringBuilder content = new StringBuilder();
            for (Clip clip : clips) {
                content.append("file '")
                        .append(Path.of(collectionItemPath(project, clip)).toAbsolutePath().toString().replace("'", "'\\''"))
                        .append("'\n");
            }
            Files.writeString(listFile, content.toString());
        } catch (IOException e) {
            throw new MediaProcessingException("Nao foi possivel preparar a lista da colecao.", e);
        }
    }

    private String collectionItemPath(Project project, Clip clip) {
        if (verticalEnabled(project, clip) && clip.getVerticalOutputPath() != null) {
            return clip.getVerticalOutputPath();
        }
        return clip.getOutputPath();
    }

    private void downloadOriginal(Project project, Path output) {
        Path logFile = storageService.logFile(project.getId(), "yt-dlp.log");
        log.info("[project:{}] downloading original video. output={} log={}",
                project.getId(), output, logFile.toAbsolutePath());
        try {
            runYtDlp(project, output, logFile, downloadQuality(project).ytDlpFormat());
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
            Path reusableSource = storageService.existingClipSourceFile(project.getId(), sourceStart, sourceEnd)
                    .filter(this::fileExistsWithContent)
                    .orElse(null);
            if (reusableSource != null) {
                source = reusableSource;
                progressSink.update("Reutilizando fonte parcial ja baixada", clip.getId());
                log.info("[project:{} clip:{}] reusing partial source downloaded for another clip: {}",
                        project.getId(), clip.getId(), source);
            } else {
                progressSink.update("Baixando trecho fonte do clip " + clip.getId()
                        + " (" + formatTimestamp(sourceStart) + " ate " + formatTimestamp(sourceEnd) + ")", clip.getId());
                downloadPartialSource(project, clip, source, sourceStart, sourceEnd);
            }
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
            runYtDlpSection(project, output, logFile, downloadQuality(project).ytDlpFormat(), section,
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
        Path verticalOutput = storageService.verticalClipFile(project.getId(), clip.getId()).toAbsolutePath();
        Path logFile = storageService.logFile(project.getId(), "ffmpeg-clip-" + clip.getId() + ".log");
        Path verticalLogFile = storageService.logFile(project.getId(), "ffmpeg-clip-" + clip.getId() + "-vertical.log");
        progressSink.update("Gerando clip " + clip.getId() + ": " + clip.getTitle(), clip.getId());
        log.info("[project:{} clip:{}] exporting clip. range={}s-{}s input={} output={} log={}",
                project.getId(), clip.getId(), startSeconds, endSeconds,
                original, output, logFile.toAbsolutePath());
        clip.markExporting();
        clipRepository.saveAndFlush(clip);
        try {
            processRunner.run(horizontalFfmpegCommand(original, output, startSeconds, endSeconds),
                    logFile, "project:" + project.getId() + " clip:" + clip.getId() + " ffmpeg");
            clip.markReady(output.toString());
            if (verticalEnabled(project, clip)) {
                progressSink.update("Gerando versao vertical do clip " + clip.getId(), clip.getId());
                log.info("[project:{} clip:{}] exporting vertical clip. input={} output={} log={}",
                        project.getId(), clip.getId(), output, verticalOutput, verticalLogFile.toAbsolutePath());
                processRunner.run(verticalFfmpegCommand(project, clip, output, verticalOutput),
                        verticalLogFile, "project:" + project.getId() + " clip:" + clip.getId() + " vertical ffmpeg");
                clip.markVerticalReady(verticalOutput.toString());
            }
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

    public void regenerateVertical(Project project, Clip clip) {
        if (!verticalEnabled(project, clip)) {
            throw new MediaProcessingException("Geracao vertical esta desligada para este clip.");
        }
        if (clip.getStatus() != ClipStatus.READY || clip.getOutputPath() == null) {
            throw new MediaProcessingException("Gere o clip horizontal antes de regerar o vertical.");
        }
        Path horizontal = Path.of(clip.getOutputPath()).toAbsolutePath();
        if (!fileExistsWithContent(horizontal)) {
            throw new MediaProcessingException("Arquivo horizontal do clip nao encontrado.");
        }
        Path verticalOutput = storageService.verticalClipFile(project.getId(), clip.getId()).toAbsolutePath();
        Path verticalLogFile = storageService.logFile(project.getId(), "ffmpeg-clip-" + clip.getId() + "-vertical.log");
        log.info("[project:{} clip:{}] regenerating vertical clip only. input={} output={} log={}",
                project.getId(), clip.getId(), horizontal, verticalOutput, verticalLogFile.toAbsolutePath());
        processRunner.run(verticalFfmpegCommand(project, clip, horizontal, verticalOutput),
                verticalLogFile, "project:" + project.getId() + " clip:" + clip.getId() + " vertical ffmpeg");
        clip.markVerticalReady(verticalOutput.toString());
        clipRepository.save(clip);
    }

    private String formatTimestamp(int totalSeconds) {
        int hours = totalSeconds / 3600;
        int minutes = (totalSeconds % 3600) / 60;
        int seconds = totalSeconds % 60;
        return "%02d:%02d:%02d".formatted(hours, minutes, seconds);
    }

    private List<String> horizontalFfmpegCommand(Path input, Path output, int startSeconds, int endSeconds) {
        int durationSeconds = endSeconds - startSeconds;
        return List.of(
                mediaToolProperties.getFfmpeg(),
                "-y",
                "-i", input.toString(),
                "-ss", String.valueOf(startSeconds),
                "-t", String.valueOf(durationSeconds),
                "-map", "0:v:0",
                "-map", "0:a?",
                "-c:v", "libx264",
                "-preset", "veryfast",
                "-crf", "23",
                "-c:a", "aac",
                output.toString()
        );
    }

    private List<String> verticalFfmpegCommand(Project project, Clip clip, Path input, Path output) {
        String filter = verticalLayerFilter(project, clip);
        return List.of(
                mediaToolProperties.getFfmpeg(),
                "-y",
                "-i", input.toString(),
                "-filter_complex", filter,
                "-map", "[v]",
                "-map", "0:a?",
                "-c:v", "libx264",
                "-preset", "veryfast",
                "-crf", "23",
                "-c:a", "aac",
                "-shortest",
                output.toString()
        );
    }

    private List<String> collectionConcatCommand(Path listFile, Path output) {
        return List.of(
                mediaToolProperties.getFfmpeg(),
                "-y",
                "-f", "concat",
                "-safe", "0",
                "-i", listFile.toString(),
                "-c", "copy",
                output.toString()
        );
    }

    private String verticalLayerFilter(Project project, Clip clip) {
        List<VerticalLayerConfig> dynamicLayers = dynamicLayers(project, clip);
        if (!dynamicLayers.isEmpty()) {
            return dynamicVerticalLayerFilter(dynamicLayers);
        }
        return fixedVerticalLayerFilter(project.layerSettings());
    }

    private String fixedVerticalLayerFilter(LayerSettings layers) {
        int mainX = pixelsPosition(layers.mainX(), 1080);
        int mainY = pixelsPosition(layers.mainY(), 1920);
        int mainWidth = pixels(layers.mainWidth(), 1080);
        int mainHeight = pixels(layers.mainHeight(), 1920);
        int cameraX = pixelsPosition(layers.cameraX(), 1080);
        int cameraY = pixelsPosition(layers.cameraY(), 1920);
        int cameraWidth = pixels(layers.cameraWidth(), 1080);
        int cameraHeight = pixels(layers.cameraHeight(), 1920);
        return blurredBaseFilter()
                + "[0:v]scale=" + mainWidth + ":" + mainHeight + ":force_original_aspect_ratio=increase,"
                + "crop=" + mainWidth + ":" + mainHeight + "[main];"
                + "[base][main]overlay=" + mainX + ":" + mainY + "[tmp];"
                + "[0:v]scale=" + cameraWidth + ":" + cameraHeight + ":force_original_aspect_ratio=increase,"
                + "crop=" + cameraWidth + ":" + cameraHeight + "[camera];"
                + "[tmp][camera]overlay=" + cameraX + ":" + cameraY + "[v]";
    }

    private String dynamicVerticalLayerFilter(List<VerticalLayerConfig> layers) {
        StringBuilder filter = new StringBuilder(blurredBaseFilter());
        String previous = "base";
        for (int i = 0; i < layers.size(); i++) {
            VerticalLayerConfig layer = layers.get(i);
            int targetX = pixelsPosition(layer.targetX(), 1080);
            int targetY = pixelsPosition(layer.targetY(), 1920);
            int targetWidth = pixels(layer.targetWidth(), 1080);
            int targetHeight = pixels(layer.targetHeight(), 1920);
            String sourceLabel = "src" + i;
            String layerLabel = "layer" + i;
            String outputLabel = i == layers.size() - 1 ? "v" : "tmp" + i;
            filter.append("[0:v]")
                    .append("crop=iw*").append(percent(layer.sourceWidth())).append(":ih*").append(percent(layer.sourceHeight()))
                    .append(":iw*").append(percent(layer.sourceX())).append(":ih*").append(percent(layer.sourceY()))
                    .append("[").append(sourceLabel).append("];")
                    .append("[").append(sourceLabel).append("]")
                    .append("scale=").append(targetWidth).append(":").append(targetHeight)
                    .append(":force_original_aspect_ratio=increase,")
                    .append("crop=").append(targetWidth).append(":").append(targetHeight)
                    .append("[").append(layerLabel).append("];")
                    .append("[").append(previous).append("][").append(layerLabel).append("]")
                    .append("overlay=").append(targetX).append(":").append(targetY)
                    .append("[").append(outputLabel).append("]");
            if (i < layers.size() - 1) {
                filter.append(";");
            }
            previous = outputLabel;
        }
        return filter.toString();
    }

    private String blurredBaseFilter() {
        return "[0:v]scale=1080:1920:force_original_aspect_ratio=increase,"
                + "crop=1080:1920,boxblur=24:2[base];";
    }

    private List<VerticalLayerConfig> dynamicLayers(Project project, Clip clip) {
        String json = clip.getVerticalLayersJson() != null
                ? clip.getVerticalLayersJson()
                : project.getVerticalLayersJson();
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<VerticalLayerConfig>>() {})
                    .stream()
                    .filter(this::validLayer)
                    .sorted(Comparator.comparingInt(VerticalLayerConfig::zIndex))
                    .toList();
        } catch (IOException e) {
            log.warn("[project:{}] invalid vertical layer json. falling back to fixed layers", project.getId(), e);
            return List.of();
        }
    }

    private boolean validLayer(VerticalLayerConfig layer) {
        return layer.sourceWidth() > 0
                && layer.sourceHeight() > 0
                && layer.targetWidth() > 0
                && layer.targetHeight() > 0
                && layer.sourceX() + layer.sourceWidth() <= 100
                && layer.sourceY() + layer.sourceHeight() <= 100
                && layer.targetX() + layer.targetWidth() <= 100
                && layer.targetY() + layer.targetHeight() <= 100;
    }

    private boolean verticalEnabled(Project project, Clip clip) {
        return clip.getVerticalEnabled() != null ? clip.getVerticalEnabled() : project.isVerticalEnabled();
    }

    private String percent(int value) {
        return String.format(java.util.Locale.ROOT, "%.4f", Math.max(0, Math.min(100, value)) / 100.0);
    }

    private int pixels(int percent, int total) {
        return Math.max(2, (total * percent) / 100);
    }

    private int pixelsPosition(int percent, int total) {
        return Math.max(0, (total * percent) / 100);
    }

    private DownloadQuality downloadQuality(Project project) {
        return settingsService.videoSettingsFor(project.getUser()).getDownloadQuality();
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
