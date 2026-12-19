package com.iews.backend.dto;

import java.util.Map;

/**
 * 驾驶舱统计数据DTO
 */
public class DashboardStats {
    private Long totalUsers;
    private Map<String, Long> userGrowthData;
    
    public DashboardStats() {}
    
    public Long getTotalUsers() {
        return totalUsers;
    }
    
    public void setTotalUsers(Long totalUsers) {
        this.totalUsers = totalUsers;
    }
    
    public Map<String, Long> getUserGrowthData() {
        return userGrowthData;
    }

    public void setUserGrowthData(Map<String, Long> userGrowthData) {
        this.userGrowthData = userGrowthData;
    }
}
