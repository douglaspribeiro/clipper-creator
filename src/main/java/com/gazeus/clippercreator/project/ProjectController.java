package com.gazeus.clippercreator.project;

import com.gazeus.clippercreator.media.MediaProcessingException;
import com.gazeus.clippercreator.settings.SettingsService;
import com.gazeus.clippercreator.settings.SocialPlatform;
import com.gazeus.clippercreator.settings.UserSocialAccount;
import com.gazeus.clippercreator.settings.VerticalLayerForm;
import com.gazeus.clippercreator.youtube.YouTubePublishingException;
import com.gazeus.clippercreator.youtube.YouTubePublishingService;
import com.gazeus.clippercreator.youtube.YoutubeUrlParser;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ContentDisposition;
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
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@Controller
public class ProjectController {

    private final ProjectService projectService;
    private final ClipGenerationJobService clipGenerationJobService;
    private final SettingsService settingsService;
    private final YouTubePublishingService youTubePublishingService;

    public ProjectController(ProjectService projectService,
                             ClipGenerationJobService clipGenerationJobService,
                             SettingsService settingsService,
                             YouTubePublishingService youTubePublishingService) {
        this.projectService = projectService;
        this.clipGenerationJobService = clipGenerationJobService;
        this.settingsService = settingsService;
        this.youTubePublishingService = youTubePublishingService;
    }

    @InitBinder("clipForm")
    public void initClipFormBinder(WebDataBinder binder) {
        binder.registerCustomEditor(Integer.class, "startSeconds", new DigitsOnlyIntegerEditor());
        binder.registerCustomEditor(Integer.class, "endSeconds", new DigitsOnlyIntegerEditor());
    }

