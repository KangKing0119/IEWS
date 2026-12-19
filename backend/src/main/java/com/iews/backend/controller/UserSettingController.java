package com.iews.backend.controller;

import com.iews.backend.dto.UserSettingRequest;
import com.iews.backend.entity.UserSetting;
import com.iews.backend.service.UserSettingService;
import com.iews.backend.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/settings")
public class UserSettingController {
    
    @Autowired
    private UserSettingService userSettingService;
    
    @Autowired
    private JwtUtil jwtUtil;
    
    /**
     * 获取用户设置
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getUserSetting(@RequestHeader("Authorization") String token) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            String actualToken = token.replace("Bearer ", "");
            Long userId = jwtUtil.getUserIdFromToken(actualToken);
            
            UserSetting setting = userSettingService.getUserSetting(userId);
            
            response.put("success", true);
            response.put("data", setting);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "获取用户设置失败：" + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    /**
     * 更新用户设置
     */
    @PutMapping
    public ResponseEntity<Map<String, Object>> updateUserSetting(
            @RequestBody UserSettingRequest request,
            @RequestHeader("Authorization") String token) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            String actualToken = token.replace("Bearer ", "");
            Long userId = jwtUtil.getUserIdFromToken(actualToken);
            
            // 验证阈值设置
            if (request.getFirstThreshold() != null && request.getFirstThreshold() < 1) {
                response.put("success", false);
                response.put("message", "第一次提醒阈值必须大于0");
                return ResponseEntity.badRequest().body(response);
            }
            
            if (request.getSecondThreshold() != null && request.getSecondThreshold() < 1) {
                response.put("success", false);
                response.put("message", "第二次提醒阈值必须大于0");
                return ResponseEntity.badRequest().body(response);
            }
            
            if (request.getFirstThreshold() != null && request.getSecondThreshold() != null 
                && request.getFirstThreshold() <= request.getSecondThreshold()) {
                response.put("success", false);
                response.put("message", "第一次提醒阈值必须大于第二次提醒阈值");
                return ResponseEntity.badRequest().body(response);
            }
            
            UserSetting setting = userSettingService.updateUserSetting(userId, request);
            
            response.put("success", true);
            response.put("message", "设置更新成功");
            response.put("data", setting);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "更新用户设置失败：" + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
}
