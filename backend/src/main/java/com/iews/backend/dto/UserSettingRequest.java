package com.iews.backend.dto;

public class UserSettingRequest {
    private Integer firstThreshold;
    private Integer secondThreshold;
    
    public UserSettingRequest() {}
    
    // Getters and Setters
    public Integer getFirstThreshold() {
        return firstThreshold;
    }
    
    public void setFirstThreshold(Integer firstThreshold) {
        this.firstThreshold = firstThreshold;
    }
    
    public Integer getSecondThreshold() {
        return secondThreshold;
    }
    
    public void setSecondThreshold(Integer secondThreshold) {
        this.secondThreshold = secondThreshold;
    }
}
