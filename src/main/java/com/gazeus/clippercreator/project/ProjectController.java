package com.gazeus.clippercreator.project;

import com.gazeus.clippercreator.media.MediaProcessingException;
import com.gazeus.clippercreator.youtube.YoutubeUrlParser;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.beans.PropertyEditorSupport;
import java.util.List;

@Controller
public class ProjectController {

    private final ProjectService projectService;
    private final ClipGenerationJobService clipGenerationJobService;

    public ProjectController(ProjectService projectService,
                             ClipGenerationJobService clipGenerationJobService) {
        this.projectService = projectService;
        this.clipGenerationJobService = clipGenerationJobService;
    }

    @InitBinder("clipForm")
    public void initClipFormBinder(WebDataBinder binder) {
        binder.registerCustomEditor(Integer.class, "startSeconds", new DigitsOnlyIntegerEditor());
        binder.registerCustomEditor(Integer.class, "endSeconds", new DigitsOnlyIntegerEditor());
    }

    @GetMapping("/")
    public String dashboard(Authentication authentication, Model model) {
        prepareDashboard(authentication, model, new ProjectForm());
        return "projects/index";
    }

    @PostMapping("/projects")
    public String create(@Valid @ModelAttribute("projectForm") ProjectForm projectForm,
                         BindingResult bindingResult,
                         Authentication authentication,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            prepareDashboard(authentication, model, projectForm);
            return "projects/index";
        }

