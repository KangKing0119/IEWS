package com.iews.backend.controller;

import com.iews.backend.dto.UserStatResponse;
import com.iews.backend.service.AdminUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 管理员端用户管理控制器
 */
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {
    
    @Autowired
    private AdminUserService adminUserService;

    @Autowired
    private com.iews.backend.service.AdminService adminService;
    
    /**
     * 分页获取所有用户
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            Page<UserStatResponse> users = adminUserService.getAllUsers(page, size);
            
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("data", users);
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    /**
     * 搜索用户
     */
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> searchUsers(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            Page<UserStatResponse> users = adminUserService.searchUsers(keyword, page, size);
            
            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("data", users);
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 封禁用户
     */
    @PutMapping("/{id}/ban")
    public ResponseEntity<Map<String, Object>> banUser(
            @PathVariable Long id,
            @RequestHeader("Admin-Id") Long adminId) {
        try {
            // 检查操作者权限：仅2级以上管理员可封禁用户
            com.iews.backend.entity.Admin operator = adminService.getAdminEntityById(adminId);
            if (operator == null) {
                throw new RuntimeException("管理员不存在");
            }
            
            String operatorRole = operator.getRole();
            if (com.iews.backend.service.AdminService.ROLE_NORMAL.equals(operatorRole)) {
                throw new RuntimeException("无权限：普通管理员无法封禁用户");
            }
            
            adminUserService.banUser(id);
            

            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("message", "封禁成功");
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 解封用户
     */
    @PutMapping("/{id}/unban")
    public ResponseEntity<Map<String, Object>> unbanUser(
            @PathVariable Long id,
            @RequestHeader("Admin-Id") Long adminId) {
        try {
            // 检查操作者权限：仅2级以上管理员可解封用户
            com.iews.backend.entity.Admin operator = adminService.getAdminEntityById(adminId);
            if (operator == null) {
                throw new RuntimeException("管理员不存在");
            }

            String operatorRole = operator.getRole();
            if (com.iews.backend.service.AdminService.ROLE_NORMAL.equals(operatorRole)) {
                throw new RuntimeException("无权限：普通管理员无法解封用户");
            }

            adminUserService.unbanUser(id);

            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("message", "解封成功");
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("code", 400);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * 删除用户（硬删除）
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteUser(
            @PathVariable Long id,
            @RequestHeader("Admin-Id") Long adminId) {
        try {
            // 检查操作者权限：仅2级以上管理员可删除用户
            com.iews.backend.entity.Admin operator = adminService.getAdminEntityById(adminId);
            if (operator == null) {
                throw new RuntimeException("管理员不存在");
            }

            String operatorRole = operator.getRole();
            if (com.iews.backend.service.AdminService.ROLE_NORMAL.equals(operatorRole)) {
                throw new RuntimeException("无权限：普通管理员无法删除用户");
            }

            adminUserService.deleteUser(id);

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
