package com.gazeus.clippercreator.admin;

import com.gazeus.clippercreator.project.*;
import com.gazeus.clippercreator.storage.StorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

@Service
public class VideoCleanupService {

    private static final Logger log = LoggerFactory.getLogger(VideoCleanupService.class);
    private static final int GENERATED_CLIP_RETENTION_DAYS = 3;

    private final ProjectRepository projectRepository;
    private final ClipRepository clipRepository;
    private final ClipCollectionRepository clipCollectionRepository;
    private final StorageService storageService;

    public VideoCleanupService(ProjectRepository projectRepository,
                               ClipRepository clipRepository,
                               ClipCollectionRepository clipCollectionRepository,
                               StorageService storageService) {
        this.projectRepository = projectRepository;
        this.clipRepository = clipRepository;
        this.clipCollectionRepository = clipCollectionRepository;
        this.storageService = storageService;
    }

    @Transactional
    public VideoCleanupResult cleanEligibleVideos() {
        AtomicInteger projectsCleaned = new AtomicInteger();
        AtomicInteger clipsCleaned = new AtomicInteger();
        AtomicInteger filesDeleted = new AtomicInteger();
        AtomicInteger failures = new AtomicInteger();
        Instant clipCutoff = Instant.now().minus(GENERATED_CLIP_RETENTION_DAYS, ChronoUnit.DAYS);

        for (Project project : projectRepository.findAll()) {
            Set<Path> keepClipFiles = new HashSet<>();
            List<Clip> clips = clipRepository.findByProjectOrderByCreatedAtAsc(project);

            for (Clip clip : clips) {
                boolean generatedClipExpired = clip.getStatus() == ClipStatus.READY
                        && clip.getUpdatedAt().isBefore(clipCutoff);
                if (generatedClipExpired) {
                    deleteClipFiles(clip, filesDeleted, failures);
                    clip.clearGeneratedFile();
                    clipsCleaned.incrementAndGet();
                } else {
                    addExistingPath(keepClipFiles, clip.getOutputPath());
                    addExistingPath(keepClipFiles, clip.getVerticalOutputPath());
                }
            }

            deleteOrphanClipFiles(project, keepClipFiles, filesDeleted, failures);
            cleanExpiredCollections(project, clipCutoff, filesDeleted, failures);

            if (project.isSourceFileDeleteEligible()) {
                deletePath(project.getVideoPath(), filesDeleted, failures);
                deleteDirectoryContents(storageService.projectDir(project.getId()).resolve("sources"), filesDeleted, failures);
                project.markSourceDeleted();
                projectsCleaned.incrementAndGet();
            }
        }

        return new VideoCleanupResult(
                projectsCleaned.get(),
                clipsCleaned.get(),
                filesDeleted.get(),
                failures.get()
        );
    }

    private void cleanExpiredCollections(Project project, Instant cutoff,
                                         AtomicInteger filesDeleted, AtomicInteger failures) {
        for (ClipCollection collection : clipCollectionRepository.findByProjectOrderByCreatedAtAsc(project)) {
            if (collection.getOutputPath() != null && collection.getUpdatedAt().isBefore(cutoff)) {
                deletePath(collection.getOutputPath(), filesDeleted, failures);
                collection.clearOutput();
            }
        }
    }

    private void addExistingPath(Set<Path> paths, String rawPath) {
        if (rawPath != null && !rawPath.isBlank()) {
            paths.add(Path.of(rawPath).toAbsolutePath().normalize());
        }
    }

    private void deleteClipFiles(Clip clip, AtomicInteger filesDeleted, AtomicInteger failures) {
        deletePath(clip.getOutputPath(), filesDeleted, failures);
        deletePath(clip.getVerticalOutputPath(), filesDeleted, failures);
    }

    private void deleteOrphanClipFiles(Project project, Set<Path> keepClipFiles,
                                       AtomicInteger filesDeleted, AtomicInteger failures) {
        Path clipsDir = storageService.projectDir(project.getId()).resolve("clips");
        if (!Files.isDirectory(clipsDir)) {
            return;
        }
        try (Stream<Path> stream = Files.list(clipsDir)) {
            stream.filter(Files::isRegularFile)
                    .filter(path -> !keepClipFiles.contains(path.toAbsolutePath().normalize()))
                    .forEach(path -> deletePath(path, filesDeleted, failures));
        } catch (IOException e) {
            failures.incrementAndGet();
            log.warn("[project:{}] could not scan clip files for cleanup", project.getId(), e);
        }
    }

    private void deleteDirectoryContents(Path directory, AtomicInteger filesDeleted, AtomicInteger failures) {
        if (!Files.isDirectory(directory)) {
            return;
        }
        try (Stream<Path> stream = Files.walk(directory)) {
            stream.sorted((left, right) -> right.getNameCount() - left.getNameCount())
                    .filter(path -> !path.equals(directory))
                    .forEach(path -> deletePath(path, filesDeleted, failures));
        } catch (IOException e) {
            failures.incrementAndGet();
            log.warn("could not scan directory for cleanup: {}", directory, e);
        }
    }

    private void deletePath(String rawPath, AtomicInteger filesDeleted, AtomicInteger failures) {
        if (rawPath == null || rawPath.isBlank()) {
            return;
        }
        deletePath(Path.of(rawPath), filesDeleted, failures);
    }

    private void deletePath(Path path, AtomicInteger filesDeleted, AtomicInteger failures) {
        try {
            if (Files.deleteIfExists(path)) {
                filesDeleted.incrementAndGet();
            }
        } catch (IOException e) {
            failures.incrementAndGet();
            log.warn("could not delete video cleanup path: {}", path, e);
        }
    }
}
