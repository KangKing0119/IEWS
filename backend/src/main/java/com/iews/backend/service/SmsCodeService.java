package com.iews.backend.service;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 短信验证码存储服务（内存缓存）
 */
@Service
public class SmsCodeService {
    
    // 存储验证码：key为手机号，value为验证码和过期时间
    private final Map<String, CodeInfo> codeCache = new ConcurrentHashMap<>();
    
    // 验证码有效期（5分钟）
    private static final long CODE_EXPIRE_TIME = 5 * 60 * 1000;
    
    // 发送间隔限制（60秒）
    private static final long SEND_INTERVAL = 60 * 1000;
    
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
    
    /**
     * 验证码信息
     */
    private static class CodeInfo {
        String code;
        long createTime;
        long lastSendTime;
        
        CodeInfo(String code) {
            this.code = code;
            this.createTime = System.currentTimeMillis();
            this.lastSendTime = System.currentTimeMillis();
        }
    }
    
    /**
     * 生成并存储验证码
     * @param phone 手机号
     * @param code 验证码
     * @return 是否成功（如果距离上次发送时间不足60秒，返回false）
     */
    public boolean saveCode(String phone, String code) {
        long now = System.currentTimeMillis();
        CodeInfo existing = codeCache.get(phone);
        
        // 检查发送间隔
        if (existing != null && (now - existing.lastSendTime) < SEND_INTERVAL) {
            return false;
        }
        
        codeCache.put(phone, new CodeInfo(code));
        return true;
    }
    
    /**
     * 验证验证码
     * @param phone 手机号
     * @param code 验证码
     * @return 是否验证通过
     */
    public boolean verifyCode(String phone, String code) {
        CodeInfo codeInfo = codeCache.get(phone);
        if (codeInfo == null) {
            return false;
        }
        
        long now = System.currentTimeMillis();
        // 检查是否过期
        if (now - codeInfo.createTime > CODE_EXPIRE_TIME) {
            codeCache.remove(phone);
            return false;
        }
        
        // 验证码匹配
        if (codeInfo.code.equals(code)) {
            // 验证成功后删除验证码（防止重复使用）
            codeCache.remove(phone);
            return true;
        }
        
        return false;
    }
    
    /**
     * 删除验证码
     * @param phone 手机号
     */
    public void removeCode(String phone) {
        codeCache.remove(phone);
    }
    
    /**
     * 检查是否可以发送（距离上次发送是否超过60秒）
     * @param phone 手机号
     * @return 是否可以发送
     */
    public boolean canSend(String phone) {
        CodeInfo codeInfo = codeCache.get(phone);
        if (codeInfo == null) {
            return true;
        }
        
        long now = System.currentTimeMillis();
        return (now - codeInfo.lastSendTime) >= SEND_INTERVAL;
    }
    
    /**
     * 获取剩余发送时间（秒）
     * @param phone 手机号
     * @return 剩余秒数，如果为0表示可以发送
     */
    public long getRemainingSeconds(String phone) {
        CodeInfo codeInfo = codeCache.get(phone);
        if (codeInfo == null) {
            return 0;
        }
        
        long now = System.currentTimeMillis();
        long elapsed = now - codeInfo.lastSendTime;
        long remaining = SEND_INTERVAL - elapsed;
        
        return remaining > 0 ? remaining / 1000 : 0;
    }
    
    /**
     * 初始化时启动清理任务
     */
    @PostConstruct
    public void init() {
        startCleanupTask();
    }
    
    /**
     * 定期清理过期验证码
     */
    private void startCleanupTask() {
        scheduler.scheduleAtFixedRate(() -> {
            long now = System.currentTimeMillis();
            codeCache.entrySet().removeIf(entry -> 
                (now - entry.getValue().createTime) > CODE_EXPIRE_TIME
            );
        }, 1, 1, TimeUnit.MINUTES);
    }
}

