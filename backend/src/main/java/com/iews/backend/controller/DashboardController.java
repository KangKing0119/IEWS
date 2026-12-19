package com.iews.backend.controller;

import com.iews.backend.dto.DashboardStats;
import com.iews.backend.service.DashboardService;
import com.iews.backend.service.ServerMetricsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 驾驶舱控制器
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    
    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private ServerMetricsService serverMetricsService;
    
    /**
     * 获取驾驶舱统计数据（业务：用户等）
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getDashboardStats() {
        try {
            DashboardStats stats = dashboardService.getDashboardStats();

            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("data", stats);
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 获取服务器性能监控指标（单机 Ubuntu 22.04）
     */
    @GetMapping("/server/metrics")
    public ResponseEntity<Map<String, Object>> getServerMetrics() {
        try {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("data", serverMetricsService.collect());
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
}
