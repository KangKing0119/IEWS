package com.iews.backend.repository;

import com.iews.backend.entity.Announcement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {
    
    /**
     * 查询所有启用的公告（按优先级和发布时间倒序）
     */
    @Query("SELECT a FROM Announcement a WHERE a.status = true " +
           "AND a.publishTime <= :now " +
           "AND (a.expireTime IS NULL OR a.expireTime > :now) " +
           "ORDER BY a.priority DESC, a.publishTime DESC")
    List<Announcement> findActiveAnnouncements(LocalDateTime now);
    
    /**
     * 分页查询所有公告
     */
    Page<Announcement> findAllByOrderByCreatedAtDesc(Pageable pageable);
    
    /**
     * 根据状态查询公告
     */
    Page<Announcement> findByStatusOrderByCreatedAtDesc(Boolean status, Pageable pageable);
    
    /**
     * 根据类型查询公告
     */
    Page<Announcement> findByTypeOrderByCreatedAtDesc(Announcement.AnnouncementType type, Pageable pageable);
}
