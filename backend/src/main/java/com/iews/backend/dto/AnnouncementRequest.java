package com.iews.backend.dto;

import com.iews.backend.entity.Announcement;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public class AnnouncementRequest {
    
    @NotBlank(message = "公告标题不能为空")
    private String title;
    
    @NotBlank(message = "公告内容不能为空")
    private String content;
    
    @NotNull(message = "公告类型不能为空")
    private Announcement.AnnouncementType type;
    
    @NotNull(message = "优先级不能为空")
    private Integer priority;
    
    private Boolean status;
    
    private LocalDateTime publishTime;
    
    private LocalDateTime expireTime;
    
    // Constructors
    public AnnouncementRequest() {}
    
    public AnnouncementRequest(String title, String content, Announcement.AnnouncementType type, Integer priority) {
        this.title = title;
        this.content = content;
        this.type = type;
        this.priority = priority;
        this.status = true;
    }
    
    // Getters and Setters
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
    
    public Announcement.AnnouncementType getType() {
        return type;
    }
    
    public void setType(Announcement.AnnouncementType type) {
        this.type = type;
    }
    
    public Integer getPriority() {
        return priority;
    }
    
    public void setPriority(Integer priority) {
        this.priority = priority;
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
}
