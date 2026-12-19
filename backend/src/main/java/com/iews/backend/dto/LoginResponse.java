package com.iews.backend.dto;

public class LoginResponse {
    
    private boolean success;
    private String message;
    private String token;
    private UserInfo userInfo;
    
    public LoginResponse() {}
    
    public LoginResponse(boolean success, String message) {
        this.success = success;
        this.message = message;
    }
    
    public LoginResponse(boolean success, String message, String token, UserInfo userInfo) {
        this.success = success;
        this.message = message;
        this.token = token;
        this.userInfo = userInfo;
    }
    
    // Getters and Setters
    public boolean isSuccess() {
        return success;
    }
    
    public void setSuccess(boolean success) {
        this.success = success;
    }
    
    public String getMessage() {
        return message;
    }
    
    public void setMessage(String message) {
        this.message = message;
    }
    
    public String getToken() {
        return token;
    }
    
    public void setToken(String token) {
        this.token = token;
    }
    
    public UserInfo getUserInfo() {
        return userInfo;
    }
    
    public void setUserInfo(UserInfo userInfo) {
        this.userInfo = userInfo;
    }
    
    public static class UserInfo {
        private Long id;
        private String openid;
        private String email;
        private Boolean isFirstLogin;  // 是否首次登录
        
        public UserInfo() {}
        
        public UserInfo(Long id, String openid, String email) {
            this.id = id;
            this.openid = openid;
            this.email = email;
        }
        
        public UserInfo(Long id, String openid, String email, Boolean isFirstLogin) {
            this.id = id;
            this.openid = openid;
            this.email = email;
            this.isFirstLogin = isFirstLogin;
        }
        
        public UserInfo(Long id, String openid, String email, Boolean isFirstLogin, boolean ignore) {
            this.id = id;
            this.openid = openid;
            this.email = email;
            this.isFirstLogin = isFirstLogin;
        }
        
        // Getters and Setters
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
        
        public Boolean getIsFirstLogin() {
            return isFirstLogin;
        }
        
        public void setIsFirstLogin(Boolean isFirstLogin) {
            this.isFirstLogin = isFirstLogin;
        }
        
        public String getEmail() {
            return email;
        }
        
        public void setEmail(String email) {
            this.email = email;
        }
    }
}
