package com.gazeus.clippercreator.controller;

import com.gazeus.clippercreator.model.User;
import com.gazeus.clippercreator.project.ClipRepository;
import com.gazeus.clippercreator.project.ProjectRepository;
import com.gazeus.clippercreator.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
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

    @BeforeEach
    void setUp() {
        clipRepository.deleteAll();
        projectRepository.deleteAll();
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

    private Long createProject() {
        return projectRepository.save(new com.gazeus.clippercreator.project.Project(
                userRepository.findByEmail("creator@example.com").orElseThrow(),
                "Minha live",
                "https://youtube.com/live/p15OU4xVO8Y",
                "p15OU4xVO8Y"
        )).getId();
    }
}
