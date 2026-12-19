package com.iews.backend.controller;

import com.iews.backend.annotation.RequireAuth;
import com.iews.backend.dto.ItemRequest;
import com.iews.backend.dto.ItemResponse;
import com.iews.backend.service.ItemService;
import com.iews.backend.util.InputValidator;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/items")
public class ItemController {
    
    @Autowired
    private ItemService itemService;
    
    /**
     * 获取用户物品列表
     */
    @RequireAuth
    @GetMapping
    public ResponseEntity<Map<String, Object>> getUserItems(HttpServletRequest httpRequest) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            Long userId = (Long) httpRequest.getAttribute("userId");
            List<ItemResponse> items = itemService.getUserItems(userId);
            
            response.put("success", true);
            response.put("data", items);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "获取物品列表失败：" + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    /**
     * 根据ID获取物品详情
     */
    @RequireAuth
    @GetMapping("/{itemId}")
    public ResponseEntity<Map<String, Object>> getItemById(
            @PathVariable Long itemId,
            HttpServletRequest httpRequest) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            Long userId = (Long) httpRequest.getAttribute("userId");
            
            ItemResponse item = itemService.getItemById(itemId, userId);
            if (item != null) {
                response.put("success", true);
                response.put("data", item);
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("message", "物品不存在");
                return ResponseEntity.notFound().build();
            }
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "获取物品详情失败：" + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    /**
     * 添加物品
     */
    @RequireAuth
    @PostMapping
    public ResponseEntity<Map<String, Object>> addItem(
            @RequestBody ItemRequest request,
            HttpServletRequest httpRequest) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            Long userId = (Long) httpRequest.getAttribute("userId");
            
            // 验证必填字段
            if (request.getName() == null || request.getName().trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "物品名称不能为空");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 验证物品名称长度和内容
            String name = request.getName().trim();
            if (!InputValidator.isValidLength(name, 1, 100)) {
                response.put("success", false);
                response.put("message", "物品名称长度必须在1-100字符之间");
                return ResponseEntity.badRequest().body(response);
            }
            
            if (InputValidator.containsDangerousChars(name)) {
                response.put("success", false);
                response.put("message", "物品名称包含非法字符");
                return ResponseEntity.badRequest().body(response);
            }
            
            if (request.getProductionDate() == null) {
                response.put("success", false);
                response.put("message", "生产日期不能为空");
                return ResponseEntity.badRequest().body(response);
            }
            
            if (request.getExpirationPeriod() == null || request.getExpirationPeriod() <= 0) {
                response.put("success", false);
                response.put("message", "保质期必须大于0");
                return ResponseEntity.badRequest().body(response);
            }
            
            ItemResponse item = itemService.addItem(request, userId);
            
            response.put("success", true);
            response.put("message", "添加成功");
            response.put("data", item);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "添加物品失败：" + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    /**
     * 更新物品
     */
    @RequireAuth
    @PutMapping("/{itemId}")
    public ResponseEntity<Map<String, Object>> updateItem(
            @PathVariable Long itemId,
            @RequestBody ItemRequest request,
            HttpServletRequest httpRequest) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            Long userId = (Long) httpRequest.getAttribute("userId");
            
            // 验证输入
            if (request.getName() != null) {
                String name = request.getName().trim();
                if (!InputValidator.isValidLength(name, 1, 100)) {
                    response.put("success", false);
                    response.put("message", "物品名称长度必须在1-100字符之间");
                    return ResponseEntity.badRequest().body(response);
                }
                if (InputValidator.containsDangerousChars(name)) {
                    response.put("success", false);
                    response.put("message", "物品名称包含非法字符");
                    return ResponseEntity.badRequest().body(response);
                }
            }
            
            ItemResponse item = itemService.updateItem(itemId, request, userId);
            if (item != null) {
                response.put("success", true);
                response.put("message", "更新成功");
                response.put("data", item);
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("message", "物品不存在");
                return ResponseEntity.notFound().build();
            }
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "更新物品失败：" + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    /**
     * 删除物品
     */
    @RequireAuth
    @DeleteMapping("/{itemId}")
    public ResponseEntity<Map<String, Object>> deleteItem(
            @PathVariable Long itemId,
            HttpServletRequest httpRequest) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            Long userId = (Long) httpRequest.getAttribute("userId");
            
