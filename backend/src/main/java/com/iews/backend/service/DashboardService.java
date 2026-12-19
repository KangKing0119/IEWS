package com.iews.backend.service;

import com.iews.backend.dto.DashboardStats;
import com.iews.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 驾驶舱服务类
 */
@Service
public class DashboardService {
    
    @Autowired
    private UserRepository userRepository;
    
    /**
     * 获取驾驶舱统计数据
     */
    public DashboardStats getDashboardStats() {
        DashboardStats stats = new DashboardStats();
        
        // 总用户数
        stats.setTotalUsers(userRepository.count());
        
        LocalDate today = LocalDate.now();

        // 用户增长数据（最近30天：按天新增）
        int days = 30;
        Map<String, Long> userGrowthData = new LinkedHashMap<>();
        for (int i = days - 1; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            String dateStr = date.toString();

            LocalDateTime startOfDay = date.atStartOfDay();
            LocalDateTime endOfDay = date.plusDays(1).atStartOfDay();
            Long count = userRepository.countByCreateTimeBetween(startOfDay, endOfDay);

            userGrowthData.put(dateStr, count);
        }
        stats.setUserGrowthData(userGrowthData);

        return stats;
    }
}
