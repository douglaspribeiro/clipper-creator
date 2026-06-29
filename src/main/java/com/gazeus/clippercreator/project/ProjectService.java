package com.gazeus.clippercreator.project;

import com.gazeus.clippercreator.model.User;
import com.gazeus.clippercreator.media.MediaProcessingException;
import com.gazeus.clippercreator.repository.UserRepository;
import com.gazeus.clippercreator.youtube.YoutubeUrlParser;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindingResult;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ClipRepository clipRepository;
    private final UserRepository userRepository;
    private final ClipGenerationService clipGenerationService;

    public ProjectService(ProjectRepository projectRepository,
                          ClipRepository clipRepository,
                          UserRepository userRepository,
                          ClipGenerationService clipGenerationService) {
        this.projectRepository = projectRepository;
        this.clipRepository = clipRepository;
        this.userRepository = userRepository;
        this.clipGenerationService = clipGenerationService;
    }

    @Transactional(readOnly = true)
    public List<Project> listForUser(String email) {
        return projectRepository.findByUserOrderByCreatedAtDesc(loadUser(email));
    }

    @Transactional
    public Project create(String email, ProjectForm form) {
        User user = loadUser(email);
        String youtubeUrl = form.getYoutubeUrl().trim();
        String videoId = YoutubeUrlParser.extractVideoId(youtubeUrl)
                .orElseThrow(() -> new IllegalArgumentException("Invalid YouTube URL"));
        Project project = new Project(user, form.getTitle().trim(), youtubeUrl, videoId);
        return projectRepository.save(project);
    }

    @Transactional
    public Project update(Long projectId, String email, ProjectForm form) {
        Project project = getForUser(projectId, email);
        String youtubeUrl = form.getYoutubeUrl().trim();
        String videoId = YoutubeUrlParser.extractVideoId(youtubeUrl)
                .orElseThrow(() -> new IllegalArgumentException("Invalid YouTube URL"));
        project.updateDetails(form.getTitle().trim(), youtubeUrl, videoId);
        return project;
    }

    @Transactional(readOnly = true)
    public Project getForUser(Long id, String email) {
        User user = loadUser(email);
        return projectRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ProjectNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Clip> listClips(Project project) {
        return clipRepository.findByProjectOrderByCreatedAtAsc(project);
    }

    @Transactional
    public Clip saveClip(Long projectId, String email, ClipForm form, BindingResult bindingResult) {
        if (form.getStartSeconds() != null && form.getEndSeconds() != null
                && form.getEndSeconds() <= form.getStartSeconds()) {
            bindingResult.rejectValue("endSeconds", "clip.timeRange", "Fim deve ser maior que inicio");
        }
        if (bindingResult.hasErrors()) {
            return null;
        }

        Project project = getForUser(projectId, email);
        if (form.getId() != null) {
            Clip clip = clipRepository.findByIdAndProject(form.getId(), project)
                    .orElseThrow(() -> new ProjectNotFoundException(projectId));
            clip.updateDetails(
                    form.getTitle().trim(),
                    cleanOptional(form.getDescription()),
                    cleanOptional(form.getEditingTips()),
                    form.getStartSeconds(),
                    form.getEndSeconds()
            );
            return clip;
        }

        Clip clip = new Clip(
                project,
                form.getTitle().trim(),
                cleanOptional(form.getDescription()),
                cleanOptional(form.getEditingTips()),
                form.getStartSeconds(),
                form.getEndSeconds()
        );
        return clipRepository.save(clip);
    }

    @Transactional
    public void generateClips(Long projectId, String email) {
        generateClips(projectId, email, GenerationProgressSink.noop());
    }

    @Transactional
    public void generateClips(Long projectId, String email, GenerationProgressSink progressSink) {
        Project project = getForUser(projectId, email);
        clipGenerationService.generate(project, progressSink);
    }

    @Transactional(readOnly = true)
    public Clip getClipForUser(Long projectId, Long clipId, String email) {
        Project project = getForUser(projectId, email);
        return clipRepository.findByIdAndProject(clipId, project)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));
    }

    @Transactional(readOnly = true)
    public Resource clipDownload(Long projectId, Long clipId, String email) {
        Clip clip = getClipForUser(projectId, clipId, email);
        return clipFileResource(clip);
    }

    @Transactional(readOnly = true)
    public Resource clipStream(Long projectId, Long clipId, String email) {
        Clip clip = getClipForUser(projectId, clipId, email);
        return clipFileResource(clip);
    }

    @Transactional
    public void keepGeneratedClip(Long projectId, Long clipId, String email) {
        Clip clip = getClipForUser(projectId, clipId, email);
        if (clip.getStatus() != ClipStatus.READY || clip.getOutputPath() == null) {
            throw new MediaProcessingException("Clip ainda nao esta pronto para manter.");
        }
        clip.markGeneratedFileKept();
    }

    @Transactional
    public void deleteGeneratedClip(Long projectId, Long clipId, String email) {
        Clip clip = getClipForUser(projectId, clipId, email);
        if (clip.getOutputPath() != null) {
            deleteClipFileIfExists(clip);
        }
        clip.clearGeneratedFile();
    }

    @Transactional
    public void deleteClip(Long projectId, Long clipId, String email) {
        Clip clip = getClipForUser(projectId, clipId, email);
        if (clip.getOutputPath() != null) {
            deleteClipFileIfExists(clip);
        }
        clipRepository.delete(clip);
    }

    private Resource clipFileResource(Clip clip) {
        if (clip.getStatus() != ClipStatus.READY || clip.getOutputPath() == null) {
            throw new MediaProcessingException("Clip ainda nao esta pronto.");
        }
        Path path = Path.of(clip.getOutputPath());
        if (!Files.exists(path)) {
            throw new MediaProcessingException("Arquivo do clip nao encontrado.");
        }
        return new FileSystemResource(path);
    }

    private void deleteClipFileIfExists(Clip clip) {
        try {
            Files.deleteIfExists(Path.of(clip.getOutputPath()));
        } catch (java.io.IOException e) {
            throw new MediaProcessingException("Nao foi possivel apagar o arquivo do clip.");
        }
    }

    private String cleanOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private User loadUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(email));
    }
}
