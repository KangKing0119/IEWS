package com.iews.backend.controller;

import com.iews.backend.annotation.RequireAuth;
import com.iews.backend.util.FileTypeValidator;
import com.iews.backend.util.InputValidator;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/upload")
public class FileUploadController {
    
    @Value("${file.upload.path:uploads}")
    private String uploadDir;
    
    /**
     * 上传图片
     */
    @RequireAuth
    @PostMapping("/image")
    public ResponseEntity<Map<String, Object>> uploadImage(
            @RequestParam("file") MultipartFile file,
            HttpServletRequest httpRequest) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // 从拦截器设置的属性中获取用户ID
            Long userId = (Long) httpRequest.getAttribute("userId");
            
            // 验证文件
            if (file.isEmpty()) {
                response.put("success", false);
                response.put("message", "文件不能为空");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 验证文件大小（最大5MB）
            if (file.getSize() > 5 * 1024 * 1024) {
                response.put("success", false);
                response.put("message", "图片大小不能超过5MB");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 验证文件名安全性
            String originalFilename = file.getOriginalFilename();
            if (originalFilename == null || !InputValidator.isValidFilename(originalFilename)) {
                response.put("success", false);
                response.put("message", "文件名不合法");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 验证文件扩展名
            if (!InputValidator.isValidImageExtension(originalFilename)) {
                response.put("success", false);
                response.put("message", "不支持的图片格式，仅支持jpg、jpeg、png、gif、webp");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 双重验证：Content-Type + 文件内容Magic Number
            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                response.put("success", false);
                response.put("message", "只能上传图片文件");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 验证文件真实类型（Magic Number验证，防止Content-Type伪造）
            if (!FileTypeValidator.isValidImageFile(file)) {
                response.put("success", false);
                response.put("message", "文件类型验证失败，请上传有效的图片文件");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 验证Content-Type与文件真实类型是否匹配
            String realMimeType = FileTypeValidator.getRealMimeType(file);
            if (realMimeType != null && !realMimeType.equals(contentType)) {
                response.put("success", false);
                response.put("message", "文件类型不匹配");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 创建上传目录
            Path uploadPath = Paths.get(uploadDir);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
            
            // 生成唯一文件名
            String fileExtension = "";
            if (originalFilename.contains(".")) {
                fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }
            
            // 使用时间戳和UUID生成文件名
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
            String uniqueId = UUID.randomUUID().toString().substring(0, 8);
            String newFilename = "item_" + timestamp + "_" + uniqueId + fileExtension;
            
            // 保存文件
            Path filePath = uploadPath.resolve(newFilename);
            Files.copy(file.getInputStream(), filePath);
            
            // 返回文件URL
            String fileUrl = "/uploads/" + newFilename;
            
            response.put("success", true);
            response.put("message", "上传成功");
            response.put("data", fileUrl);
            return ResponseEntity.ok(response);
            
        } catch (IOException e) {
            response.put("success", false);
            response.put("message", "文件上传失败");
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "上传失败");
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    /**
     * 上传用户头像
     */
    @RequireAuth
    @PostMapping("/avatar")
    public ResponseEntity<Map<String, Object>> uploadAvatar(
            @RequestParam("file") MultipartFile file,
            HttpServletRequest httpRequest) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // 从拦截器设置的属性中获取用户ID
            Long userId = (Long) httpRequest.getAttribute("userId");
            
            // 验证文件
            if (file == null || file.isEmpty()) {
                response.put("success", false);
                response.put("message", "文件不能为空");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 验证文件大小（最大2MB）
            if (file.getSize() > 2 * 1024 * 1024) {
                response.put("success", false);
                response.put("message", "头像大小不能超过2MB");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 验证文件名安全性
            String originalFilename = file.getOriginalFilename();
            if (originalFilename == null || !InputValidator.isValidFilename(originalFilename)) {
                response.put("success", false);
                response.put("message", "文件名不合法");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 验证文件扩展名
            if (!InputValidator.isValidImageExtension(originalFilename)) {
                response.put("success", false);
                response.put("message", "不支持的图片格式，仅支持jpg、jpeg、png、gif、webp");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 双重验证：Content-Type + 文件内容Magic Number
            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                response.put("success", false);
                response.put("message", "只能上传图片文件");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 验证文件真实类型（Magic Number验证，防止Content-Type伪造）
            if (!FileTypeValidator.isValidImageFile(file)) {
                response.put("success", false);
                response.put("message", "文件类型验证失败，请上传有效的图片文件");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 验证Content-Type与文件真实类型是否匹配
            String realMimeType = FileTypeValidator.getRealMimeType(file);
            if (realMimeType != null && !realMimeType.equals(contentType)) {
                response.put("success", false);
                response.put("message", "文件类型不匹配");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 创建上传目录
            Path uploadPath = Paths.get(uploadDir);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
            
            // 生成唯一文件名
            String fileExtension = "";
            if (originalFilename.contains(".")) {
                fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }
            
            // 使用时间戳和UUID生成文件名
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
            String uniqueId = UUID.randomUUID().toString().substring(0, 8);
            String newFilename = "avatar_" + timestamp + "_" + uniqueId + fileExtension;
            
            // 保存文件
            Path filePath = uploadPath.resolve(newFilename);
            Files.copy(file.getInputStream(), filePath);
            
            // 返回文件URL
            String fileUrl = "/uploads/" + newFilename;
            
            response.put("success", true);
            response.put("message", "头像上传成功");
            response.put("data", fileUrl);
            return ResponseEntity.ok(response);
            
        } catch (IOException e) {
            response.put("success", false);
            response.put("message", "文件上传失败");
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "上传失败");
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    /**
     * 删除图片
     * 安全增强：多重验证防止路径遍历攻击
     */
    @RequireAuth
    @DeleteMapping("/image")
    public ResponseEntity<Map<String, Object>> deleteImage(
            @RequestParam("url") String imageUrl,
            HttpServletRequest httpRequest) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // 从拦截器设置的属性中获取用户ID
            Long userId = (Long) httpRequest.getAttribute("userId");
            
            // 验证输入
            if (imageUrl == null || imageUrl.trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "图片URL不能为空");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 检查危险字符
            if (InputValidator.containsDangerousChars(imageUrl)) {
                response.put("success", false);
                response.put("message", "图片URL包含非法字符");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 从URL中提取文件名
            if (!imageUrl.startsWith("/uploads/")) {
                response.put("success", false);
                response.put("message", "无效的图片URL");
                return ResponseEntity.badRequest().body(response);
            }
            
            String filename = imageUrl.substring("/uploads/".length());
            
            // 验证文件名安全性，防止路径遍历攻击
            if (!InputValidator.isValidFilename(filename) || filename.contains("..")) {
                response.put("success", false);
                response.put("message", "文件名不合法");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 规范化路径
            Path filePath = Paths.get(uploadDir).resolve(filename).normalize();
            
            // 再次验证路径是否在允许的目录内，防止路径遍历攻击
            Path uploadDir = Paths.get(this.uploadDir).normalize().toAbsolutePath();
            Path normalizedFilePath = filePath.toAbsolutePath();
            
            if (!normalizedFilePath.startsWith(uploadDir)) {
                response.put("success", false);
                response.put("message", "无效的文件路径");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 验证文件路径不包含任何危险字符
            String pathString = normalizedFilePath.toString();
            if (pathString.contains("..") || pathString.contains("//") || pathString.contains("\\\\")) {
                response.put("success", false);
                response.put("message", "文件路径不安全");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 删除文件
            if (Files.exists(filePath)) {
                Files.delete(filePath);
                response.put("success", true);
                response.put("message", "删除成功");
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("message", "文件不存在");
                return ResponseEntity.badRequest().body(response);
            }
            
        } catch (IOException e) {
            response.put("success", false);
            response.put("message", "删除失败");
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "删除失败");
            return ResponseEntity.badRequest().body(response);
        }
    }
}
