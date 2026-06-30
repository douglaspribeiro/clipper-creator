package com.gazeus.clippercreator.admin;

public class VideoCleanupResult {

    private final int projectsCleaned;
    private final int clipsCleaned;
    private final int filesDeleted;
    private final int failures;

    public VideoCleanupResult(int projectsCleaned, int clipsCleaned, int filesDeleted, int failures) {
        this.projectsCleaned = projectsCleaned;
        this.clipsCleaned = clipsCleaned;
        this.filesDeleted = filesDeleted;
        this.failures = failures;
    }

    public int getProjectsCleaned() {
        return projectsCleaned;
    }

    public int getClipsCleaned() {
        return clipsCleaned;
    }

    public int getFilesDeleted() {
        return filesDeleted;
    }

    public int getFailures() {
        return failures;
    }
}
