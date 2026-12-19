package com.iews.backend.dto;

/**
 * 修改手机号请求DTO（流程A：旧号验证码 + 新号验证码）
 */
public class ChangePhoneRequest {
    private String oldPhoneCode;
    private String newPhone;
    private String newPhoneCode;

    public String getOldPhoneCode() {
        return oldPhoneCode;
    }

    public void setOldPhoneCode(String oldPhoneCode) {
        this.oldPhoneCode = oldPhoneCode;
    }

    public String getNewPhone() {
        return newPhone;
    }

    public void setNewPhone(String newPhone) {
        this.newPhone = newPhone;
    }

    public String getNewPhoneCode() {
        return newPhoneCode;
    }

    public void setNewPhoneCode(String newPhoneCode) {
        this.newPhoneCode = newPhoneCode;
    }
}

