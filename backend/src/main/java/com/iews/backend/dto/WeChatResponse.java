package com.iews.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class WeChatResponse {
    
    @JsonProperty("openid")
    private String openid;
    
    @JsonProperty("session_key")
    private String sessionKey;
    
    @JsonProperty("errcode")
    private Integer errcode;
    
    @JsonProperty("errmsg")
    private String errmsg;
    
    public WeChatResponse() {}
    
    // Getters and Setters
    public String getOpenid() {
        return openid;
    }
    
    public void setOpenid(String openid) {
        this.openid = openid;
    }
    
    public String getSessionKey() {
        return sessionKey;
    }
    
    public void setSessionKey(String sessionKey) {
        this.sessionKey = sessionKey;
    }
    
    public Integer getErrcode() {
        return errcode;
    }
    
    public void setErrcode(Integer errcode) {
        this.errcode = errcode;
    }
    
    public String getErrmsg() {
        return errmsg;
    }
    
    public void setErrmsg(String errmsg) {
        this.errmsg = errmsg;
    }
    
    /**
     * 检查响应是否成功
     * @return 是否成功
     */
    public boolean isSuccess() {
        return errcode == null || errcode == 0;
    }
}
