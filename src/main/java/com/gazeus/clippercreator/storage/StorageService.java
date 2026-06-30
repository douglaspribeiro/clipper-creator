package com.gazeus.clippercreator.storage;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class StorageService {

    private final StorageProperties properties;

    public StorageService(StorageProperties properties) {
        this.properties = properties;
    }

    public Path projectDir(Long projectId) {
        return properties.getRoot().resolve("videos").resolve(String.valueOf(projectId));
    }

    public Path originalVideo(Long projectId) {
        return projectDir(projectId).resolve("original.mp4");
    }

    public Path clipSourceFile(Long projectId, Long clipId, int startSeconds, int endSeconds) {
        return projectDir(projectId).resolve("sources")
                .resolve("clip-" + clipId + "-" + startSeconds + "-" + endSeconds + ".mp4");
    }

    public Path clipFile(Long projectId, Long clipId) {
        return projectDir(projectId).resolve("clips").resolve("clip-" + clipId + ".mp4");
    }

    public Path verticalClipFile(Long projectId, Long clipId) {
        return projectDir(projectId).resolve("clips").resolve("clip-" + clipId + "-vertical.mp4");
    }

    public Path collectionFile(Long projectId, Long collectionId) {
        return projectDir(projectId).resolve("collections").resolve("collection-" + collectionId + ".mp4");
    }

    public Path collectionConcatListFile(Long projectId, Long collectionId) {
        return projectDir(projectId).resolve("collections").resolve("collection-" + collectionId + ".txt");
    }

    public Path logFile(Long projectId, String name) {
        return projectDir(projectId).resolve("logs").resolve(name);
    }

    public void prepareProjectDirectories(Long projectId) {
        try {
            Files.createDirectories(projectDir(projectId).resolve("sources"));
            Files.createDirectories(projectDir(projectId).resolve("clips"));
            Files.createDirectories(projectDir(projectId).resolve("collections"));
            Files.createDirectories(projectDir(projectId).resolve("logs"));
        } catch (IOException e) {
            throw new StorageException("Could not prepare storage for project " + projectId, e);
        }
    }
}
