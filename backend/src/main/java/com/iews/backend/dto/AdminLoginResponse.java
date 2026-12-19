package com.iews.backend.dto;

/**
 * 管理员登录响应DTO
 */
public class AdminLoginResponse {
    private String token;
    private Long adminId;
    private String username;
    private String role;
    
    public AdminLoginResponse() {}
    
    public AdminLoginResponse(String token, Long adminId, String username, String role) {
        this.token = token;
        this.adminId = adminId;
        this.username = username;
        this.role = role;
    }
    
    public String getToken() {
        return token;
    }
    
    public void setToken(String token) {
        this.token = token;
    }
    
    public Long getAdminId() {
        return adminId;
    }
    
    public void setAdminId(Long adminId) {
        this.adminId = adminId;
    }
    
    public String getUsername() {
        return username;
    }
    
    public void setUsername(String username) {
        this.username = username;
    }
    
    public String getRole() {
        return role;
    }
    
    public void setRole(String role) {
        this.role = role;
    }
}
