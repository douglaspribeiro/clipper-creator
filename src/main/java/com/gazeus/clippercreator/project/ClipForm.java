package com.gazeus.clippercreator.project;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ClipForm {

    private Long id;

    @NotBlank
    @Size(max = 120)
    private String title;

    @Size(max = 4000)
    private String description;

    @Size(max = 4000)
    private String editingTips;

    @NotNull
    @Min(0)
    private Integer startSeconds;

    @NotNull
    @Min(1)
    private Integer endSeconds;

    private boolean collectionItem;

    private Long collectionId;

    @Size(max = 120)
    private String newCollectionName;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getEditingTips() {
        return editingTips;
    }

    public void setEditingTips(String editingTips) {
        this.editingTips = editingTips;
    }

    public Integer getStartSeconds() {
        return startSeconds;
    }

    public void setStartSeconds(Integer startSeconds) {
        this.startSeconds = startSeconds;
    }

    public Integer getEndSeconds() {
        return endSeconds;
    }

    public void setEndSeconds(Integer endSeconds) {
        this.endSeconds = endSeconds;
    }

    public boolean isCollectionItem() {
        return collectionItem;
    }

    public void setCollectionItem(boolean collectionItem) {
        this.collectionItem = collectionItem;
    }

    public Long getCollectionId() {
        return collectionId;
    }

    public void setCollectionId(Long collectionId) {
        this.collectionId = collectionId;
    }

    public String getNewCollectionName() {
        return newCollectionName;
    }

    public void setNewCollectionName(String newCollectionName) {
        this.newCollectionName = newCollectionName;
    }
}
