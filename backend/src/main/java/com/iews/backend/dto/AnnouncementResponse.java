package com.iews.backend.dto;

import com.iews.backend.entity.Announcement;
import java.time.LocalDateTime;

public class AnnouncementResponse {
    
    private Long id;
    private String title;
    private String content;
    private String type;
    private String typeDisplay;
    private Integer priority;
    private String priorityDisplay;
    private Boolean status;
    private LocalDateTime publishTime;
    private LocalDateTime expireTime;
    private Long createdBy;
    private String createdByName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    // Constructors
    public AnnouncementResponse() {}
    
    public AnnouncementResponse(Announcement announcement) {
        this.id = announcement.getId();
        this.title = announcement.getTitle();
        this.content = announcement.getContent();
        this.type = announcement.getType().name();
        this.typeDisplay = announcement.getType().getDisplayName();
        this.priority = announcement.getPriority();
        this.priorityDisplay = getPriorityDisplayName(announcement.getPriority());
        this.status = announcement.getStatus();
        this.publishTime = announcement.getPublishTime();
        this.expireTime = announcement.getExpireTime();
        this.createdBy = announcement.getCreatedBy();
        this.createdAt = announcement.getCreatedAt();
        this.updatedAt = announcement.getUpdatedAt();
    }
    
    private String getPriorityDisplayName(Integer priority) {
        return switch (priority) {
            case 0 -> "普通";
            case 1 -> "重要";
            case 2 -> "紧急";
            default -> "未知";
        };
    }
    
    // Getters and Setters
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
    
    public String getContent() {
        return content;
    }
    
    public void setContent(String content) {
        this.content = content;
    }
    
    public String getType() {
        return type;
    }
    
    public void setType(String type) {
        this.type = type;
    }
    
    public String getTypeDisplay() {
        return typeDisplay;
    }
    
    public void setTypeDisplay(String typeDisplay) {
        this.typeDisplay = typeDisplay;
    }
    
    public Integer getPriority() {
        return priority;
    }
    
    public void setPriority(Integer priority) {
        this.priority = priority;
    }
    
    public String getPriorityDisplay() {
        return priorityDisplay;
    }
    
    public void setPriorityDisplay(String priorityDisplay) {
        this.priorityDisplay = priorityDisplay;
    }
    
    public Boolean getStatus() {
        return status;
    }
    
    public void setStatus(Boolean status) {
        this.status = status;
    }
    
    public LocalDateTime getPublishTime() {
        return publishTime;
    }
    
    public void setPublishTime(LocalDateTime publishTime) {
        this.publishTime = publishTime;
    }
    
    public LocalDateTime getExpireTime() {
        return expireTime;
    }
    
    public void setExpireTime(LocalDateTime expireTime) {
        this.expireTime = expireTime;
    }
    
    public Long getCreatedBy() {
        return createdBy;
    }
    
    public void setCreatedBy(Long createdBy) {
        this.createdBy = createdBy;
    }
    
    public String getCreatedByName() {
        return createdByName;
    }
    
    public void setCreatedByName(String createdByName) {
        this.createdByName = createdByName;
    }
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
    
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
