package com.gazeus.clippercreator.project;

import jakarta.validation.Valid;
import com.gazeus.clippercreator.youtube.YoutubeUrlParser;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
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

    @PostMapping("/projects/{id}/clips")
    public String createClip(@PathVariable Long id,
                             @Valid @ModelAttribute("clipForm") ClipForm clipForm,
                             BindingResult bindingResult,
                             Authentication authentication,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        Project project = projectService.getForUser(id, authentication.getName());
        projectService.createClip(id, authentication.getName(), clipForm, bindingResult);
        if (bindingResult.hasErrors()) {
            prepareProject(authentication, model, project, clipForm);
            return "projects/show";
        }
        redirectAttributes.addFlashAttribute("clipCreated", true);
        return "redirect:/projects/" + id;
    }

    private void prepareProject(Authentication authentication, Model model, Project project, ClipForm clipForm) {
        model.addAttribute("email", authentication.getName());
        model.addAttribute("project", project);
        model.addAttribute("clipForm", clipForm);
        model.addAttribute("clips", projectService.listClips(project));
        model.addAttribute("youtubeEmbedUrl", YoutubeUrlParser.embedUrl(project.getYoutubeUrl()).orElse(""));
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
}
