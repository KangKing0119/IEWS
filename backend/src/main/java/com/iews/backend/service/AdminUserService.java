package com.iews.backend.service;

import com.iews.backend.dto.UserStatResponse;
import com.iews.backend.entity.User;
import com.iews.backend.repository.ItemRepository;
import com.iews.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/**
 * 管理员端的用户管理服务
 */
@Service
public class AdminUserService {
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private ItemRepository itemRepository;
    
    /**
     * 分页获取所有用户（包含物品统计）
     */
    public Page<UserStatResponse> getAllUsers(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<User> users = userRepository.findAll(pageable);
        
        return users.map(user -> {
            Long itemCount = itemRepository.countByUserId(user.getId());
            return new UserStatResponse(user, itemCount);
        });
    }
    
    /**
     * 搜索用户
     */
    public Page<UserStatResponse> searchUsers(String keyword, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<User> users = userRepository.findByOpenidContainingOrEmailContaining(keyword, keyword, pageable);
        
        return users.map(user -> {
            Long itemCount = itemRepository.countByUserId(user.getId());
            return new UserStatResponse(user, itemCount);
        });
    }

    public void banUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        user.setIsBanned(true);
        userRepository.save(user);
    }

    public void unbanUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        user.setIsBanned(false);
        userRepository.save(user);
    }

    public void deleteUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));
        userRepository.delete(user);
    }
}
