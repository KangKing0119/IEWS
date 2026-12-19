package com.iews.backend.controller;

import com.iews.backend.dto.ApiConfigRequest;
import com.iews.backend.dto.ApiConfigResponse;
import com.iews.backend.entity.ApiConfig;
import com.iews.backend.service.ApiConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * API配置管理控制器
 */
@RestController
@RequestMapping("/api/admin/api-configs")
public class ApiConfigController {
    
    @Autowired
    private ApiConfigService apiConfigService;
    
    /**
     * 获取所有API配置
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllApiConfigs() {
        try {
            List<ApiConfig> configs = apiConfigService.getAllApiConfigs();
            List<ApiConfigResponse> responses = configs.stream()
                .map(ApiConfigResponse::new)
                .collect(Collectors.toList());
            
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("data", responses);
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    /**
     * 更新API配置
     */
    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updateApiConfig(
            @PathVariable Long id,
            @RequestBody ApiConfigRequest request,
            @RequestHeader("Admin-Id") Long adminId) {
        try {
            ApiConfig updatedConfig = apiConfigService.updateApiConfig(id, request, adminId);
            
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("message", "API配置更新成功");
            result.put("data", new ApiConfigResponse(updatedConfig));
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    /**
     * 切换API配置状态
     */
    @PutMapping("/{id}/toggle-status")
    public ResponseEntity<Map<String, Object>> toggleStatus(
            @PathVariable Long id,
            @RequestHeader("Admin-Id") Long adminId) {
        try {
            ApiConfig updatedConfig = apiConfigService.toggleStatus(id, adminId);
            
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("message", "状态切换成功");
            result.put("data", new ApiConfigResponse(updatedConfig));
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
}
