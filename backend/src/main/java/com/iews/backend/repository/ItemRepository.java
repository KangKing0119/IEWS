package com.iews.backend.repository;

import com.iews.backend.entity.Item;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ItemRepository extends JpaRepository<Item, Long> {
    
    /**
     * 根据用户ID查找所有物品
     */
    List<Item> findByUserIdOrderByCreatedAtDesc(Long userId);
    
    /**
     * 根据用户ID和物品ID查找物品
     */
    Item findByIdAndUserId(Long id, Long userId);
    
    /**
     * 查找即将过期的物品（用于通知）
     */
    @Query("SELECT i FROM Item i WHERE i.userId = :userId AND " +
           "DATEDIFF(i.expiredDate, CURRENT_DATE) <= :days AND " +
           "DATEDIFF(i.expiredDate, CURRENT_DATE) >= 0 AND " +
           "i.isNotified = false")
    List<Item> findItemsNearExpiration(@Param("userId") Long userId, @Param("days") Integer days);
    
    /**
     * 查找即将过期的物品（用于筛选显示）
     */
    @Query("SELECT i FROM Item i WHERE i.userId = :userId AND " +
           "DATEDIFF(i.expiredDate, CURRENT_DATE) <= :days AND " +
           "DATEDIFF(i.expiredDate, CURRENT_DATE) >= 0")
    List<Item> findItemsNearExpirationForFilter(@Param("userId") Long userId, @Param("days") Integer days);
    
    /**
     * 查找所有即将过期的物品（系统通知任务用）
     */
    @Query("SELECT i FROM Item i WHERE " +
           "DATEDIFF(i.expiredDate, CURRENT_DATE) <= :days AND " +
           "DATEDIFF(i.expiredDate, CURRENT_DATE) >= 0 AND " +
           "i.isNotified = false")
    List<Item> findAllItemsNearExpiration(@Param("days") Integer days);
    
    /**
     * 查找已过期的物品
     */
    @Query("SELECT i FROM Item i WHERE i.userId = :userId AND i.expiredDate < CURRENT_DATE")
    List<Item> findExpiredItems(@Param("userId") Long userId);
    
    /**
     * 根据物品名称模糊查询
     */
    List<Item> findByUserIdAndNameContainingOrderByCreatedAtDesc(Long userId, String name);
    
    /**
     * 统计用户的物品数量
     */
    Long countByUserId(Long userId);
    
    /**
     * 统计过期日期在指定范围内的物品数量
     */
    Long countByExpiredDateBetween(LocalDate start, LocalDate end);
    
    /**
     * 统计已过期的物品数量
     */
    Long countByExpiredDateBefore(LocalDate date);
    
    /**
     * 统计指定日期范围内创建的物品数量
     */
    @Query("SELECT COUNT(i) FROM Item i WHERE i.createdAt >= :startTime AND i.createdAt < :endTime")
    Long countByCreatedAtBetween(@Param("startTime") java.time.LocalDateTime startTime, @Param("endTime") java.time.LocalDateTime endTime);
}
