package com.iews.backend.service;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 邮箱验证码存储服务（内存缓存）
 */
@Service
public class EmailCodeService {

    // 存储验证码：key为邮箱，value为验证码和过期时间
    private final Map<String, CodeInfo> codeCache = new ConcurrentHashMap<>();

    // 验证码有效期（5分钟）
    private static final long CODE_EXPIRE_TIME = 5 * 60 * 1000;

    // 发送间隔限制（60秒）
    private static final long SEND_INTERVAL = 60 * 1000;

    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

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

    public boolean saveCode(String email, String code) {
        long now = System.currentTimeMillis();
        CodeInfo existing = codeCache.get(email);

        if (existing != null && (now - existing.lastSendTime) < SEND_INTERVAL) {
            return false;
        }

        codeCache.put(email, new CodeInfo(code));
        return true;
    }

    public boolean verifyCode(String email, String code) {
        CodeInfo codeInfo = codeCache.get(email);
        if (codeInfo == null) {
            return false;
        }

        long now = System.currentTimeMillis();
        if (now - codeInfo.createTime > CODE_EXPIRE_TIME) {
            codeCache.remove(email);
            return false;
        }

        if (codeInfo.code.equals(code)) {
            codeCache.remove(email);
            return true;
        }

        return false;
    }

    public long getRemainingSeconds(String email) {
        CodeInfo codeInfo = codeCache.get(email);
        if (codeInfo == null) {
            return 0;
        }

        long now = System.currentTimeMillis();
        long elapsed = now - codeInfo.lastSendTime;
        long remaining = SEND_INTERVAL - elapsed;

        return remaining > 0 ? remaining / 1000 : 0;
    }

    @PostConstruct
    public void init() {
        scheduler.scheduleAtFixedRate(() -> {
            long now = System.currentTimeMillis();
            codeCache.entrySet().removeIf(entry ->
                (now - entry.getValue().createTime) > CODE_EXPIRE_TIME
            );
        }, 1, 1, TimeUnit.MINUTES);
    }
}