    @InitBinder("verticalLayerForm")
    public void initVerticalLayerFormBinder(WebDataBinder binder) {
        binder.registerCustomEditor(Integer.class, "mainX", new DigitsOnlyIntegerEditor());
        binder.registerCustomEditor(Integer.class, "mainY", new DigitsOnlyIntegerEditor());
        binder.registerCustomEditor(Integer.class, "mainWidth", new DigitsOnlyIntegerEditor());
        binder.registerCustomEditor(Integer.class, "mainHeight", new DigitsOnlyIntegerEditor());
        binder.registerCustomEditor(Integer.class, "cameraX", new DigitsOnlyIntegerEditor());
        binder.registerCustomEditor(Integer.class, "cameraY", new DigitsOnlyIntegerEditor());
        binder.registerCustomEditor(Integer.class, "cameraWidth", new DigitsOnlyIntegerEditor());
        binder.registerCustomEditor(Integer.class, "cameraHeight", new DigitsOnlyIntegerEditor());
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

    @PostMapping("/projects/{id}/vertical")
    public String updateVertical(@PathVariable Long id,
                                 @Valid @ModelAttribute("verticalLayerForm") VerticalLayerForm verticalLayerForm,
                                 BindingResult bindingResult,
                                 Authentication authentication,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        Project project = projectService.getForUser(id, authentication.getName());
        projectService.updateVerticalSettings(id, authentication.getName(), verticalLayerForm, bindingResult);
        if (bindingResult.hasErrors()) {
            prepareProject(authentication, model, project, new ClipForm(), defaultProjectForm(project), verticalLayerForm);
            return "projects/show";
        }

        redirectAttributes.addFlashAttribute(verticalLayerForm.getSaveScope().name().equals("GLOBAL")
                ? "verticalGlobalUpdated"
                : "verticalUpdated", true);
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

    @PostMapping("/projects/{projectId}/gemini-import")
    public String importGemini(@PathVariable Long projectId,
                               @Valid @ModelAttribute("geminiImportForm") GeminiImportForm geminiImportForm,
                               BindingResult bindingResult,
                               Authentication authentication,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        Project project = projectService.getForUser(projectId, authentication.getName());
        if (bindingResult.hasErrors()) {
            prepareProject(authentication, model, project, new ClipForm());
            return "projects/show";
        }
        try {
            int imported = projectService.importGeminiJson(projectId, authentication.getName(), geminiImportForm);
            redirectAttributes.addFlashAttribute("geminiImported", true);
            redirectAttributes.addFlashAttribute("geminiImportedCount", imported);
        } catch (MediaProcessingException e) {
            bindingResult.reject("gemini.invalid", e.getMessage());
            model.addAttribute("geminiImportForm", geminiImportForm);
            prepareProject(authentication, model, project, new ClipForm());
            return "projects/show";
        }
        return "redirect:/projects/" + projectId;
    }

    @PostMapping("/projects/{projectId}/clips/{clipId}/vertical")
    public String updateClipVertical(@PathVariable Long projectId,
                                     @PathVariable Long clipId,
                                     @Valid @ModelAttribute("verticalLayerForm") VerticalLayerForm verticalLayerForm,
                                     BindingResult bindingResult,
                                     Authentication authentication,
                                     Model model,
                                     RedirectAttributes redirectAttributes) {
        Project project = projectService.getForUser(projectId, authentication.getName());
        projectService.updateClipVerticalSettings(projectId, clipId, authentication.getName(), verticalLayerForm, bindingResult);
        if (bindingResult.hasErrors()) {
            prepareProject(authentication, model, project, new ClipForm(), defaultProjectForm(project), verticalLayerForm);
            return "projects/show";
        }

        redirectAttributes.addFlashAttribute("clipVerticalUpdated", true);
        return "redirect:/projects/" + projectId;
    }

    @PostMapping("/projects/{projectId}/clips/{clipId}/vertical/regenerate")
    public String regenerateClipVertical(@PathVariable Long projectId,
                                         @PathVariable Long clipId,
                                         @Valid @ModelAttribute("verticalLayerForm") VerticalLayerForm verticalLayerForm,
                                         BindingResult bindingResult,
                                         Authentication authentication,
                                         Model model,
                                         RedirectAttributes redirectAttributes) {
        Project project = projectService.getForUser(projectId, authentication.getName());
        projectService.updateClipVerticalSettings(projectId, clipId, authentication.getName(), verticalLayerForm, bindingResult);
        if (bindingResult.hasErrors()) {
            prepareProject(authentication, model, project, new ClipForm(), defaultProjectForm(project), verticalLayerForm);
            return "projects/show";
        }

        GenerationJobSnapshot job = clipGenerationJobService.enqueueVerticalRegeneration(projectId, clipId, authentication.getName());
        redirectAttributes.addFlashAttribute("generationQueued", true);
        redirectAttributes.addFlashAttribute("generationMessage", job.message());
        return "redirect:/projects/" + projectId;
    }

    @PostMapping("/projects/{projectId}/clips/{clipId}/vertical/regenerate-saved")
    public String regenerateSavedClipVertical(@PathVariable Long projectId,
                                              @PathVariable Long clipId,
                                              Authentication authentication,
                                              RedirectAttributes redirectAttributes) {
        projectService.getClipForUser(projectId, clipId, authentication.getName());
        GenerationJobSnapshot job = clipGenerationJobService.enqueueVerticalRegeneration(projectId, clipId, authentication.getName());
        redirectAttributes.addFlashAttribute("generationQueued", true);
        redirectAttributes.addFlashAttribute("generationMessage", job.message());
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

    @PostMapping("/projects/{projectId}/clips/{clipId}/generate")
    public String generateClip(@PathVariable Long projectId,
                               @PathVariable Long clipId,
                               Authentication authentication,
                               RedirectAttributes redirectAttributes) {
        projectService.getClipForUser(projectId, clipId, authentication.getName());
        GenerationJobSnapshot job = clipGenerationJobService.enqueueClip(projectId, clipId, authentication.getName());
        redirectAttributes.addFlashAttribute("generationQueued", true);
        redirectAttributes.addFlashAttribute("generationMessage", job.message());
        return "redirect:/projects/" + projectId;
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
        Clip clip = projectService.getClipForUser(projectId, clipId, authentication.getName());
        Resource resource = projectService.clipDownload(projectId, clipId, authentication.getName());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, downloadDisposition(clip, "horizontal"))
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

    @GetMapping("/projects/{projectId}/clips/{clipId}/vertical/watch")
    public ResponseEntity<Resource> watchVerticalClip(@PathVariable Long projectId,
                                                      @PathVariable Long clipId,
                                                      Authentication authentication) {
        Resource resource = projectService.verticalClipStream(projectId, clipId, authentication.getName());
        return ResponseEntity.ok()
                .contentType(MediaType.valueOf("video/mp4"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }

    @GetMapping("/projects/{projectId}/clips/{clipId}/vertical/download")
    public ResponseEntity<Resource> downloadVerticalClip(@PathVariable Long projectId,
                                                         @PathVariable Long clipId,
                                                         Authentication authentication) {
        Clip clip = projectService.getClipForUser(projectId, clipId, authentication.getName());
        Resource resource = projectService.verticalClipStream(projectId, clipId, authentication.getName());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, downloadDisposition(clip, "vertical"))
                .body(resource);
    }

    private String downloadDisposition(Clip clip, String format) {
        String baseName = clip.getTitle().replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", " ")
                .trim()
                .replaceAll("\\s+", " ");
        if (baseName.isEmpty()) {
            baseName = "clip-" + clip.getId();
        }
        return ContentDisposition.attachment()
                .filename(baseName + "-" + format + ".mp4", StandardCharsets.UTF_8)
                .build()
                .toString();
    }

    @GetMapping("/projects/{projectId}/collections/{collectionId}/download")
    public ResponseEntity<Resource> downloadCollection(@PathVariable Long projectId,
                                                       @PathVariable Long collectionId,
                                                       Authentication authentication) {
        Resource resource = projectService.collectionDownload(projectId, collectionId, authentication.getName());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }

    @GetMapping("/projects/{projectId}/collections/{collectionId}/watch")
    public ResponseEntity<Resource> watchCollection(@PathVariable Long projectId,
                                                    @PathVariable Long collectionId,
                                                    Authentication authentication) {
        Resource resource = projectService.collectionDownload(projectId, collectionId, authentication.getName());
        return ResponseEntity.ok()
                .contentType(MediaType.valueOf("video/mp4"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }

    @GetMapping("/projects/{projectId}/source/watch")
    public ResponseEntity<Resource> watchSource(@PathVariable Long projectId,
                                                Authentication authentication) {
        Resource resource;
        try {
            resource = projectService.sourceStream(projectId, authentication.getName());
        } catch (MediaProcessingException e) {
            return ResponseEntity.notFound().build();
        }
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

    @PostMapping("/projects/{projectId}/clips/{clipId}/post/{platform}")
    public String postClip(@PathVariable Long projectId,
                           @PathVariable Long clipId,
                           @PathVariable SocialPlatform platform,
                           Authentication authentication,
                           RedirectAttributes redirectAttributes) {
        if (platform == SocialPlatform.YOUTUBE) {
            try {
                String youtubeVideoId = youTubePublishingService.publishClip(projectId, clipId, authentication.getName());
                redirectAttributes.addFlashAttribute("socialPostSuccess",
                        "Video enviado para o YouTube como privado. ID: " + youtubeVideoId);
            } catch (YouTubePublishingException e) {
                redirectAttributes.addFlashAttribute("socialPostError", e.getMessage());
            }
            return "redirect:/projects/" + projectId;
        }

        projectService.getClipForUser(projectId, clipId, authentication.getName());
        redirectAttributes.addFlashAttribute("socialPostPending", platform.getLabel());
        return "redirect:/projects/" + projectId;
    }

    private void prepareProject(Authentication authentication, Model model, Project project, ClipForm clipForm) {
        prepareProject(authentication, model, project, clipForm, defaultProjectForm(project));
    }

    private void prepareProject(Authentication authentication, Model model, Project project,
                                ClipForm clipForm, ProjectForm projectEditForm) {
        prepareProject(authentication, model, project, clipForm, projectEditForm, defaultVerticalLayerForm(project));
    }

    private void prepareProject(Authentication authentication, Model model, Project project,
                                ClipForm clipForm, ProjectForm projectEditForm, VerticalLayerForm verticalLayerForm) {
        model.addAttribute("email", authentication.getName());
        model.addAttribute("project", project);
        model.addAttribute("clipForm", clipForm);
        if (!model.containsAttribute("geminiImportForm")) {
            model.addAttribute("geminiImportForm", new GeminiImportForm());
        }
        model.addAttribute("geminiPrompt", geminiPrompt());
        model.addAttribute("projectEditForm", projectEditForm);
        model.addAttribute("verticalLayerForm", verticalLayerForm);
        model.addAttribute("sourcePreviewAvailable", projectService.isSourcePreviewAvailable(project));
        model.addAttribute("clips", projectService.listIndividualClips(project));
        List<ClipCollection> collections = projectService.listCollections(project);
        model.addAttribute("collections", collections);
        java.util.Map<Long, List<Clip>> collectionItems = new java.util.LinkedHashMap<>();
        collections.forEach(collection -> collectionItems.put(collection.getId(), projectService.listCollectionItems(collection)));
        model.addAttribute("collectionItems", collectionItems);
        model.addAttribute("hasGenerationItems", !projectService.listClips(project).isEmpty());
        model.addAttribute("youtubeEmbedUrl", YoutubeUrlParser.embedUrl(projectEditForm.getYoutubeUrl()).orElse(""));
        Map<SocialPlatform, UserSocialAccount> socialAccounts = settingsService.socialAccountsByPlatform(authentication.getName());
        model.addAttribute("instagramConfigured", isConfigured(socialAccounts, SocialPlatform.INSTAGRAM));
        model.addAttribute("youtubeConfigured", isYouTubeConfigured(socialAccounts));
        model.addAttribute("tiktokConfigured", isConfigured(socialAccounts, SocialPlatform.TIKTOK));
    }

    private ProjectForm defaultProjectForm(Project project) {
        ProjectForm projectForm = new ProjectForm();
        projectForm.setTitle(project.getTitle());
        projectForm.setYoutubeUrl(project.getYoutubeUrl());
        return projectForm;
    }

    private VerticalLayerForm defaultVerticalLayerForm(Project project) {
        VerticalLayerForm form = new VerticalLayerForm();
        form.setVerticalEnabled(project.isVerticalEnabled());
        form.setMainX(project.getMainLayerXPercent());
        form.setMainY(project.getMainLayerYPercent());
        form.setMainWidth(project.getMainLayerWidthPercent());
        form.setMainHeight(project.getMainLayerHeightPercent());
        form.setCameraX(project.getCameraLayerXPercent());
        form.setCameraY(project.getCameraLayerYPercent());
        form.setCameraWidth(project.getCameraLayerWidthPercent());
        form.setCameraHeight(project.getCameraLayerHeightPercent());
        form.setLayersJson(project.getVerticalLayersJson());
        return form;
    }

    private boolean isConfigured(Map<SocialPlatform, UserSocialAccount> socialAccounts, SocialPlatform platform) {
        UserSocialAccount account = socialAccounts.get(platform);
        return account != null && account.isEnabled();
    }

    private boolean isYouTubeConfigured(Map<SocialPlatform, UserSocialAccount> socialAccounts) {
        UserSocialAccount account = socialAccounts.get(SocialPlatform.YOUTUBE);
        return account != null && account.isEnabled() && account.hasRefreshToken();
    }

    private String geminiPrompt() {
        return """
# FORMATO DE SAIDA OBRIGATORIO (JSON)

Alem da analise textual, a resposta final DEVE obrigatoriamente conter um JSON valido e parseavel, sem comentarios e sem markdown dentro do JSON.

O JSON sera utilizado posteriormente por sistemas automatizados para geracao de cortes, thumbnails e publicacao.

A estrutura deve ser a seguinte:

{
  "video_info": {
    "titulo_live": "",
    "tipo_conteudo": "",
    "data_analise": ""
  },
  "cortes_individuais": [
    {
      "prioridade": 1,
      "categoria": "kill|clutch|fail|humor|chat|drama|opiniao|tutorial|win|meme|susto|outro",
      "titulo": "",
      "thumbnail_text": "",
      "inicio_segundos": 0,
      "fim_segundos": 0,
      "duracao_segundos": 0,
      "formato": "horizontal|vertical|ambos",
      "objetivo_video": "",
      "descricao": "",
      "gancho_inicial": "",
      "dicas_edicao": [""],
      "legenda_sugerida": "",
      "tags_sugeridas": [""],
      "nota_viral": 0,
      "emocao_principal": "",
      "potencial": {
        "retencao": 0,
        "comentarios": 0,
        "compartilhamentos": 0,
        "inscritos": 0
      }
    }
  ],
  "videos_colecao": [
    {
      "prioridade": 1,
      "categoria": "colecao",
      "titulo": "",
      "thumbnail_text": "",
      "tema": "",
      "formato": "horizontal|vertical|ambos",
      "duracao_total_segundos": 0,
      "objetivo_video": "",
      "descricao": "",
      "gancho_inicial": "",
      "dicas_edicao": [""],
      "legenda_sugerida": "",
      "tags_sugeridas": [""],
      "nota_viral": 0,
      "cortes": [
        {
          "categoria": "kill|clutch|fail|humor|chat|drama|opiniao|tutorial|win|meme|susto|outro",
          "inicio_segundos": 0,
          "fim_segundos": 0,
          "duracao_segundos": 0,
          "descricao": ""
        }
      ]
    }
  ],
  "ranking_final": {
    "melhor_short": "",
    "melhor_video_horizontal": "",
    "melhor_colecao": "",
    "maior_potencial_viral": "",
    "maior_potencial_retencao": "",
    "maior_potencial_comentarios": "",
    "maior_potencial_compartilhamentos": ""
  }
}

Campos adicionais:

categoria deve usar obrigatoriamente uma destas categorias: kill, clutch, fail, humor, chat, drama, opiniao, tutorial, win, meme, susto, troll, rage, gameplay, historia, emocao, colecao, outro.

thumbnail_text: maximo de 5 palavras, letras maiusculas preferencialmente, altamente emocional, facil de ler e focado em CTR.

Regras obrigatorias:
- O JSON deve ser valido.
- Nao utilize comentarios.
- Nao omita campos.
- prioridade representa ordem de importancia.
- tempos em segundos absolutos.
- formato deve conter apenas horizontal, vertical ou ambos.
- nota_viral de 0 a 10.
- tags devem conter hashtags e palavras-chave.
- videos_colecao devem conter a lista completa dos pequenos cortes utilizados.
- Ordene tudo do maior potencial viral para o menor.
- Priorize retencao, compartilhamentos, comentarios e CTR.
- Pense como um editor profissional de canais gamers com milhoes de visualizacoes.
""";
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
