package com.iews.backend.dto;

/**
 * 修改密码请求DTO
 */
public class ChangePasswordRequest {
    private String oldPassword; // 原密码（密码修改时必填）
    private String newPassword; // 新密码
    private String smsCode; // 短信验证码（短信验证时必填）
    private String captcha; // 图形验证码（未绑定手机号时必填）
    private String captchaKey; // 图形验证码key（未绑定手机号时必填）
    private String verifyType; // 验证类型：password（密码验证）或 sms（短信验证码验证）
    
    public String getOldPassword() {
        return oldPassword;
    }
    
    public void setOldPassword(String oldPassword) {
        this.oldPassword = oldPassword;
    }
    
    public String getNewPassword() {
        return newPassword;
    }
    
    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }
    
    public String getSmsCode() {
        return smsCode;
    }
    
    public void setSmsCode(String smsCode) {
        this.smsCode = smsCode;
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
    
    public String getVerifyType() {
        return verifyType;
    }
    
    public void setVerifyType(String verifyType) {
        this.verifyType = verifyType;
    }
}
