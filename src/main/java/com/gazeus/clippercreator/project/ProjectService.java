package com.gazeus.clippercreator.project;

import com.gazeus.clippercreator.model.User;
import com.gazeus.clippercreator.media.MediaProcessingException;
import com.gazeus.clippercreator.repository.UserRepository;
import com.gazeus.clippercreator.settings.LayerSaveScope;
import com.gazeus.clippercreator.settings.SettingsService;
import com.gazeus.clippercreator.settings.UserVideoSettings;
import com.gazeus.clippercreator.settings.VerticalLayerForm;
import com.gazeus.clippercreator.storage.StorageService;
import com.gazeus.clippercreator.youtube.YoutubeUrlParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindingResult;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ClipRepository clipRepository;
    private final ClipCollectionRepository clipCollectionRepository;
    private final UserRepository userRepository;
    private final ClipGenerationService clipGenerationService;
    private final SettingsService settingsService;
    private final ObjectMapper objectMapper;
    private final StorageService storageService;

    public ProjectService(ProjectRepository projectRepository,
                          ClipRepository clipRepository,
                          ClipCollectionRepository clipCollectionRepository,
                          UserRepository userRepository,
                          ClipGenerationService clipGenerationService,
                          SettingsService settingsService,
                          ObjectMapper objectMapper,
                          StorageService storageService) {
        this.projectRepository = projectRepository;
        this.clipRepository = clipRepository;
        this.clipCollectionRepository = clipCollectionRepository;
        this.userRepository = userRepository;
        this.clipGenerationService = clipGenerationService;
        this.settingsService = settingsService;
        this.objectMapper = objectMapper;
        this.storageService = storageService;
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
        UserVideoSettings settings = settingsService.videoSettingsFor(user);
        project.updateVerticalSettings(settings.isVerticalEnabled(), settings.layerSettings(), settings.getVerticalLayersJson());
        return projectRepository.save(project);
    }

    @Transactional
    public Project update(Long projectId, String email, ProjectForm form) {
        Project project = getForUser(projectId, email);
        String youtubeUrl = form.getYoutubeUrl().trim();
        String videoId = YoutubeUrlParser.extractVideoId(youtubeUrl)
                .orElseThrow(() -> new IllegalArgumentException("Invalid YouTube URL"));
        boolean sourceChanged = !videoId.equals(project.getYoutubeVideoId());
        project.updateDetails(form.getTitle().trim(), youtubeUrl, videoId);
        if (sourceChanged) {
            storageService.clearProjectMedia(project.getId());
            clipRepository.findByProjectOrderByCreatedAtAsc(project).forEach(Clip::clearGeneratedFile);
            clipCollectionRepository.findByProjectOrderByCreatedAtAsc(project).forEach(ClipCollection::clearOutput);
            project.resetSourceForNewVideo();
        }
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

    @Transactional(readOnly = true)
    public List<Clip> listIndividualClips(Project project) {
        return clipRepository.findByProjectAndClipTypeOrderByCreatedAtAsc(project, ClipType.INDIVIDUAL);
    }

    @Transactional(readOnly = true)
    public List<ClipCollection> listCollections(Project project) {
        return clipCollectionRepository.findByProjectOrderByCreatedAtAsc(project);
    }

    @Transactional(readOnly = true)
    public List<Clip> listCollectionItems(ClipCollection collection) {
        return clipRepository.findByCollectionOrderByCollectionOrderAscCreatedAtAsc(collection);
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
        ClipCollection collection = resolveCollection(project, form, bindingResult);
        if (bindingResult.hasErrors()) {
            return null;
        }
        ClipType clipType = collection == null ? ClipType.INDIVIDUAL : ClipType.COLLECTION_ITEM;
        Integer collectionOrder = collection == null
                ? null
                : clipRepository.findByCollectionOrderByCollectionOrderAscCreatedAtAsc(collection).size() + 1;
        if (form.getId() != null) {
            Clip clip = clipRepository.findByIdAndProject(form.getId(), project)
                    .orElseThrow(() -> new ProjectNotFoundException(projectId));
            ClipCollection previousCollection = clip.getCollection();
            Integer order = clip.getCollectionOrder() != null && collection != null && collection.equals(clip.getCollection())
                    ? clip.getCollectionOrder()
                    : collectionOrder;
            clip.updateDetails(
                    form.getTitle().trim(),
                    cleanOptional(form.getDescription()),
                    cleanOptional(form.getEditingTips()),
                    form.getStartSeconds(),
                    form.getEndSeconds(),
                    clipType,
                    collection,
                    order
            );
            applyClipMetadata(clip, form);
            clearCollectionOutput(previousCollection);
            clearCollectionOutput(collection);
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
        clip.updateDetails(clip.getTitle(), clip.getDescription(), clip.getEditingTips(),
                clip.getStartSeconds(), clip.getEndSeconds(), clipType, collection, collectionOrder);
        applyClipMetadata(clip, form);
        clearCollectionOutput(collection);
        return clipRepository.save(clip);
    }

    @Transactional
    public int importGeminiJson(Long projectId, String email, GeminiImportForm form) {
        Project project = getForUser(projectId, email);
        JsonNode root = parseGeminiJson(form.getJson());
        updateProjectGeminiMetadata(project, root);
        int created = 0;

        JsonNode individualClips = root.path("cortes_individuais");
        if (individualClips.isArray()) {
            for (JsonNode clipNode : individualClips) {
                Clip clip = buildClipFromGemini(project, clipNode, ClipType.INDIVIDUAL, null, null, null);
                clipRepository.save(clip);
                created++;
            }
        }

        JsonNode collections = root.path("videos_colecao");
        if (collections.isArray()) {
            for (JsonNode collectionNode : collections) {
                ClipCollection collection = new ClipCollection(project, text(collectionNode, "titulo", "Colecao", 120));
                collection.updateGeminiMetadata(
                        text(collectionNode, "thumbnail_text", null, 120),
                        text(collectionNode, "tema", null, 255),
                        text(collectionNode, "formato", null, 20),
                        integer(collectionNode, "duracao_total_segundos"),
                        text(collectionNode, "objetivo_video", null),
                        text(collectionNode, "descricao", null),
                        text(collectionNode, "gancho_inicial", null),
                        textArray(collectionNode.path("dicas_edicao")),
                        text(collectionNode, "legenda_sugerida", null),
                        textArray(collectionNode.path("tags_sugeridas")),
                        integer(collectionNode, "nota_viral")
                );
                collection = clipCollectionRepository.save(collection);
                int order = 1;
                JsonNode cuts = collectionNode.path("cortes");
                if (cuts.isArray()) {
                    for (JsonNode cutNode : cuts) {
                        Clip clip = buildClipFromGemini(project, cutNode, ClipType.COLLECTION_ITEM,
                                collection, order, collectionNode);
                        clipRepository.save(clip);
                        order++;
                        created++;
                    }
                }
            }
        }

        return created;
    }

    @Transactional
    public void updateVerticalSettings(Long projectId, String email, VerticalLayerForm form, BindingResult bindingResult) {
        validateLayer("main", form.getMainX(), form.getMainY(), form.getMainWidth(), form.getMainHeight(), bindingResult);
        validateLayer("camera", form.getCameraX(), form.getCameraY(), form.getCameraWidth(), form.getCameraHeight(), bindingResult);
        if (bindingResult.hasErrors()) {
            return;
        }

        Project project = getForUser(projectId, email);
        project.updateVerticalSettings(form.isVerticalEnabled(), form.toLayerSettings(), cleanOptional(form.getLayersJson()));
        if (form.getSaveScope() == LayerSaveScope.GLOBAL) {
            settingsService.videoSettingsFor(email)
                    .updateVerticalSettings(form.isVerticalEnabled(), form.toLayerSettings(), cleanOptional(form.getLayersJson()));
        }
    }

    @Transactional
    public void updateClipVerticalSettings(Long projectId, Long clipId, String email,
                                           VerticalLayerForm form, BindingResult bindingResult) {
        Clip clip = updateClipVerticalLayout(projectId, clipId, email, form, bindingResult);
        if (clip != null) {
            clipRepository.save(clip);
        }
    }

    @Transactional
    public void regenerateClipVertical(Long projectId, Long clipId, String email) {
        Clip clip = getClipForUser(projectId, clipId, email);
        clipGenerationService.regenerateVertical(clip.getProject(), clip);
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

    @Transactional
    public void generateClip(Long projectId, Long clipId, String email, GenerationProgressSink progressSink) {
        Clip clip = getClipForUser(projectId, clipId, email);
        clipGenerationService.generateSingleClip(clip.getProject(), clip, progressSink);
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

    @Transactional(readOnly = true)
    public Resource verticalClipStream(Long projectId, Long clipId, String email) {
        Clip clip = getClipForUser(projectId, clipId, email);
        return clipFileResource(clip, clip.getVerticalOutputPath());
    }

    @Transactional(readOnly = true)
    public Resource collectionDownload(Long projectId, Long collectionId, String email) {
        Project project = getForUser(projectId, email);
        ClipCollection collection = clipCollectionRepository.findByIdAndProject(collectionId, project)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));
        if (collection.getOutputPath() == null) {
            throw new MediaProcessingException("Colecao ainda nao foi gerada.");
        }
        Path path = readableRegularFile(collection.getOutputPath(), "Arquivo da colecao nao encontrado.");
        return new FileSystemResource(path);
    }

    @Transactional(readOnly = true)
    public Resource sourceStream(Long projectId, String email) {
        Project project = getForUser(projectId, email);
        if (project.getVideoPath() == null) {
            throw new MediaProcessingException("Video original ainda nao esta pronto.");
        }
        Path path = readableRegularFile(project.getVideoPath(), "Arquivo original nao encontrado.");
        return new FileSystemResource(path);
    }

    public boolean isSourcePreviewAvailable(Project project) {
        String videoPath = project.getVideoPath();
        return project.hasSourceForCurrentVideo()
                && videoPath != null
                && Files.isRegularFile(Path.of(videoPath))
                && Files.isReadable(Path.of(videoPath));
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
        clearCollectionOutput(clip.getCollection());
        clip.clearGeneratedFile();
    }

    @Transactional
    public void deleteClip(Long projectId, Long clipId, String email) {
        Clip clip = getClipForUser(projectId, clipId, email);
        if (clip.getOutputPath() != null) {
            deleteClipFileIfExists(clip);
        }
        clearCollectionOutput(clip.getCollection());
        clipRepository.delete(clip);
    }

    private Resource clipFileResource(Clip clip) {
        if (clip.getStatus() != ClipStatus.READY || clip.getOutputPath() == null) {
            throw new MediaProcessingException("Clip ainda nao esta pronto.");
        }
        return clipFileResource(clip, clip.getOutputPath());
    }

    private Resource clipFileResource(Clip clip, String outputPath) {
        if (clip.getStatus() != ClipStatus.READY || outputPath == null) {
            throw new MediaProcessingException("Clip ainda nao esta pronto.");
        }
        Path path = readableRegularFile(outputPath, "Arquivo do clip nao encontrado.");
        return new FileSystemResource(path);
    }

    private Path readableRegularFile(String outputPath, String missingMessage) {
        Path path = Path.of(outputPath);
        if (!Files.isRegularFile(path) || !Files.isReadable(path)) {
            throw new MediaProcessingException(missingMessage);
        }
        return path;
    }

    private void deleteClipFileIfExists(Clip clip) {
        try {
            Files.deleteIfExists(Path.of(clip.getOutputPath()));
            if (clip.getVerticalOutputPath() != null) {
                Files.deleteIfExists(Path.of(clip.getVerticalOutputPath()));
            }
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

    private void applyClipMetadata(Clip clip, ClipForm form) {
        clip.updateGeminiMetadata(
                cleanOptional(form.getCategory()),
                cleanOptional(form.getThumbnailText()),
                cleanOptional(form.getVideoFormat()),
                cleanOptional(form.getObjectiveVideo()),
                cleanOptional(form.getInitialHook()),
                cleanOptional(form.getSuggestedCaption()),
                cleanOptional(form.getSuggestedTags()),
                form.getViralScore(),
                cleanOptional(form.getMainEmotion()),
                form.getRetentionPotential(),
                form.getCommentsPotential(),
                form.getSharesPotential(),
                form.getSubscribersPotential()
        );
    }

    private JsonNode parseGeminiJson(String rawValue) {
        String json = extractJsonObject(rawValue == null ? "" : rawValue.trim());
        try {
            JsonNode root = objectMapper.readTree(json);
            if (!root.isObject()) {
                throw new MediaProcessingException("JSON do Gemini precisa ser um objeto.");
            }
            return root;
        } catch (JsonProcessingException e) {
            throw new MediaProcessingException("JSON do Gemini invalido. Cole um JSON valido e parseavel.");
        }
    }

    private String extractJsonObject(String value) {
        int start = value.indexOf('{');
        int end = value.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new MediaProcessingException("Nao encontrei um objeto JSON na resposta colada.");
        }
        return value.substring(start, end + 1);
    }

    private void updateProjectGeminiMetadata(Project project, JsonNode root) {
        try {
            JsonNode videoInfo = root.path("video_info");
            JsonNode ranking = root.path("ranking_final");
            project.updateGeminiAnalysis(
                    videoInfo.isMissingNode() ? null : objectMapper.writeValueAsString(videoInfo),
                    ranking.isMissingNode() ? null : objectMapper.writeValueAsString(ranking)
            );
        } catch (JsonProcessingException e) {
            throw new MediaProcessingException("Nao foi possivel salvar os metadados do Gemini.");
        }
    }

    private Clip buildClipFromGemini(Project project, JsonNode node, ClipType clipType,
                                     ClipCollection collection, Integer collectionOrder,
                                     JsonNode collectionNode) {
        int start = requiredInteger(node, "inicio_segundos");
        int end = requiredInteger(node, "fim_segundos");
        if (end <= start) {
            throw new MediaProcessingException("JSON do Gemini possui corte com fim menor ou igual ao inicio.");
        }
        String title = clipType == ClipType.INDIVIDUAL
                ? text(node, "titulo", fallbackTitle(node, start, end), 120)
                : collectionItemTitle(collectionNode, node, collectionOrder);
        Clip clip = new Clip(
                project,
                title,
                text(node, "descricao", null),
                textArray(firstPresent(node.path("dicas_edicao"), collectionNode == null ? null : collectionNode.path("dicas_edicao"))),
                start,
                end
        );
        clip.updateDetails(clip.getTitle(), clip.getDescription(), clip.getEditingTips(),
                start, end, clipType, collection, collectionOrder);
        JsonNode metadataSource = collectionNode == null ? node : collectionNode;
        JsonNode potential = node.path("potencial");
        clip.updateGeminiMetadata(
                text(node, "categoria", null, 40),
                text(metadataSource, "thumbnail_text", null, 120),
                text(metadataSource, "formato", null, 20),
                text(metadataSource, "objetivo_video", null),
                text(metadataSource, "gancho_inicial", null),
                text(metadataSource, "legenda_sugerida", null),
                textArray(metadataSource.path("tags_sugeridas")),
                integer(metadataSource, "nota_viral"),
                text(node, "emocao_principal", null, 120),
                integer(potential, "retencao"),
                integer(potential, "comentarios"),
                integer(potential, "compartilhamentos"),
                integer(potential, "inscritos")
        );
        return clip;
    }

    private String fallbackTitle(JsonNode node, int start, int end) {
        String category = text(node, "categoria", "Trecho", 40);
        return category + " " + start + "s-" + end + "s";
    }

    private String collectionItemTitle(JsonNode collectionNode, JsonNode node, Integer order) {
        String collectionTitle = text(collectionNode, "titulo", "Colecao", 80);
        String category = text(node, "categoria", "trecho", 40);
        return truncate(collectionTitle + " #" + order + " - " + category, 120);
    }

    private JsonNode firstPresent(JsonNode primary, JsonNode fallback) {
        if (primary != null && !primary.isMissingNode() && !primary.isNull()) {
            return primary;
        }
        return fallback;
    }

    private int requiredInteger(JsonNode node, String fieldName) {
        Integer value = integer(node, fieldName);
        if (value == null) {
            throw new MediaProcessingException("JSON do Gemini sem campo obrigatorio: " + fieldName);
        }
        return value;
    }

    private Integer integer(JsonNode node, String fieldName) {
        if (node == null || node.isMissingNode() || !node.has(fieldName) || node.get(fieldName).isNull()) {
            return null;
        }
        JsonNode value = node.get(fieldName);
        if (value.isInt() || value.isLong()) {
            return value.asInt();
        }
        if (value.isTextual() && !value.asText().isBlank()) {
            try {
                return Integer.valueOf(value.asText().trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private String text(JsonNode node, String fieldName, String fallback) {
        return text(node, fieldName, fallback, 4000);
    }

    private String text(JsonNode node, String fieldName, String fallback, int maxLength) {
        if (node == null || node.isMissingNode() || !node.has(fieldName) || node.get(fieldName).isNull()) {
            return fallback;
        }
        String value = node.get(fieldName).asText();
        return value == null || value.isBlank() ? fallback : truncate(value.trim(), maxLength);
    }

    private String textArray(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        if (!node.isArray()) {
            String value = node.asText();
            return value == null || value.isBlank() ? null : truncate(value.trim(), 4000);
        }
        List<String> values = new ArrayList<>();
        node.forEach(item -> {
            if (!item.isNull() && !item.asText().isBlank()) {
                values.add(item.asText().trim());
            }
        });
        return values.isEmpty() ? null : truncate(String.join("\n", values), 4000);
    }

    private String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private ClipCollection resolveCollection(Project project, ClipForm form, BindingResult bindingResult) {
        if (!form.isCollectionItem()) {
            return null;
        }
        if (form.getCollectionId() != null) {
            return clipCollectionRepository.findByIdAndProject(form.getCollectionId(), project)
                    .orElseThrow(() -> new ProjectNotFoundException(project.getId()));
        }
        String collectionName = cleanOptional(form.getNewCollectionName());
        if (collectionName == null) {
            bindingResult.rejectValue("newCollectionName", "clip.collection.required", "Informe a colecao");
            return null;
        }
        return clipCollectionRepository.save(new ClipCollection(project, collectionName));
    }

    private void clearCollectionOutput(ClipCollection collection) {
        if (collection != null) {
            collection.clearOutput();
        }
    }

    private Clip updateClipVerticalLayout(Long projectId, Long clipId, String email,
                                          VerticalLayerForm form, BindingResult bindingResult) {
        validateLayer("main", form.getMainX(), form.getMainY(), form.getMainWidth(), form.getMainHeight(), bindingResult);
        validateLayer("camera", form.getCameraX(), form.getCameraY(), form.getCameraWidth(), form.getCameraHeight(), bindingResult);
        if (bindingResult.hasErrors()) {
            return null;
        }

        Clip clip = getClipForUser(projectId, clipId, email);
        clip.updateVerticalLayout(form.isVerticalEnabled(), cleanOptional(form.getLayersJson()));
        return clip;
    }

    private void validateLayer(String layer, Integer x, Integer y, Integer width, Integer height,
                               BindingResult bindingResult) {
        if (x == null || y == null || width == null || height == null) {
            return;
        }
        if (x + width > 100) {
            bindingResult.rejectValue(layer + "Width", "vertical.layer.width", "Largura passa do limite da tela");
        }
        if (y + height > 100) {
            bindingResult.rejectValue(layer + "Height", "vertical.layer.height", "Altura passa do limite da tela");
        }
    }

    private User loadUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(email));
    }
}
