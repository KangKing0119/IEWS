package com.iews.backend.dto;

import java.time.LocalDate;

public class ItemRequest {
    private String name;
    private String imageUrl;
    private String location;
    private LocalDate productionDate;
    private Integer expirationPeriod;
    private String storageAdvice;
    private String barcode; // 条码（用于扫码添加）
    
    public ItemRequest() {}
    
    // Getters and Setters
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public String getImageUrl() {
        return imageUrl;
    }
    
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }
    
    public String getLocation() {
        return location;
    }
    
    public void setLocation(String location) {
        this.location = location;
    }
    
    public LocalDate getProductionDate() {
        return productionDate;
    }
    
    public void setProductionDate(LocalDate productionDate) {
        this.productionDate = productionDate;
    }
    
    public Integer getExpirationPeriod() {
        return expirationPeriod;
    }
    
    public void setExpirationPeriod(Integer expirationPeriod) {
        this.expirationPeriod = expirationPeriod;
    }
    
    public String getStorageAdvice() {
        return storageAdvice;
    }
    
    public void setStorageAdvice(String storageAdvice) {
        this.storageAdvice = storageAdvice;
    }
    
    public String getBarcode() {
        return barcode;
    }
    
    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }
}
