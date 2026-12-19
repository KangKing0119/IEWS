package com.iews.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 文件管理服务
 */
@Service
public class FileService {
    
    @Value("${file.upload.path:uploads}")
    private String uploadDir;
    
    /**
     * 删除上传的图片文件
     * @param imageUrl 图片URL（例如：/uploads/avatar_xxx.jpg）
     * @return 是否删除成功
     */
    public boolean deleteImageFile(String imageUrl) {
        if (imageUrl == null || imageUrl.trim().isEmpty()) {
            return false;
        }
        
        try {
            // 从URL中提取文件名
            if (!imageUrl.startsWith("/uploads/")) {
                System.err.println("❌ 无效的图片URL: " + imageUrl);
                return false;
            }
            
            String filename = imageUrl.substring("/uploads/".length());
            Path filePath = Paths.get(uploadDir).resolve(filename).normalize();
            
            // 检查文件是否存在
            if (!Files.exists(filePath)) {
                System.out.println("⚠️ 文件不存在，跳过删除: " + filePath);
                return false;
            }
            
            // 删除文件
            Files.delete(filePath);
            System.out.println("✅ 已删除文件: " + filePath);
            return true;
            
        } catch (IOException e) {
            System.err.println("❌ 删除文件失败: " + imageUrl);
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * 批量删除图片文件
     * @param imageUrls 图片URL数组
     */
    public void deleteImageFiles(String... imageUrls) {
        if (imageUrls == null || imageUrls.length == 0) {
            return;
        }
        
        for (String imageUrl : imageUrls) {
            deleteImageFile(imageUrl);
        }
    }
}

