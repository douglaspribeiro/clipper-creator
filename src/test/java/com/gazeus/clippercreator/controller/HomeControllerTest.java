package com.gazeus.clippercreator.controller;

import com.gazeus.clippercreator.model.User;
import com.gazeus.clippercreator.project.Clip;
import com.gazeus.clippercreator.project.ClipCollection;
import com.gazeus.clippercreator.project.ClipCollectionRepository;
import com.gazeus.clippercreator.project.ClipRepository;
import com.gazeus.clippercreator.project.ClipType;
import com.gazeus.clippercreator.project.GenerationJobRepository;
import com.gazeus.clippercreator.media.MediaProcessingException;
import com.gazeus.clippercreator.project.Project;
import com.gazeus.clippercreator.project.ProjectRepository;
import com.gazeus.clippercreator.project.ProjectService;
import com.gazeus.clippercreator.repository.UserRepository;
import com.gazeus.clippercreator.settings.UserSocialAccountRepository;
import com.gazeus.clippercreator.settings.UserVideoSettingsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HomeControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UserRepository userRepository;

    @Autowired
    ProjectRepository projectRepository;

    @Autowired
    ClipRepository clipRepository;

    @Autowired
    ClipCollectionRepository clipCollectionRepository;

    @Autowired
    ProjectService projectService;

    @Autowired
    GenerationJobRepository generationJobRepository;

    @Autowired
    UserVideoSettingsRepository userVideoSettingsRepository;

    @Autowired
    UserSocialAccountRepository userSocialAccountRepository;

    @BeforeEach
    void setUp() {
        generationJobRepository.deleteAll();
        clipRepository.deleteAll();
        clipCollectionRepository.deleteAll();
        projectRepository.deleteAll();
        userSocialAccountRepository.deleteAll();
        userVideoSettingsRepository.deleteAll();
        userRepository.deleteAll();
        userRepository.save(new User("creator@example.com", "hash"));
    }

    @Test
    @WithMockUser(username = "creator@example.com")
    void authenticatedUserSeesProjectsDashboard() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects/index"))
                .andExpect(model().attribute("email", "creator@example.com"))
                .andExpect(model().attributeExists("projectForm", "projects"));
    }

    @Test
    @WithMockUser(username = "creator@example.com")
    void createsProjectFromYoutubeUrl() throws Exception {
        mockMvc.perform(post("/projects").with(csrf())
                        .param("title", "Minha live")
                        .param("youtubeUrl", "https://www.youtube.com/watch?v=abc123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/projects/*"));

        assertThat(projectRepository.findAll())
                .singleElement()
                .satisfies(project -> {
                    assertThat(project.getTitle()).isEqualTo("Minha live");
                    assertThat(project.getYoutubeUrl()).isEqualTo("https://www.youtube.com/watch?v=abc123");
                    assertThat(project.getStatus().name()).isEqualTo("PENDING");
                });
    }

    @Test
    @WithMockUser(username = "creator@example.com")
    void acceptsYoutubeLiveUrl() throws Exception {
        mockMvc.perform(post("/projects").with(csrf())
                        .param("title", "Minha live")
                        .param("youtubeUrl", "https://youtube.com/live/p15OU4xVO8Y"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/projects/*"));
    }

    @Test
    @WithMockUser(username = "creator@example.com")
    void updatesProjectTitleAndYoutubeUrl() throws Exception {
        Long projectId = createProject();

        mockMvc.perform(post("/projects/{id}/edit", projectId).with(csrf())
                        .param("title", "Live editada")
                        .param("youtubeUrl", "https://youtu.be/abc123XYZ"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects/" + projectId));

        assertThat(projectRepository.findById(projectId))
                .get()
                .satisfies(project -> {
                    assertThat(project.getTitle()).isEqualTo("Live editada");
                    assertThat(project.getYoutubeUrl()).isEqualTo("https://youtu.be/abc123XYZ");
                    assertThat(project.getYoutubeVideoId()).isEqualTo("abc123XYZ");
                });
    }

    @Test
    @WithMockUser(username = "creator@example.com")
    void rejectsInvalidProjectEditUrl() throws Exception {
        Long projectId = createProject();

        mockMvc.perform(post("/projects/{id}/edit", projectId).with(csrf())
                        .param("title", "Live editada")
                        .param("youtubeUrl", "https://example.com/video"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects/show"))
                .andExpect(model().attributeHasFieldErrors("projectEditForm", "youtubeUrl"));
    }

    @Test
    @WithMockUser(username = "creator@example.com")
    void rejectsNonYoutubeUrl() throws Exception {
        mockMvc.perform(post("/projects").with(csrf())
                        .param("title", "Minha live")
                        .param("youtubeUrl", "https://example.com/video"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects/index"))
                .andExpect(model().attributeHasFieldErrors("projectForm", "youtubeUrl"));
    }

    @Test
    @WithMockUser(username = "creator@example.com")
    void createsClipForProject() throws Exception {
        Long projectId = createProject();

        mockMvc.perform(post("/projects/{id}/clips", projectId).with(csrf())
                        .param("title", "Melhor momento")
                        .param("description", "Contexto do trecho para legenda")
                        .param("editingTips", "Cortar em formato vertical e destacar o placar")
                        .param("startSeconds", "15")
                        .param("endSeconds", "45"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects/" + projectId));

        assertThat(clipRepository.findAll())
                .singleElement()
                .satisfies(clip -> {
                    assertThat(clip.getTitle()).isEqualTo("Melhor momento");
                    assertThat(clip.getDescription()).isEqualTo("Contexto do trecho para legenda");
                    assertThat(clip.getEditingTips()).isEqualTo("Cortar em formato vertical e destacar o placar");
                    assertThat(clip.getStartSeconds()).isEqualTo(15);
                    assertThat(clip.getEndSeconds()).isEqualTo(45);
                    assertThat(clip.getStatus().name()).isEqualTo("CREATED");
                });
    }

    @Test
    @WithMockUser(username = "creator@example.com")
    void doesNotRenderSourceWatchUrlWhenOriginalFileIsUnavailable() throws Exception {
        Long projectId = createProject();

        MvcResult result = mockMvc.perform(get("/projects/{id}", projectId))
                .andExpect(status().isOk())
                .andExpect(model().attribute("sourcePreviewAvailable", false))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).doesNotContain("/source/watch");
    }

    @Test
    @WithMockUser(username = "creator@example.com")
    void sourceWatchReturnsNotFoundWhenOriginalFileIsUnavailable() throws Exception {
        Long projectId = createProject();

        mockMvc.perform(get("/projects/{id}/source/watch", projectId))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "creator@example.com")
    void createsCollectionItemForProject() throws Exception {
        Long projectId = createProject();

        mockMvc.perform(post("/projects/{id}/clips", projectId).with(csrf())
                        .param("title", "Momento engracado")
                        .param("startSeconds", "15")
                        .param("endSeconds", "45")
                        .param("collectionItem", "true")
                        .param("newCollectionName", "Engracados"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects/" + projectId));

        assertThat(clipCollectionRepository.findAll())
                .singleElement()
                .satisfies(collection -> assertThat(collection.getName()).isEqualTo("Engracados"));
        assertThat(clipRepository.findAll())
                .singleElement()
                .satisfies(clip -> {
                    assertThat(clip.getClipType()).isEqualTo(ClipType.COLLECTION_ITEM);
                    assertThat(clip.getCollection()).isNotNull();
                    assertThat(clip.getCollectionOrder()).isEqualTo(1);
                });
    }

    @Test
    @WithMockUser(username = "creator@example.com")
    void importsGeminiJsonAsClipsAndCollections() throws Exception {
        Long projectId = createProject();
        String json = """
                {
                  "video_info": {
                    "titulo_live": "Live teste",
                    "tipo_conteudo": "gameplay",
                    "data_analise": "2026-06-30"
                  },
                  "cortes_individuais": [
                    {
                      "prioridade": 1,
                      "categoria": "humor",
                      "titulo": "Momento engracado",
                      "thumbnail_text": "NAO ACREDITO!",
                      "inicio_segundos": 10,
                      "fim_segundos": 40,
                      "duracao_segundos": 30,
                      "formato": "ambos",
                      "objetivo_video": "Gerar comentario",
                      "descricao": "Descricao do corte",
                      "gancho_inicial": "Olha isso",
                      "dicas_edicao": ["Zoom no susto"],
                      "legenda_sugerida": "Legenda",
                      "tags_sugeridas": ["#gameplay", "humor"],
                      "nota_viral": 9,
                      "emocao_principal": "surpresa",
                      "potencial": {
                        "retencao": 8,
                        "comentarios": 7,
                        "compartilhamentos": 6,
                        "inscritos": 5
                      }
                    }
                  ],
                  "videos_colecao": [
                    {
                      "prioridade": 1,
                      "categoria": "colecao",
                      "titulo": "Melhores momentos",
                      "thumbnail_text": "FOI INSANO!",
                      "tema": "Fails da live",
                      "formato": "vertical",
                      "duracao_total_segundos": 50,
                      "objetivo_video": "Compilado viral",
                      "descricao": "Colecao de fails",
                      "gancho_inicial": "Os melhores fails",
                      "dicas_edicao": ["Cortes rapidos"],
                      "legenda_sugerida": "Compilado",
                      "tags_sugeridas": ["#fails"],
                      "nota_viral": 8,
                      "cortes": [
                        {
                          "categoria": "fail",
                          "inicio_segundos": 50,
                          "fim_segundos": 70,
                          "duracao_segundos": 20,
                          "descricao": "Primeiro fail"
                        }
                      ]
                    }
                  ],
                  "ranking_final": {
                    "melhor_short": "Momento engracado",
                    "melhor_video_horizontal": "Momento engracado",
                    "melhor_colecao": "Melhores momentos",
                    "maior_potencial_viral": "Momento engracado",
                    "maior_potencial_retencao": "Momento engracado",
                    "maior_potencial_comentarios": "Momento engracado",
                    "maior_potencial_compartilhamentos": "Momento engracado"
                  }
                }
                """;

        mockMvc.perform(post("/projects/{id}/gemini-import", projectId).with(csrf())
                        .param("json", json))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects/" + projectId));

        assertThat(clipRepository.findAll()).hasSize(2);
        assertThat(clipCollectionRepository.findAll())
                .singleElement()
                .satisfies(collection -> {
                    assertThat(collection.getName()).isEqualTo("Melhores momentos");
                    assertThat(collection.getTheme()).isEqualTo("Fails da live");
                    assertThat(collection.getVideoFormat()).isEqualTo("vertical");
                });
        assertThat(clipRepository.findByProjectAndClipTypeOrderByCreatedAtAsc(
                projectRepository.findById(projectId).orElseThrow(), ClipType.INDIVIDUAL))
                .singleElement()
                .satisfies(clip -> {
                    assertThat(clip.getTitle()).isEqualTo("Momento engracado");
                    assertThat(clip.getCategory()).isEqualTo("humor");
                    assertThat(clip.getThumbnailText()).isEqualTo("NAO ACREDITO!");
                    assertThat(clip.getVideoFormat()).isEqualTo("ambos");
                    assertThat(clip.getViralScore()).isEqualTo(9);
                    assertThat(clip.getRetentionPotential()).isEqualTo(8);
                });
    }

    @Test
    @WithMockUser(username = "creator@example.com")
    void rejectsClipWithInvalidTimeRange() throws Exception {
        Long projectId = createProject();

        mockMvc.perform(post("/projects/{id}/clips", projectId).with(csrf())
                        .param("title", "Trecho invalido")
                        .param("startSeconds", "45")
                        .param("endSeconds", "15"))
                .andExpect(status().isOk())
                .andExpect(view().name("projects/show"))
                .andExpect(model().attributeHasFieldErrors("clipForm", "endSeconds"));
    }

    @Test
    @WithMockUser(username = "creator@example.com")
    void removesPunctuationFromPastedClipTimes() throws Exception {
        Long projectId = createProject();

        mockMvc.perform(post("/projects/{id}/clips", projectId).with(csrf())
                        .param("title", "Tempo colado")
                        .param("startSeconds", "1:5")
                        .param("endSeconds", "2.0"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects/" + projectId));

        assertThat(clipRepository.findAll())
                .singleElement()
                .satisfies(clip -> {
                    assertThat(clip.getStartSeconds()).isEqualTo(15);
                    assertThat(clip.getEndSeconds()).isEqualTo(20);
                });
    }

    @Test
    @WithMockUser(username = "creator@example.com")
    void updatesExistingClipFromClipFormId() throws Exception {
        Project project = projectRepository.findById(createProject()).orElseThrow();
        Clip clip = clipRepository.save(new Clip(project, "Original", null, null, 10, 20));

        mockMvc.perform(post("/projects/{id}/clips", project.getId()).with(csrf())
                        .param("id", clip.getId().toString())
                        .param("title", "Editado")
                        .param("description", "Descricao editada")
                        .param("editingTips", "Dicas editadas")
                        .param("startSeconds", "30")
                        .param("endSeconds", "50"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects/" + project.getId()));

        assertThat(clipRepository.findAll())
                .singleElement()
                .satisfies(updated -> {
                    assertThat(updated.getTitle()).isEqualTo("Editado");
                    assertThat(updated.getDescription()).isEqualTo("Descricao editada");
                    assertThat(updated.getEditingTips()).isEqualTo("Dicas editadas");
                    assertThat(updated.getStartSeconds()).isEqualTo(30);
                    assertThat(updated.getEndSeconds()).isEqualTo(50);
                });
    }

    @Test
    @WithMockUser(username = "creator@example.com")
    void deletesGeneratedClipFileAndAllowsRegeneration() throws Exception {
        Project project = projectRepository.findById(createProject()).orElseThrow();
        Path file = Files.createTempFile("clipper-test-", ".mp4");
        Clip clip = new Clip(project, "Gerado", null, null, 10, 20);
        clip.markReady(file.toString());
        clip = clipRepository.save(clip);

        mockMvc.perform(post("/projects/{projectId}/clips/{clipId}/delete-file", project.getId(), clip.getId()).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects/" + project.getId()));

        Clip updated = clipRepository.findById(clip.getId()).orElseThrow();
        assertThat(Files.exists(file)).isFalse();
        assertThat(updated.getStatus().name()).isEqualTo("CREATED");
        assertThat(updated.getOutputPath()).isNull();
        assertThat(updated.isGeneratedFileKeep()).isFalse();
    }

    @Test
    @WithMockUser(username = "creator@example.com")
    void deletesClipAndGeneratedFile() throws Exception {
        Project project = projectRepository.findById(createProject()).orElseThrow();
        Path file = Files.createTempFile("clipper-delete-test-", ".mp4");
        Clip clip = new Clip(project, "Para excluir", null, null, 10, 20);
        clip.markReady(file.toString());
        clip = clipRepository.save(clip);

        mockMvc.perform(post("/projects/{projectId}/clips/{clipId}/delete", project.getId(), clip.getId()).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects/" + project.getId()));

        assertThat(clipRepository.findAll()).isEmpty();
        assertThat(Files.exists(file)).isFalse();
    }

    @Test
    @WithMockUser(username = "creator@example.com")
    void downloadsClipWithTitleAndFormatInFilename() throws Exception {
        Project project = projectRepository.findById(createProject()).orElseThrow();
        Path file = Files.createTempFile("clipper-download-test-", ".mp4");
        Clip clip = new Clip(project, "Melhor momento", null, null, 10, 20);
        clip.markReady(file.toString());
        clip = clipRepository.save(clip);

        mockMvc.perform(get("/projects/{projectId}/clips/{clipId}/download", project.getId(), clip.getId()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("Melhor%20momento-horizontal.mp4")));
    }

    @Test
    @WithMockUser(username = "creator@example.com")
    void rejectsCollectionDownloadWhenOutputPathIsDirectory() throws Exception {
        Project project = projectRepository.findById(createProject()).orElseThrow();
        ClipCollection collection = new ClipCollection(project, "Colecao");
        collection.markReady(Files.createTempDirectory("clipper-collection-dir-").toString());
        collection = clipCollectionRepository.save(collection);

        Long collectionId = collection.getId();
        assertThatThrownBy(() -> projectService.collectionDownload(project.getId(), collectionId, "creator@example.com"))
                .isInstanceOf(MediaProcessingException.class)
                .hasMessage("Arquivo da colecao nao encontrado.");
    }

    private Long createProject() {
        return projectRepository.save(new Project(
                userRepository.findByEmail("creator@example.com").orElseThrow(),
                "Minha live",
                "https://youtube.com/live/p15OU4xVO8Y",
                "p15OU4xVO8Y"
        )).getId();
    }
}
