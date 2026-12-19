package com.iews.backend.dto;

import com.iews.backend.entity.User;

import java.time.LocalDateTime;

/**
 * 用户统计响应DTO（给管理员端用的）
 */
public class UserStatResponse {
    private Long id;
    private String openid;
    private String email;
    private LocalDateTime createTime;
    private LocalDateTime lastLoginTime;
    private Boolean isBanned;
    private Long itemCount;
    
    public UserStatResponse() {}
    
    public UserStatResponse(User user, Long itemCount) {
        this.id = user.getId();
        this.openid = user.getOpenid();
        this.email = user.getEmail();
        this.createTime = user.getCreateTime();
        this.lastLoginTime = user.getLastLoginTime();
        this.isBanned = user.getIsBanned();
        this.itemCount = itemCount;
    }
    
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public String getOpenid() {
        return openid;
    }
    
    public void setOpenid(String openid) {
        this.openid = openid;
    }
    
    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
    
    public LocalDateTime getCreateTime() {
        return createTime;
    }
    
    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
    
    public LocalDateTime getLastLoginTime() {
        return lastLoginTime;
    }
    
    public void setLastLoginTime(LocalDateTime lastLoginTime) {
        this.lastLoginTime = lastLoginTime;
    }
    
    public Boolean getIsBanned() {
        return isBanned;
    }

    public void setIsBanned(Boolean isBanned) {
        this.isBanned = isBanned;
    }


    public Long getItemCount() {
        return itemCount;
    }
    
    public void setItemCount(Long itemCount) {
        this.itemCount = itemCount;
    }
}
