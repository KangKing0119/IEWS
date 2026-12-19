package com.iews.backend.service;

import com.iews.backend.dto.UserSettingRequest;
import com.iews.backend.entity.UserSetting;
import com.iews.backend.repository.UserSettingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class UserSettingService {
    
    @Autowired
    private UserSettingRepository userSettingRepository;
    
    /**
     * 获取用户设置
     */
    public UserSetting getUserSetting(Long userId) {
        UserSetting setting = userSettingRepository.findByUserId(userId);
        if (setting == null) {
            // 如果用户没有设置，创建默认设置
            setting = new UserSetting(userId);
            setting = userSettingRepository.save(setting);
        }
        return setting;
    }
    
    /**
     * 更新用户设置
     */
    public UserSetting updateUserSetting(Long userId, UserSettingRequest request) {
        UserSetting setting = getUserSetting(userId);
        
        if (request.getFirstThreshold() != null) {
            setting.setFirstThreshold(request.getFirstThreshold());
        }
        if (request.getSecondThreshold() != null) {
            setting.setSecondThreshold(request.getSecondThreshold());
        }
        
        return userSettingRepository.save(setting);
    }
}
