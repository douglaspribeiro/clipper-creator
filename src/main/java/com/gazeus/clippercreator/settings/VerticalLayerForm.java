package com.gazeus.clippercreator.settings;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class VerticalLayerForm {

    private boolean verticalEnabled;

    @NotNull
    @Min(0)
    @Max(100)
    private Integer mainX = 0;

    @NotNull
    @Min(0)
    @Max(100)
    private Integer mainY = 0;

    @NotNull
    @Min(1)
    @Max(100)
    private Integer mainWidth = 100;

    @NotNull
    @Min(1)
    @Max(100)
    private Integer mainHeight = 100;

    @NotNull
    @Min(0)
    @Max(100)
    private Integer cameraX = 64;

    @NotNull
    @Min(0)
    @Max(100)
    private Integer cameraY = 68;

    @NotNull
    @Min(1)
    @Max(100)
    private Integer cameraWidth = 32;

    @NotNull
    @Min(1)
    @Max(100)
    private Integer cameraHeight = 18;

    @NotNull
    private LayerSaveScope saveScope = LayerSaveScope.PROJECT;

    private String layersJson;

    public boolean isVerticalEnabled() {
        return verticalEnabled;
    }

    public void setVerticalEnabled(boolean verticalEnabled) {
        this.verticalEnabled = verticalEnabled;
    }

    public Integer getMainX() {
        return mainX;
    }

    public void setMainX(Integer mainX) {
        this.mainX = mainX;
    }

    public Integer getMainY() {
        return mainY;
    }

    public void setMainY(Integer mainY) {
        this.mainY = mainY;
    }

    public Integer getMainWidth() {
        return mainWidth;
    }

    public void setMainWidth(Integer mainWidth) {
        this.mainWidth = mainWidth;
    }

    public Integer getMainHeight() {
        return mainHeight;
    }

    public void setMainHeight(Integer mainHeight) {
        this.mainHeight = mainHeight;
    }

    public Integer getCameraX() {
        return cameraX;
    }

    public void setCameraX(Integer cameraX) {
        this.cameraX = cameraX;
    }

    public Integer getCameraY() {
        return cameraY;
    }

    public void setCameraY(Integer cameraY) {
        this.cameraY = cameraY;
    }

    public Integer getCameraWidth() {
        return cameraWidth;
    }

    public void setCameraWidth(Integer cameraWidth) {
        this.cameraWidth = cameraWidth;
    }

    public Integer getCameraHeight() {
        return cameraHeight;
    }

    public void setCameraHeight(Integer cameraHeight) {
        this.cameraHeight = cameraHeight;
    }

    public LayerSaveScope getSaveScope() {
        return saveScope;
    }

    public void setSaveScope(LayerSaveScope saveScope) {
        this.saveScope = saveScope;
    }

    public String getLayersJson() {
        return layersJson;
    }

    public void setLayersJson(String layersJson) {
        this.layersJson = layersJson;
    }

    public LayerSettings toLayerSettings() {
        return new LayerSettings(mainX, mainY, mainWidth, mainHeight, cameraX, cameraY, cameraWidth, cameraHeight);
    }
}
