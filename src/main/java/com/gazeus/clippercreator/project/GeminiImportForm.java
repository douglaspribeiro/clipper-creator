package com.gazeus.clippercreator.project;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class GeminiImportForm {

    @NotBlank
    @Size(max = 200000)
    private String json;

    public String getJson() {
        return json;
    }

    public void setJson(String json) {
        this.json = json;
    }
}
