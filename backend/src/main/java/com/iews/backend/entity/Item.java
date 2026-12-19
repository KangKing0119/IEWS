package com.iews.backend.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "items")
public class Item {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "user_id", nullable = false)
    private Long userId;
    
    @Column(nullable = false, length = 100)
    private String name;
    
    @Column(name = "image_url")
    private String imageUrl;
    
    @Column(length = 50)
    private String location;
    
    @Column(name = "production_date", nullable = false)
    private LocalDate productionDate;
    
    @Column(name = "expiration_period", nullable = false)
    private Integer expirationPeriod; // 保质期(天)
    
    @Column(name = "expired_date", nullable = false)
    private LocalDate expiredDate;
    
    @Column(name = "storage_advice", nullable = false, length = 50)
    private String storageAdvice; // 存储建议(50字以内)
    
    @Column(name = "is_notified", columnDefinition = "TINYINT(1) DEFAULT 0")
    private Boolean isNotified = false;
    
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    
    public Item() {
        this.createdAt = LocalDateTime.now();
        this.isNotified = false;
    }
    
    // 计算过期日期
    public void calculateExpiredDate() {
        if (this.productionDate != null && this.expirationPeriod != null) {
            this.expiredDate = this.productionDate.plusDays(this.expirationPeriod);
        }
    }
    
    // 计算剩余天数
    public long getRemainingDays() {
        if (this.expiredDate != null) {
            return ChronoUnit.DAYS.between(LocalDate.now(), this.expiredDate);
        }
        return 0;
    }
    
    // Getters and Setters
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public Long getUserId() {
        return userId;
    }
    
    public void setUserId(Long userId) {
        this.userId = userId;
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
        calculateExpiredDate(); // 自动计算过期日期
    }
    
    public Integer getExpirationPeriod() {
        return expirationPeriod;
    }
    
    public void setExpirationPeriod(Integer expirationPeriod) {
        this.expirationPeriod = expirationPeriod;
        calculateExpiredDate(); // 自动计算过期日期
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
}
