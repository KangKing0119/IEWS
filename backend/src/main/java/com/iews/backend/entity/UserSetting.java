package com.iews.backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users_setting")
public class UserSetting {
    
    @Id
    @Column(name = "user_id")
    private Long userId;
    
    @Column(name = "first_threshold")
    private Integer firstThreshold = 30; // 第一次提醒阈值(天)
    
    @Column(name = "second_threshold")
    private Integer secondThreshold = 7; // 第二次提醒阈值(天)
    
    @Column(name = "last_updated", nullable = false)
    private LocalDateTime lastUpdated;
    
    public UserSetting() {
        this.lastUpdated = LocalDateTime.now();
    }
    
    public UserSetting(Long userId) {
        this();
        this.userId = userId;
    }
    
    // Getters and Setters
    public Long getUserId() {
        return userId;
    }
    
    public void setUserId(Long userId) {
        this.userId = userId;
    }
    
    public Integer getFirstThreshold() {
        return firstThreshold;
    }
    
    public void setFirstThreshold(Integer firstThreshold) {
        this.firstThreshold = firstThreshold;
        this.lastUpdated = LocalDateTime.now();
    }
    
    public Integer getSecondThreshold() {
        return secondThreshold;
    }
    
    public void setSecondThreshold(Integer secondThreshold) {
        this.secondThreshold = secondThreshold;
        this.lastUpdated = LocalDateTime.now();
    }
    
    public LocalDateTime getLastUpdated() {
        return lastUpdated;
    }
    
    public void setLastUpdated(LocalDateTime lastUpdated) {
        this.lastUpdated = lastUpdated;
    }
}
