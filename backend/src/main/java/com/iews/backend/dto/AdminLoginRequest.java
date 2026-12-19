package com.iews.backend.dto;

/**
 * 管理员登录请求DTO
 */
public class AdminLoginRequest {
    private String username; // 用户名或手机号
    private String password; // 密码（密码登录时必填）
    private String captcha; // 图形验证码
    private String captchaKey; // 图形验证码key
    private String smsCode; // 短信验证码（短信登录时必填）
    private String loginType; // 登录类型：password（密码登录）或 sms（短信验证码登录）
    
    public String getUsername() {
        return username;
    }
    
    public void setUsername(String username) {
        this.username = username;
    }
    
    public String getPassword() {
        return password;
    }
    
    public void setPassword(String password) {
        this.password = password;
    }
    
    public String getCaptcha() {
        return captcha;
    }
    
    public void setCaptcha(String captcha) {
        this.captcha = captcha;
    }
    
    public String getCaptchaKey() {
        return captchaKey;
    }
    
    public void setCaptchaKey(String captchaKey) {
        this.captchaKey = captchaKey;
    }
    
    public String getSmsCode() {
        return smsCode;
    }
    
    public void setSmsCode(String smsCode) {
        this.smsCode = smsCode;
    }
    
    public String getLoginType() {
        return loginType;
    }
    
    public void setLoginType(String loginType) {
        this.loginType = loginType;
    }
}
