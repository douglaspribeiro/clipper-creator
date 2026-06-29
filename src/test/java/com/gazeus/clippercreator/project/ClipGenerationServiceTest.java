package com.gazeus.clippercreator.project;

import com.gazeus.clippercreator.media.MediaToolProperties;
import com.gazeus.clippercreator.media.ProcessRunner;
import com.gazeus.clippercreator.model.User;
import com.gazeus.clippercreator.storage.StorageProperties;
import com.gazeus.clippercreator.storage.StorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClipGenerationServiceTest {

    @TempDir
    Path storageRoot;

    @Test
    void downloadsPartialSourceWhenPartialSourceDownloadIsEnabled() {
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        ClipRepository clipRepository = mock(ClipRepository.class);
        ProcessRunner processRunner = mock(ProcessRunner.class);
        Project project = project();
        Clip clip = clip(project);
        when(clipRepository.findByProjectOrderByCreatedAtAsc(project)).thenReturn(List.of(clip));

        service(projectRepository, clipRepository, processRunner, true).generate(project);

        List<List<String>> commands = capturedCommands(processRunner);
        assertThat(commands).hasSize(2);
        assertThat(commands.getFirst()).contains("--download-sections");
        assertThat(commands.getFirst()).contains("*00:00:00-00:03:00");
    }

    @Test
    void downloadsFullOriginalWhenPartialSourceDownloadIsDisabled() {
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        ClipRepository clipRepository = mock(ClipRepository.class);
        ProcessRunner processRunner = mock(ProcessRunner.class);
        Project project = project();
        Clip clip = clip(project);
        when(clipRepository.findByProjectOrderByCreatedAtAsc(project)).thenReturn(List.of(clip));

        service(projectRepository, clipRepository, processRunner, false).generate(project);

        List<List<String>> commands = capturedCommands(processRunner);
        assertThat(commands).hasSize(2);
        assertThat(commands.getFirst()).doesNotContain("--download-sections");
        assertThat(commands.getFirst()).contains("https://www.youtube.com/watch?v=abc123XYZ");
    }

    private ClipGenerationService service(ProjectRepository projectRepository,
                                          ClipRepository clipRepository,
                                          ProcessRunner processRunner,
                                          boolean partialSourceDownloadEnabled) {
        StorageProperties storageProperties = new StorageProperties();
        storageProperties.setRoot(storageRoot);
        MediaToolProperties mediaToolProperties = new MediaToolProperties();
        mediaToolProperties.setYtDlp("yt-dlp-test");
        mediaToolProperties.setFfmpeg("ffmpeg-test");
        mediaToolProperties.setPartialSourceDownloadEnabled(partialSourceDownloadEnabled);
        return new ClipGenerationService(
                projectRepository,
                clipRepository,
                new StorageService(storageProperties),
                mediaToolProperties,
                processRunner
        );
    }

    private List<List<String>> capturedCommands(ProcessRunner processRunner) {
        ArgumentCaptor<List<String>> commandCaptor = ArgumentCaptor.captor();
        verify(processRunner, org.mockito.Mockito.times(2))
                .run(commandCaptor.capture(), org.mockito.ArgumentMatchers.any(Path.class), org.mockito.ArgumentMatchers.anyString());
        return commandCaptor.getAllValues();
    }

    private Project project() {
        return new Project(
                new User("creator@example.com", "hash"),
                "Projeto",
                "https://www.youtube.com/watch?v=abc123XYZ",
                "abc123XYZ"
        );
    }

    private Clip clip(Project project) {
        return new Clip(project, "Clip", null, null, 30, 120);
    }
}