            boolean deleted = itemService.deleteItem(itemId, userId);
            if (deleted) {
                response.put("success", true);
                response.put("message", "删除成功");
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("message", "物品不存在");
                return ResponseEntity.notFound().build();
            }
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "删除物品失败：" + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    /**
     * 搜索物品
     */
    @RequireAuth
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> searchItems(
            @RequestParam String keyword,
            @RequestParam(required = false) String filter,
            @RequestParam(required = false) Integer days,
            HttpServletRequest httpRequest) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            Long userId = (Long) httpRequest.getAttribute("userId");
            
            // 验证搜索关键词
            if (keyword == null || keyword.trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "搜索关键词不能为空");
                return ResponseEntity.badRequest().body(response);
            }
            
            String trimmedKeyword = keyword.trim();
            // 限制搜索关键词长度
            if (!InputValidator.isValidLength(trimmedKeyword, 1, 100)) {
                response.put("success", false);
                response.put("message", "搜索关键词长度必须在1-100字符之间");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 检查危险字符
            if (InputValidator.containsDangerousChars(trimmedKeyword)) {
                response.put("success", false);
                response.put("message", "搜索关键词包含非法字符");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 验证filter参数
            if (filter != null && InputValidator.containsDangerousChars(filter)) {
                response.put("success", false);
                response.put("message", "筛选条件包含非法字符");
                return ResponseEntity.badRequest().body(response);
            }
            
            List<ItemResponse> items = itemService.searchItems(userId, trimmedKeyword, filter, days);
            
            response.put("success", true);
            response.put("data", items);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "搜索失败：" + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    /**
     * 获取即将过期的物品
     */
    @RequireAuth
    @GetMapping("/expiring")
    public ResponseEntity<Map<String, Object>> getExpiringItems(
            @RequestParam(defaultValue = "30") Integer days,
            HttpServletRequest httpRequest) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            Long userId = (Long) httpRequest.getAttribute("userId");
            
            // 验证days参数范围
            if (days == null || days < 1 || days > 365) {
                response.put("success", false);
                response.put("message", "天数必须在1-365之间");
                return ResponseEntity.badRequest().body(response);
            }
            
            List<ItemResponse> items = itemService.getItemsNearExpiration(userId, days);
            
            response.put("success", true);
            response.put("data", items);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "获取即将过期物品失败：" + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    /**
     * 获取已过期的物品
     */
    @RequireAuth
    @GetMapping("/expired")
    public ResponseEntity<Map<String, Object>> getExpiredItems(HttpServletRequest httpRequest) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            Long userId = (Long) httpRequest.getAttribute("userId");
            
            List<ItemResponse> items = itemService.getExpiredItems(userId);
            
            response.put("success", true);
            response.put("data", items);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "获取已过期物品失败：" + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    /**
     * 生成储存建议
     */
    @RequireAuth
    @PostMapping("/generate-advice")
    public ResponseEntity<Map<String, Object>> generateStorageAdvice(
            @RequestParam("productName") String productName,
            HttpServletRequest httpRequest) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            Long userId = (Long) httpRequest.getAttribute("userId");
            
            if (productName == null || productName.trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "商品名称不能为空");
                return ResponseEntity.badRequest().body(response);
            }
            
            String trimmedProductName = productName.trim();
            // 验证商品名称长度和内容
            if (!InputValidator.isValidLength(trimmedProductName, 1, 100)) {
                response.put("success", false);
                response.put("message", "商品名称长度必须在1-100字符之间");
                return ResponseEntity.badRequest().body(response);
            }
            
            if (InputValidator.containsDangerousChars(trimmedProductName)) {
                response.put("success", false);
                response.put("message", "商品名称包含非法字符");
                return ResponseEntity.badRequest().body(response);
            }
            
            String advice = itemService.generateStorageAdvice(trimmedProductName);
            
            response.put("success", true);
            response.put("data", advice);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "生成储存建议失败：" + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
}
