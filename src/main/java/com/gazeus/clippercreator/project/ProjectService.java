package com.gazeus.clippercreator.project;

import com.gazeus.clippercreator.model.User;
import com.gazeus.clippercreator.repository.UserRepository;
import com.gazeus.clippercreator.youtube.YoutubeUrlParser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindingResult;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.List;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ClipRepository clipRepository;
    private final UserRepository userRepository;

    public ProjectService(ProjectRepository projectRepository, ClipRepository clipRepository, UserRepository userRepository) {
        this.projectRepository = projectRepository;
        this.clipRepository = clipRepository;
        this.userRepository = userRepository;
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
    public Clip createClip(Long projectId, String email, ClipForm form, BindingResult bindingResult) {
        if (form.getStartSeconds() != null && form.getEndSeconds() != null
                && form.getEndSeconds() <= form.getStartSeconds()) {
            bindingResult.rejectValue("endSeconds", "clip.timeRange", "Fim deve ser maior que inicio");
        }
        if (bindingResult.hasErrors()) {
            return null;
        }

        Project project = getForUser(projectId, email);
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
