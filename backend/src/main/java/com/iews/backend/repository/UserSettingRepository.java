package com.iews.backend.repository;

import com.iews.backend.entity.UserSetting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserSettingRepository extends JpaRepository<UserSetting, Long> {
    
    /**
     * 根据用户ID查找用户设置
     */
    UserSetting findByUserId(Long userId);
}
