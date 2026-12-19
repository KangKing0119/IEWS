package com.iews.backend.controller;

import com.iews.backend.entity.Notification;
import com.iews.backend.service.NotificationService;
import com.iews.backend.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    
    @Autowired
    private NotificationService notificationService;
    
    @Autowired
    private JwtUtil jwtUtil;
    
    /**
     * 获取用户通知列表
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getUserNotifications(@RequestHeader("Authorization") String token) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            String actualToken = token.replace("Bearer ", "");
            Long userId = jwtUtil.getUserIdFromToken(actualToken);
            
            List<Notification> notifications = notificationService.getUserNotifications(userId);
            
            response.put("success", true);
            response.put("data", notifications);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "获取通知列表失败：" + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    /**
     * 手动触发过期检查（为当前用户创建通知）
     */
    @PostMapping("/check")
    public ResponseEntity<Map<String, Object>> checkExpiration(@RequestHeader("Authorization") String token) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            String actualToken = token.replace("Bearer ", "");
            Long userId = jwtUtil.getUserIdFromToken(actualToken);
            
            notificationService.createExpirationNotification(userId);
            
            response.put("success", true);
            response.put("message", "检查完成");
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "检查失败：" + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
}
