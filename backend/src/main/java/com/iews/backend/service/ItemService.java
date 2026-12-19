package com.iews.backend.service;

import com.iews.backend.dto.ItemRequest;
import com.iews.backend.dto.ItemResponse;
import com.iews.backend.entity.Item;
import com.iews.backend.repository.ItemRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ItemService {
    
    @Autowired
    private ItemRepository itemRepository;
    
    @Autowired
    private DeepSeekService deepSeekService;

    @Value("${file.upload.path:uploads}")
    private String uploadDir;
    
    /**
     * 获取用户所有物品
     */
    public List<ItemResponse> getUserItems(Long userId) {
        List<Item> items = itemRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return items.stream()
                .map(ItemResponse::new)
                .collect(Collectors.toList());
    }
    
    /**
     * 根据ID获取物品
     */
    public ItemResponse getItemById(Long itemId, Long userId) {
        Item item = itemRepository.findByIdAndUserId(itemId, userId);
        return item != null ? new ItemResponse(item) : null;
    }
    
    /**
     * 添加物品
     */
    public ItemResponse addItem(ItemRequest request, Long userId) {
        Item item = new Item();
        item.setUserId(userId);
        item.setName(request.getName());
        item.setImageUrl(request.getImageUrl());
        item.setLocation(request.getLocation());
        item.setProductionDate(request.getProductionDate());
        item.setExpirationPeriod(request.getExpirationPeriod());
        
        // 自动使用AI生成存储建议
        String advice = deepSeekService.generateStorageAdvice(request.getName());
        item.setStorageAdvice(advice);
        
        // 计算过期日期
        item.calculateExpiredDate();
        
        Item savedItem = itemRepository.save(item);
        return new ItemResponse(savedItem);
    }
    
    /**
     * 更新物品
     */
    public ItemResponse updateItem(Long itemId, ItemRequest request, Long userId) {
        Item item = itemRepository.findByIdAndUserId(itemId, userId);
        if (item == null) {
            return null;
        }
        
        if (request.getName() != null) {
            item.setName(request.getName());
        }
        
        // 如果更换了图片，删除旧图片
        if (request.getImageUrl() != null) {
            String oldImageUrl = item.getImageUrl();
            if (oldImageUrl != null && !oldImageUrl.equals(request.getImageUrl())) {
                deleteImageFile(oldImageUrl);
            }
            item.setImageUrl(request.getImageUrl());
        }
        
        if (request.getLocation() != null) {
            item.setLocation(request.getLocation());
        }
        if (request.getProductionDate() != null) {
            item.setProductionDate(request.getProductionDate());
        }
        if (request.getExpirationPeriod() != null) {
            item.setExpirationPeriod(request.getExpirationPeriod());
        }
        if (request.getStorageAdvice() != null) {
            item.setStorageAdvice(request.getStorageAdvice());
        }
        
        // 重新计算过期日期
        item.calculateExpiredDate();
        
        Item savedItem = itemRepository.save(item);
        return new ItemResponse(savedItem);
    }
    
    /**
     * 删除物品
     */
    public boolean deleteItem(Long itemId, Long userId) {
        Item item = itemRepository.findByIdAndUserId(itemId, userId);
        if (item != null) {
            // 删除关联的图片文件
            if (item.getImageUrl() != null) {
                deleteImageFile(item.getImageUrl());
            }
            itemRepository.delete(item);
            return true;
        }
        return false;
    }
    
    /**
     * 删除图片文件
     */
    private void deleteImageFile(String imageUrl) {
        if (imageUrl == null || !imageUrl.startsWith("/uploads/")) {
            return;
        }
        
        try {
            String filename = imageUrl.substring("/uploads/".length());
            Path filePath = Paths.get(uploadDir).resolve(filename).normalize();
            
            if (Files.exists(filePath)) {
                Files.delete(filePath);
                System.out.println("删除图片文件: " + filePath);
            }
        } catch (Exception e) {
            System.err.println("删除图片文件失败: " + e.getMessage());
            // 不抛出异常，避免影响业务逻辑
        }
    }
    
    /**
     * 搜索物品
     */
    public List<ItemResponse> searchItems(Long userId, String keyword) {
        List<Item> items = itemRepository.findByUserIdAndNameContainingOrderByCreatedAtDesc(userId, keyword);
        return items.stream()
                .map(ItemResponse::new)
                .collect(Collectors.toList());
    }
    
    /**
     * 搜索物品（支持筛选）
     */
    public List<ItemResponse> searchItems(Long userId, String keyword, String filter, Integer days) {
        List<Item> items = itemRepository.findByUserIdAndNameContainingOrderByCreatedAtDesc(userId, keyword);
        
        // 根据筛选条件过滤结果
        if (filter != null) {
            switch (filter) {
                case "expiring":
                    items = items.stream()
                            .filter(item -> item.getRemainingDays() >= 0 && item.getRemainingDays() <= (days != null ? days : 30))
                            .collect(Collectors.toList());
                    break;
                case "expired":
                    items = items.stream()
                            .filter(item -> item.getRemainingDays() < 0)
                            .collect(Collectors.toList());
                    break;
            }
        }
        
        return items.stream()
                .map(ItemResponse::new)
                .collect(Collectors.toList());
    }
    
    /**
     * 获取即将过期的物品
     */
    public List<ItemResponse> getItemsNearExpiration(Long userId, Integer days) {
        List<Item> items = itemRepository.findItemsNearExpirationForFilter(userId, days);
        return items.stream()
                .map(ItemResponse::new)
                .collect(Collectors.toList());
    }
    
    /**
     * 获取已过期的物品
     */
    public List<ItemResponse> getExpiredItems(Long userId) {
        List<Item> items = itemRepository.findExpiredItems(userId);
        return items.stream()
                .map(ItemResponse::new)
                .collect(Collectors.toList());
    }
    
    /**
     * 生成储存建议
     */
    public String generateStorageAdvice(String productName) {
        return deepSeekService.generateStorageAdvice(productName);
    }
}
