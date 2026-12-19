package com.iews.backend.repository;

import com.iews.backend.entity.Admin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 管理员数据访问接口
 */
@Repository
public interface AdminRepository extends JpaRepository<Admin, Long> {
    
    /**
     * 根据用户名查找管理员
     */
    Optional<Admin> findByUsername(String username);
    
    /**
     * 检查用户名是否存在
     */
    boolean existsByUsername(String username);
    
    /**
     * 根据手机号查找管理员
     */
    Optional<Admin> findByPhone(String phone);

    /**
     * 检查指定角色的管理员是否存在
     */
    boolean existsByRole(String role);
}
