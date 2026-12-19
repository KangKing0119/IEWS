package com.iews.backend.dto;

import com.iews.backend.entity.ApiConfig;

import java.time.LocalDateTime;

/**
 * API配置响应DTO
 */
public class ApiConfigResponse {
    private Long id;
    private String apiName;
    private String apiKey;
    private String baseUrl;
    private Integer status;
    private String description;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    public ApiConfigResponse(ApiConfig apiConfig) {
        this.id = apiConfig.getId();
        this.apiName = apiConfig.getApiName();
        this.apiKey = apiConfig.getApiKey();
        this.baseUrl = apiConfig.getBaseUrl();
        this.status = apiConfig.getStatus();
        this.description = apiConfig.getDescription();
        this.createdAt = apiConfig.getCreatedAt();
        this.updatedAt = apiConfig.getUpdatedAt();
    }
    
    // Getters and Setters
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public String getApiName() {
        return apiName;
    }
    
    public void setApiName(String apiName) {
        this.apiName = apiName;
    }
    
    public String getApiKey() {
        return apiKey;
    }
    
    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }
    
    public String getBaseUrl() {
        return baseUrl;
    }
    
    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }
    
    public Integer getStatus() {
        return status;
    }
    
    public void setStatus(Integer status) {
        this.status = status;
    }
    
    public String getDescription() {
        return description;
    }
    
    public void setDescription(String description) {
        this.description = description;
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
