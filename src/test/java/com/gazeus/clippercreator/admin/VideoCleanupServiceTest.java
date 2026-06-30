package com.gazeus.clippercreator.admin;

import com.gazeus.clippercreator.model.User;
import com.gazeus.clippercreator.project.*;
import com.gazeus.clippercreator.storage.StorageProperties;
import com.gazeus.clippercreator.storage.StorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VideoCleanupServiceTest {

    @TempDir
    Path storageRoot;

    @Test
    void cleansEligibleSourcesExpiredClipsAndOrphanClipFiles() throws Exception {
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        ClipRepository clipRepository = mock(ClipRepository.class);
        ClipCollectionRepository clipCollectionRepository = mock(ClipCollectionRepository.class);
        StorageProperties storageProperties = new StorageProperties();
        storageProperties.setRoot(storageRoot);
        StorageService storageService = new StorageService(storageProperties);

        Project project = new Project(new User("creator@example.com", "hash"), "Live", "https://youtu.be/abc", "abc");
        ReflectionTestUtils.setField(project, "id", 10L);
        Path original = storageService.originalVideo(project.getId());
        Files.createDirectories(original.getParent());
        Files.writeString(original, "original");
        project.markSourceDownloaded(original.toString());
        project.markReadyForCleanup();

        Clip expiredClip = new Clip(project, "Expirado", null, null, 10, 20);
        ReflectionTestUtils.setField(expiredClip, "id", 20L);
        Path horizontal = storageService.clipFile(project.getId(), expiredClip.getId());
        Path vertical = storageService.verticalClipFile(project.getId(), expiredClip.getId());
        Files.createDirectories(horizontal.getParent());
        Files.writeString(horizontal, "horizontal");
        Files.writeString(vertical, "vertical");
        expiredClip.markReady(horizontal.toString());
        expiredClip.markVerticalReady(vertical.toString());
        ReflectionTestUtils.setField(expiredClip, "updatedAt", Instant.now().minus(4, ChronoUnit.DAYS));

        Path partialSource = storageService.clipSourceFile(project.getId(), expiredClip.getId(), 0, 120);
        Files.createDirectories(partialSource.getParent());
        Files.writeString(partialSource, "source");
        Path orphan = horizontal.getParent().resolve("orphan.mp4");
        Files.writeString(orphan, "orphan");

        when(projectRepository.findAll()).thenReturn(List.of(project));
        when(clipRepository.findByProjectOrderByCreatedAtAsc(project)).thenReturn(List.of(expiredClip));
        when(clipCollectionRepository.findByProjectOrderByCreatedAtAsc(project)).thenReturn(List.of());

        VideoCleanupResult result = new VideoCleanupService(projectRepository, clipRepository, clipCollectionRepository, storageService)
                .cleanEligibleVideos();

        assertThat(result.getProjectsCleaned()).isEqualTo(1);
        assertThat(result.getClipsCleaned()).isEqualTo(1);
        assertThat(result.getFilesDeleted()).isGreaterThanOrEqualTo(4);
        assertThat(Files.exists(original)).isFalse();
        assertThat(Files.exists(horizontal)).isFalse();
        assertThat(Files.exists(vertical)).isFalse();
        assertThat(Files.exists(partialSource)).isFalse();
        assertThat(Files.exists(orphan)).isFalse();
        assertThat(project.getSourceFileStatus()).isEqualTo(SourceFileStatus.DELETED);
        assertThat(expiredClip.getOutputPath()).isNull();
        assertThat(expiredClip.getVerticalOutputPath()).isNull();
    }
}
