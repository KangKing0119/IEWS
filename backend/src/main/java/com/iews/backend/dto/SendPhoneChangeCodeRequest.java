package com.iews.backend.dto;

/**
 * 发送修改手机号验证码请求DTO
 */
public class SendPhoneChangeCodeRequest {
    private String captcha;
    private String captchaKey;
    private String phone; // 当发送新手机号验证码时传入新手机号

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

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}

