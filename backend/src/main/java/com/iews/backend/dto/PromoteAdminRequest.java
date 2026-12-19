package com.iews.backend.dto;

/**
 * 提升管理员等级请求（root专用：1级 -> 2级）
 */
public class PromoteAdminRequest {
    private Long adminId;

    public Long getAdminId() {
        return adminId;
    }

    public void setAdminId(Long adminId) {
        this.adminId = adminId;
    }
}

