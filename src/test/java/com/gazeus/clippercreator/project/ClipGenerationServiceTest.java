package com.gazeus.clippercreator.project;

import com.gazeus.clippercreator.media.MediaToolProperties;
import com.gazeus.clippercreator.media.ProcessRunner;
import com.gazeus.clippercreator.model.User;
import com.gazeus.clippercreator.settings.DownloadQuality;
import com.gazeus.clippercreator.settings.LayerSettings;
import com.gazeus.clippercreator.settings.SettingsService;
import com.gazeus.clippercreator.settings.UserVideoSettings;
import com.gazeus.clippercreator.storage.StorageProperties;
import com.gazeus.clippercreator.storage.StorageService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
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

    @Test
    void generatesOnlyTheRequestedClipFromAPartialDownload() {
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        ClipRepository clipRepository = mock(ClipRepository.class);
        ProcessRunner processRunner = mock(ProcessRunner.class);
        Project project = project();
        Clip clip = clip(project);

        service(projectRepository, clipRepository, processRunner, false)
                .generateSingleClip(project, clip, GenerationProgressSink.noop());

        List<List<String>> commands = capturedCommands(processRunner);
        assertThat(commands).hasSize(2);
        assertThat(commands.getFirst()).contains("--download-sections", "*00:00:00-00:03:00");
        assertThat(commands.getFirst()).doesNotContain(storageRoot.resolve("videos/null/original.mp4").toAbsolutePath().toString());
    }

    @Test
    void reusesMatchingPartialSourceDownloadedForAnotherClip() throws Exception {
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        ClipRepository clipRepository = mock(ClipRepository.class);
        ProcessRunner processRunner = mock(ProcessRunner.class);
        Project project = project();
        Clip clip = clip(project);
        Path reusableSource = storageRoot.resolve("videos/null/sources/clip-previous-0-180.mp4");
        Files.createDirectories(reusableSource.getParent());
        Files.writeString(reusableSource, "video");

        service(projectRepository, clipRepository, processRunner, false)
                .generateSingleClip(project, clip, GenerationProgressSink.noop());

        List<List<String>> commands = capturedCommands(processRunner, 1);
        assertThat(commands).singleElement().satisfies(command -> {
            assertThat(command).doesNotContain("--download-sections");
            assertThat(command).contains(reusableSource.toAbsolutePath().toString());
        });
    }

    @Test
    void exportsClipWithAccurateStartAndDuration() {
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        ClipRepository clipRepository = mock(ClipRepository.class);
        ProcessRunner processRunner = mock(ProcessRunner.class);
        Project project = project();
        Clip clip = clip(project);
        when(clipRepository.findByProjectOrderByCreatedAtAsc(project)).thenReturn(List.of(clip));

        service(projectRepository, clipRepository, processRunner, false).generate(project);

        List<String> command = capturedCommands(processRunner).get(1);
        assertThat(command).containsSubsequence(
                "-i", storageRoot.resolve("videos/null/original.mp4").toAbsolutePath().toString(),
                "-ss", "30",
                "-t", "90"
        );
        assertThat(command).contains("-c:v", "libx264", "-c:a", "aac");
        assertThat(command).doesNotContain("-to", "copy");
    }

    @Test
    void usesUserDownloadQualityForYoutubeDownload() {
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        ClipRepository clipRepository = mock(ClipRepository.class);
        ProcessRunner processRunner = mock(ProcessRunner.class);
        Project project = project();
        Clip clip = clip(project);
        when(clipRepository.findByProjectOrderByCreatedAtAsc(project)).thenReturn(List.of(clip));

        service(projectRepository, clipRepository, processRunner, false, DownloadQuality.P1080).generate(project);

        assertThat(capturedCommands(processRunner).getFirst())
                .contains("bv*[height<=1080]+ba/b[height<=1080]/b");
    }

    @Test
    void exportsVerticalClipWhenProjectVerticalIsEnabled() {
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        ClipRepository clipRepository = mock(ClipRepository.class);
        ProcessRunner processRunner = mock(ProcessRunner.class);
        Project project = project();
        project.updateVerticalSettings(true, new LayerSettings(0, 0, 100, 62, 0, 62, 100, 38));
        Clip clip = clip(project);
        when(clipRepository.findByProjectOrderByCreatedAtAsc(project)).thenReturn(List.of(clip));

        service(projectRepository, clipRepository, processRunner, false).generate(project);

        List<List<String>> commands = capturedCommands(processRunner, 3);
        assertThat(commands.get(1)).contains("-c:v", "libx264");
        assertThat(commands.get(1)).doesNotContain("-filter_complex");
        assertThat(commands.get(2)).contains("-filter_complex");
        assertThat(commands.get(2)).contains("libx264");
        assertThat(commands.get(2)).doesNotContain("-c", "copy");
        assertThat(clip.getOutputPath()).endsWith("clip-null.mp4");
        assertThat(clip.getVerticalOutputPath()).endsWith("clip-null-vertical.mp4");
    }

    @Test
    void exportsVerticalClipWithDynamicSourceLayersWhenConfigured() {
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        ClipRepository clipRepository = mock(ClipRepository.class);
        ProcessRunner processRunner = mock(ProcessRunner.class);
        Project project = project();
        project.updateVerticalSettings(true,
                new LayerSettings(0, 0, 100, 100, 64, 68, 32, 18),
                """
                        [
                          {"name":"Principal","sourceX":10,"sourceY":20,"sourceWidth":50,"sourceHeight":40,"targetX":0,"targetY":0,"targetWidth":100,"targetHeight":70,"zIndex":0},
                          {"name":"Camera","sourceX":70,"sourceY":5,"sourceWidth":20,"sourceHeight":20,"targetX":60,"targetY":72,"targetWidth":35,"targetHeight":20,"zIndex":1}
                        ]
                        """);
        Clip clip = clip(project);
        when(clipRepository.findByProjectOrderByCreatedAtAsc(project)).thenReturn(List.of(clip));

        service(projectRepository, clipRepository, processRunner, false).generate(project);

        List<String> ffmpegCommand = capturedCommands(processRunner, 3).get(2);
        String filter = ffmpegCommand.get(ffmpegCommand.indexOf("-filter_complex") + 1);
        assertThat(filter).contains("crop=iw*0.5000:ih*0.4000:iw*0.1000:ih*0.2000");
        assertThat(filter).contains("overlay=0:0");
        assertThat(filter).contains("overlay=648:1382");
    }

    @Test
    void clipVerticalOverrideCanEnableVerticalWhenProjectIsDisabled() {
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        ClipRepository clipRepository = mock(ClipRepository.class);
        ProcessRunner processRunner = mock(ProcessRunner.class);
        Project project = project();
        Clip clip = clip(project);
        clip.updateVerticalLayout(true, """
                [
                  {"name":"Clip","sourceX":25,"sourceY":10,"sourceWidth":50,"sourceHeight":50,"targetX":0,"targetY":0,"targetWidth":100,"targetHeight":100,"zIndex":0}
                ]
                """);
        when(clipRepository.findByProjectOrderByCreatedAtAsc(project)).thenReturn(List.of(clip));

        service(projectRepository, clipRepository, processRunner, false).generate(project);

        List<String> ffmpegCommand = capturedCommands(processRunner, 3).get(2);
        String filter = ffmpegCommand.get(ffmpegCommand.indexOf("-filter_complex") + 1);
        assertThat(filter).contains("crop=iw*0.5000:ih*0.5000:iw*0.2500:ih*0.1000");
        assertThat(clip.getVerticalOutputPath()).endsWith("clip-null-vertical.mp4");
    }

    @Test
    void clipVerticalOverrideCanDisableVerticalWhenProjectIsEnabled() {
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        ClipRepository clipRepository = mock(ClipRepository.class);
        ProcessRunner processRunner = mock(ProcessRunner.class);
        Project project = project();
        project.updateVerticalSettings(true, new LayerSettings(0, 0, 100, 100, 64, 68, 32, 18));
        Clip clip = clip(project);
        clip.updateVerticalLayout(false, null);
        when(clipRepository.findByProjectOrderByCreatedAtAsc(project)).thenReturn(List.of(clip));

        service(projectRepository, clipRepository, processRunner, false).generate(project);

        assertThat(capturedCommands(processRunner)).hasSize(2);
        assertThat(clip.getVerticalOutputPath()).isNull();
    }

    @Test
    void regeneratesOnlyVerticalFromExistingHorizontalClip() throws Exception {
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        ClipRepository clipRepository = mock(ClipRepository.class);
        ProcessRunner processRunner = mock(ProcessRunner.class);
        Project project = project();
        project.updateVerticalSettings(true, new LayerSettings(0, 0, 100, 100, 64, 68, 32, 18));
        Clip clip = clip(project);
        Path horizontal = storageRoot.resolve("existing-horizontal.mp4");
        Files.writeString(horizontal, "video");
        clip.markReady(horizontal.toString());

        service(projectRepository, clipRepository, processRunner, false).regenerateVertical(project, clip);

        List<List<String>> commands = capturedCommands(processRunner, 1);
        assertThat(commands.getFirst()).contains("-filter_complex");
        assertThat(commands.getFirst()).contains(horizontal.toAbsolutePath().toString());
        assertThat(clip.getVerticalOutputPath()).endsWith("clip-null-vertical.mp4");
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
                mock(ClipCollectionRepository.class),
                new StorageService(storageProperties),
                mediaToolProperties,
                processRunner,
                settingsService(DownloadQuality.P720),
                new ObjectMapper()
        );
    }

    private ClipGenerationService service(ProjectRepository projectRepository,
                                          ClipRepository clipRepository,
                                          ProcessRunner processRunner,
                                          boolean partialSourceDownloadEnabled,
                                          DownloadQuality downloadQuality) {
        StorageProperties storageProperties = new StorageProperties();
        storageProperties.setRoot(storageRoot);
        MediaToolProperties mediaToolProperties = new MediaToolProperties();
        mediaToolProperties.setYtDlp("yt-dlp-test");
        mediaToolProperties.setFfmpeg("ffmpeg-test");
        mediaToolProperties.setPartialSourceDownloadEnabled(partialSourceDownloadEnabled);
        return new ClipGenerationService(
                projectRepository,
                clipRepository,
                mock(ClipCollectionRepository.class),
                new StorageService(storageProperties),
                mediaToolProperties,
                processRunner,
                settingsService(downloadQuality),
                new ObjectMapper()
        );
    }

    private SettingsService settingsService(DownloadQuality downloadQuality) {
        SettingsService settingsService = mock(SettingsService.class);
        UserVideoSettings settings = new UserVideoSettings(new User("creator@example.com", "hash"));
        settings.updateDownloadQuality(downloadQuality);
        when(settingsService.videoSettingsFor(any(User.class))).thenReturn(settings);
        return settingsService;
    }

    private List<List<String>> capturedCommands(ProcessRunner processRunner) {
        return capturedCommands(processRunner, 2);
    }

    private List<List<String>> capturedCommands(ProcessRunner processRunner, int times) {
        ArgumentCaptor<List<String>> commandCaptor = ArgumentCaptor.captor();
        verify(processRunner, org.mockito.Mockito.times(times))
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
