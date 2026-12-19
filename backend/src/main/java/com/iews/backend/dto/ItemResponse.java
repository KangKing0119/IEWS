package com.iews.backend.dto;

import com.iews.backend.entity.Item;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class ItemResponse {
    private Long id;
    private String name;
    private String imageUrl;
    private String location;
    private LocalDate productionDate;
    private Integer expirationPeriod;
    private LocalDate expiredDate;
    private String storageAdvice;
    private Boolean isNotified;
    private LocalDateTime createdAt;
    private Long remainingDays;
    private String statusColor; // 状态颜色：green, yellow, red, gray
    
    public ItemResponse() {}
    
    public ItemResponse(Item item) {
        this.id = item.getId();
        this.name = item.getName();
        this.imageUrl = item.getImageUrl();
        this.location = item.getLocation();
        this.productionDate = item.getProductionDate();
        this.expirationPeriod = item.getExpirationPeriod();
        this.expiredDate = item.getExpiredDate();
        this.storageAdvice = item.getStorageAdvice();
        this.isNotified = item.getIsNotified();
        this.createdAt = item.getCreatedAt();
        this.remainingDays = item.getRemainingDays();
        this.statusColor = calculateStatusColor();
    }
    
    // 计算状态颜色
    private String calculateStatusColor() {
        if (remainingDays == null) return "gray";
        if (remainingDays < 0) return "gray"; // 已过期
        if (remainingDays < 7) return "red"; // 即将过期(< 7天)
        if (remainingDays <= 30) return "yellow"; // 预警(7-30天)
        return "green"; // 正常(> 30天)
    }
    
    // Getters and Setters
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public String getImageUrl() {
        return imageUrl;
    }
    
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }
    
    public String getLocation() {
        return location;
    }
    
    public void setLocation(String location) {
        this.location = location;
    }
    
    public LocalDate getProductionDate() {
        return productionDate;
    }
    
    public void setProductionDate(LocalDate productionDate) {
        this.productionDate = productionDate;
    }
    
    public Integer getExpirationPeriod() {
        return expirationPeriod;
    }
    
    public void setExpirationPeriod(Integer expirationPeriod) {
        this.expirationPeriod = expirationPeriod;
    }
    
    public LocalDate getExpiredDate() {
        return expiredDate;
    }
    
    public void setExpiredDate(LocalDate expiredDate) {
        this.expiredDate = expiredDate;
    }
    
    public String getStorageAdvice() {
        return storageAdvice;
    }
    
    public void setStorageAdvice(String storageAdvice) {
        this.storageAdvice = storageAdvice;
    }
    
    public Boolean getIsNotified() {
        return isNotified;
    }
    
    public void setIsNotified(Boolean isNotified) {
        this.isNotified = isNotified;
    }
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    public Long getRemainingDays() {
        return remainingDays;
    }
    
    public void setRemainingDays(Long remainingDays) {
        this.remainingDays = remainingDays;
        this.statusColor = calculateStatusColor();
    }
    
    public String getStatusColor() {
        return statusColor;
    }
    
    public void setStatusColor(String statusColor) {
        this.statusColor = statusColor;
    }
}
