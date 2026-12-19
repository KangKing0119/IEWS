package com.iews.backend.service;

import com.iews.backend.entity.Item;
import com.iews.backend.entity.UserSetting;
import com.iews.backend.repository.ItemRepository;
import com.iews.backend.repository.UserSettingRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@Slf4j
public class ExpirationCheckService {
    
    @Autowired
    private ItemRepository itemRepository;
    
    @Autowired
    private UserSettingRepository userSettingRepository;
    
    @Autowired
    private EmailService emailService;
    
    @Autowired
    private com.iews.backend.repository.UserRepository userRepository;
    
    @Autowired
    private com.iews.backend.repository.NotificationRepository notificationRepository;
    
    /**
     * 每天早上8点执行检查任务
     */
    @Scheduled(cron = "0 0 8 * * ?")
    @Transactional
    public void checkExpirationAndNotify() {
        log.info("开始执行过期检查定时任务");
        
        try {
            // 获取所有未过期的物品
            List<Item> items = itemRepository.findAll();
            LocalDate today = LocalDate.now();
            
            for (Item item : items) {
                try {
                    // 计算剩余天数
                    long remainingDays = ChronoUnit.DAYS.between(today, item.getExpiredDate());
                    
                    log.info("检查物品: id={}, name={}, expiredDate={}, remainingDays={}, isNotified={}", 
                        item.getId(), item.getName(), item.getExpiredDate(), remainingDays, item.getIsNotified());
                    
                    // 如果已经过期，跳过
                    if (remainingDays < 0) {
                        log.info("物品已过期，跳过: itemId={}", item.getId());
                        continue;
                    }
                    
                    // 获取用户设置
                    UserSetting setting = userSettingRepository.findById(item.getUserId())
                            .orElseGet(() -> {
                                UserSetting defaultSetting = new UserSetting();
                                defaultSetting.setUserId(item.getUserId());
                                defaultSetting.setFirstThreshold(30);
                                defaultSetting.setSecondThreshold(7);
                                return defaultSetting;
                            });
                    
                    log.info("用户设置: userId={}, firstThreshold={}, secondThreshold={}", 
                        item.getUserId(), setting.getFirstThreshold(), setting.getSecondThreshold());
                    
                    // 仅在“用户设置的提醒天数”当天提醒，避免每天都发邮件
                    Integer firstThreshold = setting.getFirstThreshold();
                    Integer secondThreshold = setting.getSecondThreshold();

                    boolean isFirstTriggerDay = firstThreshold != null && remainingDays == firstThreshold;
                    boolean isSecondTriggerDay = secondThreshold != null && remainingDays == secondThreshold;
                    boolean shouldNotify = isFirstTriggerDay || isSecondTriggerDay;

                    if (isFirstTriggerDay) {
                        log.info("物品达到第一次提醒条件(精确匹配): itemId={}, remainingDays={}", item.getId(), remainingDays);
                    }
                    if (isSecondTriggerDay) {
                        log.info("物品达到第二次提醒条件(精确匹配): itemId={}, remainingDays={}", item.getId(), remainingDays);
                    }
                    
                    if (shouldNotify) {
                        // 检查是否已经在这个剩余天数发送过提醒
                        // 通过查询notification表来判断，而不是依赖is_notified字段
                        boolean alreadySent = notificationRepository.existsByItemIdAndRemainingDays(
                            item.getId(), 
                            (int) remainingDays
                        );
                        
                        if (alreadySent) {
                            log.info("物品在剩余{}天时已发送过提醒，跳过: itemId={}", remainingDays, item.getId());
                            continue;
                        }
                        
                        // 获取用户邮箱
                        String email = userRepository.findById(item.getUserId())
                                .map(user -> user.getEmail())
                                .orElse(null);
                        
                        if (email == null || email.trim().isEmpty()) {
                            log.warn("用户未绑定邮箱，跳过发送: userId={}, itemId={}, itemName={}", 
                                item.getUserId(), item.getId(), item.getName());
                            continue;
                        }
                        
                        log.info("准备发送邮件提醒: itemId={}, email={}", item.getId(), email);
                        
                        // 发送邮件通知
                        boolean success = emailService.sendExpirationEmail(
                            email, 
                            item.getName(), 
                            (int) remainingDays
                        );
                        
                        if (success) {
                            // 创建通知记录（用于记录已发送，避免重复）
                            com.iews.backend.entity.Notification notification = new com.iews.backend.entity.Notification();
                            notification.setUserId(item.getUserId());
                            notification.setItemId(item.getId());
                            notification.setTitle("过期提醒");
                            notification.setContent(String.format("您的【%s】还有%d天就要过期了，请及时处理", 
                                item.getName(), remainingDays));
                            notification.setRemainingDays((int) remainingDays);
                            notificationRepository.save(notification);
                            
                            log.info("成功发送过期提醒邮件: itemId={}, userId={}, email={}, remainingDays={}", 
                                item.getId(), item.getUserId(), email, remainingDays);
                        } else {
                            log.warn("发送邮件失败: userId={}, email={}, itemId={}, itemName={}", 
                                item.getUserId(), email, item.getId(), item.getName());
                        }
                    } else {
                        log.debug("物品不需要提醒: itemId={}, remainingDays={}", item.getId(), remainingDays);
                    }
                } catch (Exception e) {
                    log.error("处理物品过期检查失败: itemId={}", item.getId(), e);
                }
            }
            
            log.info("过期检查定时任务执行完成");
        } catch (Exception e) {
            log.error("过期检查定时任务执行失败", e);
        }
    }
}

