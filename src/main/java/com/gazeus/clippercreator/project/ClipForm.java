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

    @Size(max = 40)
    private String category;

    @Size(max = 120)
    private String thumbnailText;

    @Size(max = 20)
    private String videoFormat;

    @Size(max = 4000)
    private String objectiveVideo;

    @Size(max = 4000)
    private String initialHook;

    @Size(max = 4000)
    private String suggestedCaption;

    @Size(max = 4000)
    private String suggestedTags;

    @Min(0)
    private Integer viralScore;

    @Size(max = 120)
    private String mainEmotion;

    @Min(0)
    private Integer retentionPotential;

    @Min(0)
    private Integer commentsPotential;

    @Min(0)
    private Integer sharesPotential;

    @Min(0)
    private Integer subscribersPotential;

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

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getThumbnailText() {
        return thumbnailText;
    }

    public void setThumbnailText(String thumbnailText) {
        this.thumbnailText = thumbnailText;
    }

    public String getVideoFormat() {
        return videoFormat;
    }

    public void setVideoFormat(String videoFormat) {
        this.videoFormat = videoFormat;
    }

    public String getObjectiveVideo() {
        return objectiveVideo;
    }

    public void setObjectiveVideo(String objectiveVideo) {
        this.objectiveVideo = objectiveVideo;
    }

    public String getInitialHook() {
        return initialHook;
    }

    public void setInitialHook(String initialHook) {
        this.initialHook = initialHook;
    }

    public String getSuggestedCaption() {
        return suggestedCaption;
    }

    public void setSuggestedCaption(String suggestedCaption) {
        this.suggestedCaption = suggestedCaption;
    }

    public String getSuggestedTags() {
        return suggestedTags;
    }

    public void setSuggestedTags(String suggestedTags) {
        this.suggestedTags = suggestedTags;
    }

    public Integer getViralScore() {
        return viralScore;
    }

    public void setViralScore(Integer viralScore) {
        this.viralScore = viralScore;
    }

    public String getMainEmotion() {
        return mainEmotion;
    }

    public void setMainEmotion(String mainEmotion) {
        this.mainEmotion = mainEmotion;
    }

    public Integer getRetentionPotential() {
        return retentionPotential;
    }

    public void setRetentionPotential(Integer retentionPotential) {
        this.retentionPotential = retentionPotential;
    }

    public Integer getCommentsPotential() {
        return commentsPotential;
    }

    public void setCommentsPotential(Integer commentsPotential) {
        this.commentsPotential = commentsPotential;
    }

    public Integer getSharesPotential() {
        return sharesPotential;
    }

    public void setSharesPotential(Integer sharesPotential) {
        this.sharesPotential = sharesPotential;
    }

    public Integer getSubscribersPotential() {
        return subscribersPotential;
    }

    public void setSubscribersPotential(Integer subscribersPotential) {
        this.subscribersPotential = subscribersPotential;
    }
}