        Project project = projectService.create(authentication.getName(), projectForm);
        redirectAttributes.addFlashAttribute("created", true);
        return "redirect:/projects/" + project.getId();
    }

    @GetMapping("/projects/{id}")
    public String show(@PathVariable Long id, Authentication authentication, Model model) {
        Project project = projectService.getForUser(id, authentication.getName());
        prepareProject(authentication, model, project, new ClipForm());
        return "projects/show";
    }

    @PostMapping("/projects/{id}/edit")
    public String updateProject(@PathVariable Long id,
                                @Valid @ModelAttribute("projectEditForm") ProjectForm projectForm,
                                BindingResult bindingResult,
                                Authentication authentication,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        Project project = projectService.getForUser(id, authentication.getName());
        if (bindingResult.hasErrors()) {
            prepareProject(authentication, model, project, new ClipForm(), projectForm);
            return "projects/show";
        }

        projectService.update(id, authentication.getName(), projectForm);
        redirectAttributes.addFlashAttribute("projectUpdated", true);
        return "redirect:/projects/" + id;
    }

    @PostMapping("/projects/{projectId}/clips")
    public String createClip(@PathVariable Long projectId,
                             @Valid @ModelAttribute("clipForm") ClipForm clipForm,
                             BindingResult bindingResult,
                             Authentication authentication,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        Project project = projectService.getForUser(projectId, authentication.getName());
        projectService.saveClip(projectId, authentication.getName(), clipForm, bindingResult);
        if (bindingResult.hasErrors()) {
            prepareProject(authentication, model, project, clipForm);
            return "projects/show";
        }
        redirectAttributes.addFlashAttribute(clipForm.getId() == null ? "clipCreated" : "clipUpdated", true);
        return "redirect:/projects/" + projectId;
    }

    @PostMapping("/projects/{id}/generate")
    public String generate(@PathVariable Long id,
                           Authentication authentication,
                           RedirectAttributes redirectAttributes) {
        projectService.getForUser(id, authentication.getName());
        GenerationJobSnapshot job = clipGenerationJobService.enqueue(id, authentication.getName());
        redirectAttributes.addFlashAttribute("generationQueued", true);
        redirectAttributes.addFlashAttribute("generationMessage", job.message());
        return "redirect:/projects/" + id;
    }

    @GetMapping("/projects/{id}/generation-status")
    @ResponseBody
    public GenerationStatusResponse generationStatus(@PathVariable Long id, Authentication authentication) {
        Project project = projectService.getForUser(id, authentication.getName());
        List<Clip> clips = projectService.listClips(project);
        GenerationJobSnapshot job = clipGenerationJobService.snapshot(id);
        Long currentClipId = job == null ? null : job.currentClipId();
        List<GenerationStatusResponse.ClipStatusItem> clipItems = clips.stream()
                .map(clip -> new GenerationStatusResponse.ClipStatusItem(
                        clip.getId(),
                        clip.getTitle(),
                        clip.getStartSeconds(),
                        clip.getEndSeconds(),
                        clip.getStatus().name(),
                        clip.getId().equals(currentClipId)
                ))
                .toList();
        return new GenerationStatusResponse(
                job,
                project.getStatus().name(),
                clips.size(),
                clips.stream().filter(clip -> clip.getStatus() == ClipStatus.READY).count(),
                clips.stream().filter(clip -> clip.getStatus() == ClipStatus.FAILED).count(),
                clips.stream().filter(clip -> clip.getStatus() == ClipStatus.EXPORTING).count(),
                clipItems
        );
    }

    @GetMapping("/projects/{projectId}/clips/{clipId}/download")
    public ResponseEntity<Resource> downloadClip(@PathVariable Long projectId,
                                                 @PathVariable Long clipId,
                                                 Authentication authentication) {
        Resource resource = projectService.clipDownload(projectId, clipId, authentication.getName());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }

    @GetMapping("/projects/{projectId}/clips/{clipId}/watch")
    public ResponseEntity<Resource> watchClip(@PathVariable Long projectId,
                                              @PathVariable Long clipId,
                                              Authentication authentication) {
        Resource resource = projectService.clipStream(projectId, clipId, authentication.getName());
        return ResponseEntity.ok()
                .contentType(MediaType.valueOf("video/mp4"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }

    @PostMapping("/projects/{projectId}/clips/{clipId}/keep")
    public String keepClip(@PathVariable Long projectId,
                           @PathVariable Long clipId,
                           Authentication authentication,
                           RedirectAttributes redirectAttributes) {
        projectService.keepGeneratedClip(projectId, clipId, authentication.getName());
        redirectAttributes.addFlashAttribute("clipKept", true);
        return "redirect:/projects/" + projectId;
    }

    @PostMapping("/projects/{projectId}/clips/{clipId}/delete-file")
    public String deleteClipFile(@PathVariable Long projectId,
                                 @PathVariable Long clipId,
                                 Authentication authentication,
                                 RedirectAttributes redirectAttributes) {
        projectService.deleteGeneratedClip(projectId, clipId, authentication.getName());
        redirectAttributes.addFlashAttribute("clipFileDeleted", true);
        return "redirect:/projects/" + projectId;
    }

    @PostMapping("/projects/{projectId}/clips/{clipId}/delete")
    public String deleteClip(@PathVariable Long projectId,
                             @PathVariable Long clipId,
                             Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        projectService.deleteClip(projectId, clipId, authentication.getName());
        redirectAttributes.addFlashAttribute("clipDeleted", true);
        return "redirect:/projects/" + projectId;
    }

    private void prepareProject(Authentication authentication, Model model, Project project, ClipForm clipForm) {
        ProjectForm projectForm = new ProjectForm();
        projectForm.setTitle(project.getTitle());
        projectForm.setYoutubeUrl(project.getYoutubeUrl());
        prepareProject(authentication, model, project, clipForm, projectForm);
    }

    private void prepareProject(Authentication authentication, Model model, Project project,
                                ClipForm clipForm, ProjectForm projectEditForm) {
        model.addAttribute("email", authentication.getName());
        model.addAttribute("project", project);
        model.addAttribute("clipForm", clipForm);
        model.addAttribute("projectEditForm", projectEditForm);
        model.addAttribute("clips", projectService.listClips(project));
        model.addAttribute("youtubeEmbedUrl", YoutubeUrlParser.embedUrl(projectEditForm.getYoutubeUrl()).orElse(""));
    }

    @ExceptionHandler(ProjectNotFoundException.class)
    public String notFound() {
        return "redirect:/";
    }

    private void prepareDashboard(Authentication authentication, Model model, ProjectForm projectForm) {
        model.addAttribute("email", authentication.getName());
        model.addAttribute("projectForm", projectForm);
        model.addAttribute("projects", projectService.listForUser(authentication.getName()));
    }

    private static final class DigitsOnlyIntegerEditor extends PropertyEditorSupport {

        @Override
        public void setAsText(String text) {
            if (text == null || text.isBlank()) {
                setValue(null);
                return;
            }
            String digitsOnly = text.replaceAll("\\D", "");
            setValue(digitsOnly.isBlank() ? null : Integer.valueOf(digitsOnly));
        }
    }
}
