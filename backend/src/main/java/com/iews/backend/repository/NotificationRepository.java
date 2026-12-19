package com.iews.backend.repository;

import com.iews.backend.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    
    /**
     * 根据用户ID查找通知，按创建时间倒序
     */
    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);
    
    /**
     * 根据用户ID和物品ID查找通知
     */
    List<Notification> findByUserIdAndItemId(Long userId, Long itemId);
    
    /**
     * 检查是否存在指定物品和剩余天数的通知记录
     * 用于判断是否已经发送过该阈值的提醒
     */
    boolean existsByItemIdAndRemainingDays(Long itemId, Integer remainingDays);
}
