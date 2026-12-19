package com.iews.backend.dto;

public class BarcodeResponse {
    private boolean success;
    private String message;
    private String goodsName;
    
    public BarcodeResponse() {}
    
    public BarcodeResponse(boolean success, String message) {
        this.success = success;
        this.message = message;
    }
    
    public BarcodeResponse(boolean success, String message, String goodsName) {
        this.success = success;
        this.message = message;
        this.goodsName = goodsName;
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
    
    public String getGoodsName() {
        return goodsName;
    }
    
    public void setGoodsName(String goodsName) {
        this.goodsName = goodsName;
    }
}
