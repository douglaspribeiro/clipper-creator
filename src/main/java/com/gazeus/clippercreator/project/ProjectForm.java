package com.gazeus.clippercreator.project;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ProjectForm {

    @NotBlank
    @Size(max = 120)
    private String title;

    @NotBlank
    @Size(max = 2048)
    @YoutubeUrl
    private String youtubeUrl;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getYoutubeUrl() {
        return youtubeUrl;
    }

    public void setYoutubeUrl(String youtubeUrl) {
        this.youtubeUrl = youtubeUrl;
    }
}
