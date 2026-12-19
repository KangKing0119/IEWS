package com.iews.backend.controller;

import com.iews.backend.entity.OperationLog;
import com.iews.backend.service.OperationLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 操作日志控制器
 */
@RestController
@RequestMapping("/api/admin/logs")
public class OperationLogController {
    
    @Autowired
    private OperationLogService operationLogService;
    
    /**
     * 分页获取所有日志
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> getAllLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            Page<OperationLog> logs = operationLogService.getAllLogs(page, size);
            
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("data", logs);
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    /**
     * 根据管理员ID查询日志
     */
    @GetMapping("/admin/{adminId}")
    public ResponseEntity<Map<String, Object>> getLogsByAdminId(
            @PathVariable Long adminId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            Page<OperationLog> logs = operationLogService.getLogsByAdminId(adminId, page, size);
            
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("data", logs);
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
}
