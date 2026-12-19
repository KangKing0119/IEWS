package com.iews.backend.repository;

import com.iews.backend.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    
    /**
     * 根据openid查找用户
     * @param openid 微信用户的openid
     * @return 用户信息
     */
    Optional<User> findByOpenid(String openid);
    
    /**
     * 检查openid是否存在
     * @param openid 微信用户的openid
     * @return 是否存在
     */
    boolean existsByOpenid(String openid);
    
    /**
     * 根据 OpenID 或邮箱模糊查询用户（分页）
     */
    Page<User> findByOpenidContainingOrEmailContaining(String openid, String email, Pageable pageable);
    
    /**
     * 统计指定日期范围内创建的用户数量
     */
    @Query("SELECT COUNT(u) FROM User u WHERE u.createTime >= :startTime AND u.createTime < :endTime")
    Long countByCreateTimeBetween(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);
}
