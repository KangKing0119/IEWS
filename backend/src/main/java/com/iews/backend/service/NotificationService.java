package com.iews.backend.service;

import com.iews.backend.entity.Item;
import com.iews.backend.entity.Notification;
import com.iews.backend.entity.UserSetting;
import com.iews.backend.repository.ItemRepository;
import com.iews.backend.repository.NotificationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotificationService {
    
    @Autowired
    private NotificationRepository notificationRepository;
    
    @Autowired
    private ItemRepository itemRepository;
    
    @Autowired
    private UserSettingService userSettingService;
    
    /**
     * 获取用户通知
     */
    public List<Notification> getUserNotifications(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }
    
    /**
     * 为用户创建过期提醒通知
     */
    public void createExpirationNotification(Long userId) {
        UserSetting setting = userSettingService.getUserSetting(userId);
        
        // 第一次提醒
        List<Item> firstItems = itemRepository.findItemsNearExpiration(userId, setting.getFirstThreshold());
        for (Item item : firstItems) {
            long remainingDays = item.getRemainingDays();
            String content = String.format("您的%s还有%d天过期，存放位置：%s", 
                item.getName(), remainingDays, item.getLocation() != null ? item.getLocation() : "未设置");
            
            Notification notification = new Notification(userId, item.getId(), content, (int)remainingDays);
            notificationRepository.save(notification);
            
            // 标记已通知
            item.setIsNotified(true);
            itemRepository.save(item);
        }
        
        // 第二次提醒
        List<Item> secondItems = itemRepository.findItemsNearExpiration(userId, setting.getSecondThreshold());
        for (Item item : secondItems) {
            long remainingDays = item.getRemainingDays();
            String content = String.format("紧急提醒：您的%s还有%d天过期，请尽快使用！存放位置：%s", 
                item.getName(), remainingDays, item.getLocation() != null ? item.getLocation() : "未设置");
            
            Notification notification = new Notification(userId, item.getId(), content, (int)remainingDays);
            notificationRepository.save(notification);
        }
    }
    
    /**
     * 系统定时任务：为所有用户检查过期提醒
     */
    public void checkAllUsersExpiration() {
        // 这里可以实现批量检查所有用户的过期物品
        // 由于需要遍历所有用户，这里简化处理
        System.out.println("执行定时过期检查任务...");
    }
}
