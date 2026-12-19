package com.iews.backend.service;

import com.iews.backend.util.CaptchaUtil;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 验证码服务类
 */
@Service
public class CaptchaService {
    
    // 存储验证码，key: captchaKey, value: code
    private final Map<String, CaptchaData> captchaStore = new ConcurrentHashMap<>();
    
    // 验证码有效期（5分钟）
    private static final long EXPIRE_TIME = 5 * 60 * 1000;
    
    /**
     * 生成验证码
     */
    public Map<String, String> generateCaptcha() throws IOException {
        // 生成验证码文本
        String code = CaptchaUtil.generateCode();
        
        // 生成唯一的key
        String key = UUID.randomUUID().toString();
        
        // 生成图片
        String image = CaptchaUtil.generateImage(code);
        
        // 存储验证码和过期时间
        captchaStore.put(key, new CaptchaData(code, System.currentTimeMillis() + EXPIRE_TIME));
        
        // 清理过期的验证码
        cleanExpiredCaptcha();
        
        Map<String, String> result = new HashMap<>();
        result.put("key", key);
        result.put("image", image);
        
        return result;
    }
    
    /**
     * 验证验证码
     */
    public boolean verifyCaptcha(String key, String code) {
        if (key == null || code == null) {
            return false;
        }
        
        CaptchaData captchaData = captchaStore.get(key);
        
        if (captchaData == null) {
            return false;
        }
        
        // 检查是否过期
        if (System.currentTimeMillis() > captchaData.getExpireTime()) {
            captchaStore.remove(key);
            return false;
        }
        
        // 验证验证码（验证后删除，防止重复使用）
        captchaStore.remove(key);
        
        return CaptchaUtil.verify(code, captchaData.getCode());
    }
    
    /**
     * 清理过期的验证码
     */
    private void cleanExpiredCaptcha() {
        long now = System.currentTimeMillis();
        captchaStore.entrySet().removeIf(entry -> now > entry.getValue().getExpireTime());
    }
    
    /**
     * 验证码数据类
     */
    private static class CaptchaData {
        private final String code;
        private final long expireTime;
        
        public CaptchaData(String code, long expireTime) {
            this.code = code;
            this.expireTime = expireTime;
        }
        
        public String getCode() {
            return code;
        }
        
        public long getExpireTime() {
            return expireTime;
        }
    }
}

