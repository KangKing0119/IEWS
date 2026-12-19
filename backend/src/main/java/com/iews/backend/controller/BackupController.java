package com.iews.backend.controller;

import com.iews.backend.entity.BackupRecord;
import com.iews.backend.service.BackupService;
import com.iews.backend.service.OperationLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 备份控制器
 */
@RestController
@RequestMapping("/api/admin/backup")
public class BackupController {
    
    @Autowired
    private BackupService backupService;
    
    @Autowired
    private OperationLogService operationLogService;
    
    /**
     * 手动备份
     */
    @PostMapping("/manual")
    public ResponseEntity<Map<String, Object>> manualBackup(@RequestHeader("Admin-Id") Long adminId) {
        try {
            BackupRecord record = backupService.manualBackup(adminId);
            
            // 记录操作日志
            operationLogService.log(
                adminId,
                "手动备份",
                "执行数据库手动备份",
                "backup_records",
                record.getId()
            );
            
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("message", "备份" + (record.getStatus().equals("success") ? "成功" : "失败"));
            result.put("data", record);
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    /**
     * 获取所有备份记录
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> getAllBackups(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            Page<BackupRecord> backups = backupService.getAllBackups(page, size);
            
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("data", backups);
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    /**
     * 删除备份
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteBackup(
            @PathVariable Long id,
            @RequestHeader("Admin-Id") Long adminId) {
        try {
            backupService.deleteBackup(id);
            
            // 记录操作日志
            operationLogService.log(
                adminId,
                "删除备份",
                "删除备份记录ID: " + id,
                "backup_records",
                id
            );
            
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("message", "删除成功");
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
}
