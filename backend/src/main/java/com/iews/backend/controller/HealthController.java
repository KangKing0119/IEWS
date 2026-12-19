package com.iews.backend.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;

/**
 * 健康检查控制器
 * 提供标准的健康检查端点
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {
    
    @Autowired
    private DataSource dataSource;
    
    @Autowired
    private Environment environment;
    
    /**
     * 基础健康检查
     * 返回服务状态
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");
        response.put("service", "IEWS Backend");
        return ResponseEntity.ok(response);
    }
    
    /**
     * 详细健康检查
     * 包括数据库连接检查
     */
    @GetMapping("/detailed")
    public ResponseEntity<Map<String, Object>> detailedHealth() {
        Map<String, Object> response = new HashMap<>();
        Map<String, Object> components = new HashMap<>();
        
        // 检查数据库连接
        boolean dbHealthy = checkDatabase();
        components.put("database", dbHealthy ? "UP" : "DOWN");
        
        // 检查环境
        String[] activeProfiles = environment.getActiveProfiles();
        components.put("environment", activeProfiles.length > 0 ? activeProfiles[0] : "default");
        
        response.put("status", dbHealthy ? "UP" : "DOWN");
        response.put("components", components);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * 检查数据库连接
     */
    private boolean checkDatabase() {
        try (Connection connection = dataSource.getConnection()) {
            return connection.isValid(2); // 2秒超时
        } catch (Exception e) {
            return false;
        }
    }
}
