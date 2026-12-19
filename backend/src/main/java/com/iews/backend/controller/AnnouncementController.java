package com.iews.backend.controller;

import com.iews.backend.dto.AnnouncementRequest;
import com.iews.backend.dto.AnnouncementResponse;
import com.iews.backend.service.AnnouncementService;
import com.iews.backend.util.JwtUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/announcements")
public class AnnouncementController {
    
    @Autowired
    private AnnouncementService announcementService;
    
    @Autowired
    private JwtUtil jwtUtil;
    
    /**
     * 创建公告（管理员）
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> createAnnouncement(
            @Valid @RequestBody AnnouncementRequest request,
            @RequestHeader("Authorization") String token) {
        try {
            Long adminId = jwtUtil.getAdminIdFromToken(token.replace("Bearer ", ""));
            AnnouncementResponse response = announcementService.createAnnouncement(request, adminId);
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "公告创建成功");
            result.put("data", response);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "创建失败: " + e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }
    
    /**
     * 更新公告（管理员）
     */
    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updateAnnouncement(
            @PathVariable Long id,
            @Valid @RequestBody AnnouncementRequest request,
            @RequestHeader("Authorization") String token) {
        try {
            Long adminId = jwtUtil.getAdminIdFromToken(token.replace("Bearer ", ""));
            AnnouncementResponse response = announcementService.updateAnnouncement(id, request, adminId);
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "公告更新成功");
            result.put("data", response);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "更新失败: " + e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }
    
    /**
     * 删除公告（管理员）
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteAnnouncement(
            @PathVariable Long id,
            @RequestHeader("Authorization") String token) {
        try {
            Long adminId = jwtUtil.getAdminIdFromToken(token.replace("Bearer ", ""));
            announcementService.deleteAnnouncement(id, adminId);
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "公告删除成功");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "删除失败: " + e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }
    
    /**
     * 切换公告状态（管理员）
     */
    @PatchMapping("/{id}/toggle")
    public ResponseEntity<Map<String, Object>> toggleAnnouncementStatus(
            @PathVariable Long id,
            @RequestHeader("Authorization") String token) {
        try {
            Long adminId = jwtUtil.getAdminIdFromToken(token.replace("Bearer ", ""));
            AnnouncementResponse response = announcementService.toggleStatus(id, adminId);
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "状态切换成功");
            result.put("data", response);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "状态切换失败: " + e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }
    
    /**
     * 获取公告详情
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getAnnouncementById(@PathVariable Long id) {
        try {
            AnnouncementResponse response = announcementService.getAnnouncementById(id);
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("data", response);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "获取失败: " + e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }
    
    /**
     * 分页获取公告列表（管理员）
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getAnnouncementList(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            Page<AnnouncementResponse> announcements = announcementService.getAnnouncementList(page, size);
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("data", announcements.getContent());
            result.put("total", announcements.getTotalElements());
            result.put("currentPage", announcements.getNumber());
            result.put("totalPages", announcements.getTotalPages());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "获取列表失败: " + e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }
    
    /**
     * 获取活跃的公告列表（小程序端）
     */
    @GetMapping("/active")
    public ResponseEntity<Map<String, Object>> getActiveAnnouncements() {
        try {
            List<AnnouncementResponse> announcements = announcementService.getActiveAnnouncements();
            
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("data", announcements);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "获取公告失败: " + e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }
}
